#!/usr/bin/env python3
"""Validate or import a Shark backend bundle.

Host-side only. The build never invokes this script; it is the review gate for
adding a new VERIFIED bundle under backends/.

Usage:
  python3 tools/import_backend.py --check backends
  python3 tools/import_backend.py --source /path/to/staged_bundle --dest backends
"""
from __future__ import annotations

import argparse
import hashlib
import json
import shutil
import sys
from pathlib import Path

BACKEND_ID = __import__("re").compile(r"^(cve_[0-9]{4}_[0-9]+|custom_[a-z0-9_]+)$")
PROFILE_ID = __import__("re").compile(r"^[a-z0-9_]+$")
ENTRY = __import__("re").compile(r"^libshark_backend_[a-z0-9_]+\.so$")
STATUSES = {"RESEARCH", "CANDIDATE", "VERIFIED", "DEPRECATED"}


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def is_aarch64_elf(path: Path) -> bool:
    if not path.is_file():
        return False
    data = path.read_bytes()[:20]
    return (
        len(data) >= 20
        and data[:4] == b"\x7fELF"
        and data[4] == 2  # ELFCLASS64
        and data[18] == 0xB7
        and data[19] == 0x00
    )


def validate_bundle(bundle: Path, *, require_verified: bool = True) -> dict:
    manifest_path = bundle / "backend.json"
    if not manifest_path.is_file():
        raise ValueError(f"missing backend.json: {bundle}")
    manifest = json.loads(manifest_path.read_text())
    if manifest.get("schema") != 1:
        raise ValueError(f"unsupported schema in {bundle}")
    backend_id = manifest.get("id", "")
    if not BACKEND_ID.match(backend_id):
        raise ValueError(f"invalid backend id: {backend_id}")
    if backend_id != bundle.name:
        raise ValueError(f"id {backend_id} does not match directory {bundle.name}")
    status = manifest.get("status")
    if status not in STATUSES:
        raise ValueError(f"invalid status: {status}")
    if require_verified and status != "VERIFIED":
        raise ValueError(f"refusing non-VERIFIED bundle {backend_id}: {status}")
    profiles = manifest.get("profiles") or []
    if not isinstance(profiles, list) or not profiles:
        raise ValueError(f"{backend_id}: no profiles")

    native_dir = bundle / "files" / "native"
    files_dir = bundle / "files"
    native_entries: set[str] = set()

    def check_entry(name: str, owner: str) -> None:
        if not name:
            return
        if ENTRY.match(name):
            src = native_dir / name
            if not is_aarch64_elf(src):
                raise ValueError(f"{backend_id}: {owner} entry {name} is not an aarch64 ELF")
            native_entries.add(name)
        elif name.endswith(".sh"):
            if not (files_dir / name).is_file():
                raise ValueError(f"{backend_id}: {owner} script entry missing: {name}")
        else:
            raise ValueError(f"{backend_id}: invalid {owner} entry: {name}")

    check_entry(manifest.get("entry", ""), "backend")
    for profile in profiles:
        pid = profile.get("id", "")
        if not PROFILE_ID.match(pid):
            raise ValueError(f"{backend_id}: invalid profile id: {pid}")
        if profile.get("context") not in {"app", "shell"}:
            raise ValueError(f"{backend_id}/{pid}: invalid context")
        if not profile.get("match"):
            raise ValueError(f"{backend_id}/{pid}: empty match")
        if not profile.get("verify"):
            raise ValueError(f"{backend_id}/{pid}: missing verify")
        if profile.get("loadPolicy") not in {None, "ksu_late_load", "legacy_prebound"}:
            raise ValueError(f"{backend_id}/{pid}: unsupported loadPolicy")
        if profile.get("loadPolicy") == "legacy_prebound" and not (
            backend_id == "cve_2026_98260" and pid == "k6_12_81_gc3e244"
        ):
            raise ValueError(
                f"{backend_id}/{pid}: legacy_prebound is reserved for the operator-approved gc3e244 exception"
            )
        check_entry(profile.get("entry", ""), f"profile {pid}")
    for name in manifest.get("nativeFiles") or []:
        if not ENTRY.match(name) or not is_aarch64_elf(native_dir / name):
            raise ValueError(f"{backend_id}: invalid nativeFiles entry: {name}")
        native_entries.add(name)

    hashes = {
        name: sha256(native_dir / name)
        for name in sorted(native_entries)
    }
    return {
        "id": backend_id,
        "status": status,
        "profiles": [p["id"] for p in profiles],
        "native": hashes,
    }


def import_bundle(source: Path, dest_root: Path) -> None:
    info = validate_bundle(source, require_verified=True)
    target = dest_root / info["id"]
    if target.exists():
        shutil.rmtree(target)
    shutil.copytree(source, target)
    (target / "IMPORT.json").write_text(
        json.dumps(
            {
                "id": info["id"],
                "status": info["status"],
                "profiles": info["profiles"],
                "sha256": info["native"],
                "imported_by": "tools/import_backend.py",
            },
            ensure_ascii=False,
            indent=2,
        )
        + "\n"
    )
    print(f"imported {info['id']} -> {target}")


def check_tree(root: Path) -> int:
    failed = 0
    for bundle in sorted(root.iterdir()):
        if not bundle.is_dir() or bundle.name in {"_template"}:
            continue
        try:
            info = validate_bundle(bundle, require_verified=True)
            print(f"OK {info['id']} profiles={len(info['profiles'])} native={len(info['native'])}")
        except Exception as exc:  # noqa: BLE001 - CLI validation
            failed += 1
            print(f"FAIL {bundle.name}: {exc}", file=sys.stderr)
    return 1 if failed else 0


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", type=Path)
    parser.add_argument("--source", type=Path)
    parser.add_argument("--dest", type=Path, default=Path("backends"))
    args = parser.parse_args()
    if args.check:
        return check_tree(args.check)
    if args.source:
        import_bundle(args.source, args.dest)
        return 0
    parser.error("provide --check or --source")
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
