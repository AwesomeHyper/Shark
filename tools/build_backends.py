#!/usr/bin/env python3
"""Host-side importer for the verified desktop CVE work copies.

Usage:
  python3 tools/build_backends.py --cve-repo "/Users/tubi/Desktop/CVE REPO"

Only reads the CVE REPO working copies. It never reads or modifies the
original /Users/tubi/Desktop/CVE-* directories, and it never writes desktop
paths into Gradle or runtime configuration.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import shutil
import subprocess
from pathlib import Path

ALL_MANAGERS = [
    "ksu",
    "ksu.fina",
    "ksu.next",
    "ksu.baka",
    "ksu.sukisu",
    "ksu.yuki",
    "ksu.sukisu_nova",
]

VIVO_RELEASES = {
    "6.12.23-android16-5-g41f4cb1fa7c7-abogki465038634-4k",
    "6.6.127-android15-8-gd489d4ad2a70-abogki567717946-4k",
    "6.12.58-android16-6-g0a092cc0037a-abogki521987229-4k",
    "6.12.58-android16-6-gdd6fd5c98918-abogki543627742-4k",
    "6.12.58-android16-6-g690108013dcc-abogki576129896-4k",
    "6.12.58-android16-6-g7dd0640b94c9-abogki583693127-4k",
    "6.12.81-android16-6-gc3e244f20fca-abogki576505657-4k",
    "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
    "6.18.21-android17-5-g3977fbeb3462-abogki563184321-4k",
    "6.18.21-android17-5-gcea11336439a-abogki554936751-4k",
}

ROOT = Path(__file__).resolve().parent.parent
BACKENDS = ROOT / "backends"
RESEARCH = ROOT / "research" / "backends"


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def copy(src: Path, dst: Path) -> None:
    if not src.is_file():
        raise SystemExit(f"missing required file: {src}")
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dst)


def copy_notice(src_repo: Path, dst: Path) -> None:
    for name in ("LICENSE", "NOTICE", "THIRD-PARTY-NOTICES.md"):
        src = src_repo / name
        if src.is_file():
            copy(src, dst / name)


def git_head(repo: Path) -> str:
    try:
        out = subprocess.check_output(
            ["git", "-C", str(repo), "rev-parse", "HEAD"],
            stderr=subprocess.DEVNULL,
            text=True,
        ).strip()
        return out or "work-copy"
    except Exception:
        return "work-copy"


def manager_policy(default: str = "ksu", supported: list[str] | None = None) -> dict:
    return {
        "required": True,
        "supported": supported or ALL_MANAGERS,
        "default": default,
    }


def verify(require_uid0: bool = True) -> dict:
    return {
        "type": "managerLive",
        "manager": "ksu",
        "requireUid0": require_uid0,
        "timeoutMs": 20000,
    }


def profile(
    profile_id: str,
    release: str,
    *,
    context: str = "shell",
    entry: str | None = None,
    args: list[str] | None = None,
    manager_default: str = "ksu",
    manager_supported: list[str] | None = None,
    timeout_ms: int = 180000,
    notes: str | None = None,
    vivo: bool | None = None,
    load_policy: str = "ksu_late_load",
    env: dict[str, str] | None = None,
) -> dict:
    if vivo is None:
        vivo = release in VIVO_RELEASES
    match: dict = {"kernelRelease": release}
    if vivo:
        match["manufacturer"] = ["vivo", "iqoo"]
    out: dict = {
        "id": profile_id,
        "context": context,
        "match": match,
        "args": args or [],
        "env": env or {},
        "managerPolicy": manager_policy(manager_default, manager_supported),
        "loadPolicy": load_policy,
        "verify": verify(),
        "timeoutMs": timeout_ms,
    }
    if entry:
        out["entry"] = entry
    if notes:
        out["notes"] = notes
    return out


def write_backend(
    backend_id: str,
    display_name: str,
    *,
    entry: str,
    adapter: str,
    profiles: list[dict],
    source_repo: Path,
    license_name: str,
    native_files: list[str] | None = None,
    notes: str | None = None,
) -> None:
    dst = BACKENDS / backend_id
    dst.mkdir(parents=True, exist_ok=True)
    manifest = {
        "schema": 1,
        "id": backend_id,
        "displayName": display_name,
        "status": "VERIFIED",
        "entry": entry,
        "adapter": adapter,
        "profiles": profiles,
        "license": license_name,
        "source": f"{source_repo.name} work copy @ {git_head(source_repo)}",
    }
    if native_files:
        manifest["nativeFiles"] = native_files
    if notes:
        manifest["notes"] = notes
    (dst / "backend.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
    copy_notice(source_repo, dst)


def build_98260(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-98260"
    dst = BACKENDS / "cve_2026_98260"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    native = dst / "files" / "native"
    mapping = {
        "libshark_backend_cve_2026_98260.so": "libk61821.so",
        "libshark_backend_cve_2026_98260_61821p.so": "libk61821p.so",
        "libshark_backend_cve_2026_98260_61821x.so": "libk61821x.so",
        "libshark_backend_cve_2026_98260_61269.so": "libk61269.so",
        "libshark_backend_cve_2026_98260_61238.so": "libk61238.so",
        "libshark_backend_cve_2026_98260_61258.so": "libk61258.so",
        "libshark_backend_cve_2026_98260_61223.so": "libk61223.so",
        "libshark_backend_cve_2026_98260_66118.so": "libk66118.so",
        "libshark_backend_cve_2026_98260_66127.so": "libk66127.so",
        "libshark_backend_cve_2026_98260_61157.so": "libk61157.so",
    }
    for out_name, src_name in mapping.items():
        copy(src / "out" / src_name, native / out_name)
    for ksyms_name in (
        "g3977.txt", "gcea.txt", "g690108.txt", "gdd6fd.txt",
        "g7dd0640.txt", "gd489d4a.txt",
    ):
        copy(src / "ksyms" / ksyms_name, dst / "files" / "ksyms" / ksyms_name)

    def p(pid: str, release: str, entry: str, notes: str = "") -> dict:
        return profile(
            pid, release, entry=entry, args=["run"],
            manager_default="ksu", notes=notes or None,
        )

    profiles = [
        p("k6_18_21_ab15926176", "6.18.21-android17-5-gf957accaf563-ab15926176-4k", "libshark_backend_cve_2026_98260.so"),
        p("k6_18_21_ab16353812", "6.18.21-android17-5-g7fcbffcad3e1-ab16353812-4k", "libshark_backend_cve_2026_98260.so"),
        p("k6_18_21_g284297_555938958", "6.18.21-android17-5-g284297031c53-abogki555938958-4k", "libshark_backend_cve_2026_98260_61821p.so"),
        p("k6_18_21_g284297_553682993", "6.18.21-android17-5-g284297031c53-abogki553682993-4k", "libshark_backend_cve_2026_98260_61821x.so"),
        p("k6_18_21_g1d099", "6.18.21-android17-5-g1d099fcb35e0-abogki540753930-4k", "libshark_backend_cve_2026_98260_61821p.so"),
        p("k6_18_21_g805aa_576585092", "6.18.21-android17-5-g805aa6adea19-abogki576585092-4k", "libshark_backend_cve_2026_98260_61821p.so"),
        p("k6_18_21_g805aa_565292102", "6.18.21-android17-5-g805aa6adea19-abogki565292102-4k", "libshark_backend_cve_2026_98260_61821x.so"),
        p("k6_12_69_ab15865446", "6.12.69-android16-6-g242e1a07f878-ab15865446-4k", "libshark_backend_cve_2026_98260_61269.so"),
        p("k6_12_69_ab16372235", "6.12.69-android16-6-g5fd39602326e-ab16372235-4k", "libshark_backend_cve_2026_98260_61269.so"),
        p("k6_12_69_g586bfab", "6.12.69-android16-6-g586bfab1b9c5-abogki536749445-4k", "libshark_backend_cve_2026_98260_61269.so"),
        p("k6_12_69_g43b5ab", "6.12.69-android16-6-g43b5ab7e247d-abogki561813157-4k", "libshark_backend_cve_2026_98260_61269.so"),
        p("k6_12_69_ab16271006", "6.12.69-android16-6-g0a1dc0413ec7-ab16271006-4k", "libshark_backend_cve_2026_98260_61269.so"),
        p("k6_12_38", "6.12.38-android16-5-g844001fb8721-ab14552068-4k", "libshark_backend_cve_2026_98260_61238.so"),
        p("k6_12_58_g7704", "6.12.58-android16-6-g7704a1ae279b-ab15213644-4k", "libshark_backend_cve_2026_98260_61258.so"),
        p("k6_12_23", "6.12.23-android16-5-g41f4cb1fa7c7-abogki465038634-4k", "libshark_backend_cve_2026_98260_61223.so"),
        p("k6_6_118_g9bc34d", "6.6.118-android15-8-g9bc34d5b0c79-abogki537459655-4k", "libshark_backend_cve_2026_98260_66118.so"),
        p("k6_6_118_gc4127a", "6.6.118-android15-8-gc4127a25dcf3-ab15863337-4k", "libshark_backend_cve_2026_98260_66118.so"),
        p("k6_6_118_gb1422e", "6.6.118-android15-8-gb1422e39c313-abogki552867473-4k", "libshark_backend_cve_2026_98260_66118.so"),
        p("k6_1_157_a05da", "6.1.157-android14-11-o-ga05da223fb30", "libshark_backend_cve_2026_98260_61157.so"),
        p("k6_1_157_0baf70", "6.1.157-android14-11-g0baf70f2581d-ab15659624", "libshark_backend_cve_2026_98260_61157.so"),
        # vivo/iQOO gate builds.  Profiles with a full kallsyms dump use the
        # 143204-style live-kallsyms + ksud late-load path.  g0a092 is
        # already a non-gate profile in K61258_plant.c and keeps that path.
        # gc3e244 has no full dump and keeps the original prebound + insmod.
        profile(
            "k6_18_21_g3977f",
            "6.18.21-android17-5-g3977fbeb3462-abogki563184321-4k",
            entry="libshark_backend_cve_2026_98260_61821p.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/g3977.txt"},
            notes="vivo PD2606 gate; full kallsyms + manager ksud late-load.",
        ),
        profile(
            "k6_18_21_gcea",
            "6.18.21-android17-5-gcea11336439a-abogki554936751-4k",
            entry="libshark_backend_cve_2026_98260_61821p.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gcea.txt"},
            notes="vivo gate; full kallsyms + manager ksud late-load.",
        ),
        profile(
            "k6_12_58_g0a092",
            "6.12.58-android16-6-g0a092cc0037a-abogki521987229-4k",
            entry="libshark_backend_cve_2026_98260_61258.so",
            args=["run"],
            notes="vivo non-gate profile in K61258_plant.c; already uses manager late-load.",
        ),
        profile(
            "k6_12_58_gdd6fd",
            "6.12.58-android16-6-gdd6fd5c98918-abogki543627742-4k",
            entry="libshark_backend_cve_2026_98260_61258.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gdd6fd.txt"},
            notes="vivo OS7 gate; full kallsyms + manager ksud late-load.",
        ),
        profile(
            "k6_12_58_g690108",
            "6.12.58-android16-6-g690108013dcc-abogki576129896-4k",
            entry="libshark_backend_cve_2026_98260_61258.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/g690108.txt"},
            notes="vivo OS7 gate; full kallsyms + manager ksud late-load.",
        ),
        profile(
            "k6_12_58_g7dd0640",
            "6.12.58-android16-6-g7dd0640b94c9-abogki583693127-4k",
            entry="libshark_backend_cve_2026_98260_61258.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/g7dd0640.txt"},
            notes="vivo OS7 gate; full kallsyms + manager ksud late-load.",
        ),
        profile(
            "k6_12_81_gc3e244",
            "6.12.81-android16-6-gc3e244f20fca-abogki576505657-4k",
            entry="libshark_backend_cve_2026_98260_61258.so",
            args=["run"],
            load_policy="legacy_prebound",
            notes="No full kallsyms dump; keeps the original prebound + ksud insmod path.",
        ),
        profile(
            "k6_6_127",
            "6.6.127-android15-8-gd489d4ad2a70-abogki567717946-4k",
            entry="libshark_backend_cve_2026_98260_66127.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gd489d4a.txt"},
            notes="vivo PD2454 gate; full kallsyms + manager ksud late-load.",
        ),
    ]
    write_backend(
        "cve_2026_98260",
        "CVE-2026-98260",
        entry="libshark_backend_cve_2026_98260.so",
        adapter="com.shark.kty.backend.adapter.Cve202698260Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="GPL-2.0-only",
    )


def build_99490(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-99490"
    dst = BACKENDS / "cve_2026_99490"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    copy(src / "pd2505" / "work" / "libk61258WX.so", dst / "files" / "native" / "libshark_backend_cve_2026_99490.so")
    copy(src / "pd2505" / "work" / "libk99490p.so", dst / "files" / "native" / "libshark_backend_cve_2026_99490_p3.so")
    copy(src / "ksyms" / "g7fcbff.txt", dst / "files" / "ksyms" / "g7fcbff.txt")
    profiles = [
        profile(
            "k6_12_58_gdf8d34",
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            entry="libshark_backend_cve_2026_99490.so",
            args=["run"],
            manager_default="ksu.fina",
            timeout_ms=240000,
            notes="PD2505 late-load baseline; CHAIN_MANAGER is mapped from ManagerSpec.",
        ),
        profile(
            "k6_18_21_g7fcbff_p3",
            "6.18.21-android17-5-g7fcbffcad3e1-ab16353812-4k",
            entry="libshark_backend_cve_2026_99490_p3.so",
            args=["p3pure"],
            env={
                "WACOM_99490_RACE": "1",
                "P3_PURE_TARGET": "selinux",
                "PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/g7fcbff.txt",
            },
            manager_default="ksu",
            timeout_ms=300000,
            notes="PYB110 6.18.21 P3 chain; full kallsyms + manager ksud late-load.",
        ),
    ]
    write_backend(
        "cve_2026_99490",
        "CVE-2026-99490",
        entry="libshark_backend_cve_2026_99490.so",
        adapter="com.shark.kty.backend.adapter.Cve202699490Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="MPL-2.0",
        native_files=["libshark_backend_cve_2026_99490_p3.so"],
    )


def build_99491(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-99491"
    dst = BACKENDS / "cve_2026_99491"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    copy(src / "tools" / "realcred" / "exp", dst / "files" / "native" / "libshark_backend_cve_2026_99491.so")
    copy(src / "tools" / "w61258" / "exp61258", dst / "files" / "native" / "libshark_backend_cve_2026_99491_w61258.so")
    copy(src / "ksyms" / "gdf8d34.txt", dst / "files" / "ksyms" / "gdf8d34.txt")
    for name in (
        "pyb110-61821-cve99491-profile.json",
        "pyb110-g5489049-cve99491-profile.json",
        "pms110-gb1d12d48-cve99491-profile.json",
    ):
        copy(src / "tools" / "realcred" / name, dst / "files" / "profiles" / name)
    profiles = [
        profile(
            "k6_18_21_g7fcbff_real_cred",
            "6.18.21-android17-5-g7fcbffcad3e1-ab16353812-4k",
            entry="libshark_backend_cve_2026_99491.so",
            args=["--mode=real_cred", "--profile", "${dataDir}/files/profiles/pyb110-61821-cve99491-profile.json"],
            manager_default="ksu",
            timeout_ms=120000,
            notes="Measured real_cred chain; ksud late-load, no prebound symbols.",
        ),
        profile(
            "k6_18_21_g5489049_real_cred",
            "6.18.21-android17-5-g5489049a8442-ab16881216-4k",
            entry="libshark_backend_cve_2026_99491.so",
            args=["--mode=real_cred", "--profile", "${dataDir}/files/profiles/pyb110-g5489049-cve99491-profile.json"],
            manager_default="ksu",
            timeout_ms=120000,
            notes="Measured real_cred chain; ksud late-load, no prebound symbols.",
        ),
        profile(
            "k6_12_69_gb1d12d48_real_cred",
            "6.12.69-android16-6-gb1d12d482d76-ab16966461-4k",
            entry="libshark_backend_cve_2026_99491.so",
            args=["--mode=real_cred", "--profile", "${dataDir}/files/profiles/pms110-gb1d12d48-cve99491-profile.json"],
            manager_default="ksu",
            timeout_ms=120000,
            notes="Inherited from the shipped Shark payload; desktop profile is marked derived (verified=0).",
        ),
        profile(
            "k6_12_58_gdf8d34_w61258",
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            entry="libshark_backend_cve_2026_99491_w61258.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gdf8d34.txt"},
            manager_default="ksu",
            timeout_ms=180000,
            notes="vivo PD2505 gate; 143204-style live kallsyms + manager ksud late-load.",
        ),
    ]
    write_backend(
        "cve_2026_99491",
        "CVE-2026-99491",
        entry="libshark_backend_cve_2026_99491.so",
        adapter="com.shark.kty.backend.adapter.Cve202699491Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="GPL-2.0-only",
        native_files=["libshark_backend_cve_2026_99491_w61258.so"],
    )


def build_143204(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-143204"
    dst = BACKENDS / "cve_2026_143204"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    native = dst / "files" / "native"
    copy(src / "out" / "uar61821", native / "libshark_backend_cve_2026_143204.so")
    copy(src / "out" / "uar", native / "libshark_backend_cve_2026_143204_vivo.so")
    copy(src / "out" / "umh_ksu_helper", native / "libshark_backend_cve_2026_143204_helper.so")
    copy(src / "profiles" / "pyb110-g5489049-cve143204-profile.json", dst / "files" / "profiles" / "pyb110-g5489049-cve143204-profile.json")
    copy(src / "profiles" / "pd2618-gdf8d34-cve143204-profile.json", dst / "files" / "profiles" / "pd2618-gdf8d34-cve143204-profile.json")
    copy(src / "device" / "gdf8d34" / "ksyms.txt", dst / "files" / "ksyms_raw.txt")
    (dst / "files" / "scripts").mkdir(parents=True, exist_ok=True)
    (dst / "files" / "scripts" / "run_vivo.sh").write_text(
        "#!/system/bin/sh\n"
        "set -eu\n"
        "D=\"${SHARK_BACKEND_DATA_DIR:?}\"\n"
        "N=\"${SHARK_BACKEND_NATIVE_DIR:?}\"\n"
        "E=\"${SHARK_BACKEND_ENTRY_ELF:?}\"\n"
        "if [ -f \"$D/files/ksyms_raw.txt\" ]; then\n"
        "  cp -f \"$D/files/ksyms_raw.txt\" /data/local/tmp/ksyms_raw.txt 2>/dev/null || true\n"
        "fi\n"
        "exec \"$N/$E\" \"$@\"\n"
    )
    profiles = [
        profile(
            "k6_18_21_g5489049_app",
            "6.18.21-android17-5-g5489049a8442-ab16881216-4k",
            context="app",
            entry="libshark_backend_cve_2026_143204.so",
            args=[
                "--profile",
                "${dataDir}/files/profiles/pyb110-g5489049-cve143204-profile.json",
                "--helper",
                "${nativeDir}/libshark_backend_cve_2026_143204_helper.so",
                "--marker",
                "${dataDir}/ksu_load_marker.txt",
            ],
            manager_default="ksu.fina",
            manager_supported=["ksu.fina", "ksu"],
            timeout_ms=240000,
            notes="UMH app-context chain; helper calls manager libksud.so late-load.",
        ),
        profile(
            "k6_12_58_gdf8d34_shell",
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            context="shell",
            entry="scripts/run_vivo.sh",
            args=[
                "--profile",
                "${dataDir}/files/profiles/pd2618-gdf8d34-cve143204-profile.json",
            ],
            manager_default="ksu.fina",
            manager_supported=["ksu.fina", "ksu"],
            timeout_ms=300000,
            notes="vivo PD2618 shell chain; wrapper stages ksyms for the live view, then late-load.",
        ),
    ]
    write_backend(
        "cve_2026_143204",
        "CVE-2026-143204",
        entry="libshark_backend_cve_2026_143204.so",
        adapter="com.shark.kty.backend.adapter.Cve2026143204Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="GPL-2.0-only",
        native_files=[
            "libshark_backend_cve_2026_143204_vivo.so",
            "libshark_backend_cve_2026_143204_helper.so",
        ],
    )
    # The vivo profile is a shell wrapper; carry its env via backend.json's
    # profile env so the adapter can set SHARK_BACKEND_ENTRY_ELF generically.
    manifest = json.loads((dst / "backend.json").read_text())
    for p in manifest["profiles"]:
        if p["id"] == "k6_12_58_gdf8d34_shell":
            p["env"]["SHARK_BACKEND_ENTRY_ELF"] = "libshark_backend_cve_2026_143204_vivo.so"
    (dst / "backend.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")


def build_143466(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-143466"
    dst = BACKENDS / "cve_2026_143466"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    copy(src / "cve143466", dst / "files" / "native" / "libshark_backend_cve_2026_143466.so")
    copy(src / "profiles" / "pd2618-gdf8d34-cve143466-profile.json", dst / "files" / "profiles" / "pd2618-gdf8d34-cve143466-profile.json")
    copy(src / "device" / "gdf8d34" / "ksyms.txt", dst / "files" / "ksyms_raw.txt")
    (dst / "files" / "scripts").mkdir(parents=True, exist_ok=True)
    (dst / "files" / "scripts" / "run.sh").write_text(
        "#!/system/bin/sh\n"
        "set -eu\n"
        "D=\"${SHARK_BACKEND_DATA_DIR:?}\"\n"
        "N=\"${SHARK_BACKEND_NATIVE_DIR:?}\"\n"
        "E=\"${SHARK_BACKEND_ENTRY_ELF:?}\"\n"
        "if [ -f \"$D/files/ksyms_raw.txt\" ]; then\n"
        "  cp -f \"$D/files/ksyms_raw.txt\" /data/local/tmp/ksyms_raw.txt 2>/dev/null || true\n"
        "fi\n"
        "exec \"$N/$E\" \"$@\"\n"
    )
    profiles = [
        profile(
            "k6_12_58_gdf8d34_shell",
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            context="shell",
            entry="scripts/run.sh",
            args=[
                "--profile",
                "${dataDir}/files/profiles/pd2618-gdf8d34-cve143466-profile.json",
                "480",
                "4060",
            ],
            manager_default="ksu.fina",
            timeout_ms=300000,
            notes="vivo PD2618 verified shell chain; late-load only.",
        )
    ]
    write_backend(
        "cve_2026_143466",
        "CVE-2026-143466",
        entry="scripts/run.sh",
        adapter="com.shark.kty.backend.adapter.Cve2026143466Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="GPL-2.0-only",
        native_files=["libshark_backend_cve_2026_143466.so"],
    )


def build_97935(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-97935"
    dst = BACKENDS / "cve_2026_97935"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    copy(src / "out" / "cve97935", dst / "files" / "native" / "libshark_backend_cve_2026_97935.so")
    copy(src / "profiles" / "pd2618_gdf8d34.profile", dst / "files" / "profiles" / "pd2618_gdf8d34.profile")
    copy(src / "device" / "gdf8d34" / "ksyms.txt", dst / "files" / "ksyms_raw.txt")
    (dst / "files" / "scripts").mkdir(parents=True, exist_ok=True)
    (dst / "files" / "scripts" / "run.sh").write_text(
        "#!/system/bin/sh\n"
        "set -eu\n"
        "D=\"${SHARK_BACKEND_DATA_DIR:?}\"\n"
        "N=\"${SHARK_BACKEND_NATIVE_DIR:?}\"\n"
        "E=\"${SHARK_BACKEND_ENTRY_ELF:?}\"\n"
        "if [ -f \"$D/files/ksyms_raw.txt\" ]; then\n"
        "  cp -f \"$D/files/ksyms_raw.txt\" /data/local/tmp/ksyms_raw.txt 2>/dev/null || true\n"
        "fi\n"
        "exec \"$N/$E\" \"$@\"\n"
    )
    profiles = [
        profile(
            "k6_12_58_gdf8d34_shell",
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            context="shell",
            entry="scripts/run.sh",
            args=["${dataDir}/files/profiles/pd2618_gdf8d34.profile"],
            manager_default="ksu.fina",
            timeout_ms=300000,
            notes="C harness entry (no Python on device); late-load only.",
        )
    ]
    write_backend(
        "cve_2026_97935",
        "CVE-2026-97935",
        entry="scripts/run.sh",
        adapter="com.shark.kty.backend.adapter.Cve202697935Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="GPL-2.0-only",
        native_files=["libshark_backend_cve_2026_97935.so"],
    )


def build_research(cve_repo: Path) -> None:
    for backend_id, display, release in (
        ("cve_2026_145930", "CVE-2026-145930", "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k"),
        ("cve_2026_99233", "CVE-2026-99233", "6.18.21-android17-5-g7fcbffcad3e1-ab16353812-4k"),
    ):
        src = cve_repo / ("CVE-2026-145930" if backend_id.endswith("145930") else "CVE-2026-99233")
        dst = RESEARCH / backend_id
        if dst.exists():
            shutil.rmtree(dst)
        dst.mkdir(parents=True)
        manifest = {
            "schema": 1,
            "id": backend_id,
            "displayName": display,
            "status": "RESEARCH",
            "entry": "",
            "adapter": None,
            "profiles": [
                {
                    "id": "research_only",
                    "context": "shell",
                    "match": {"kernelRelease": release},
                    "args": [],
                    "env": {},
                    "verify": {"type": "managerLive", "manager": "ksu", "requireUid0": True},
                    "timeoutMs": 180000,
                    "notes": "Research only. Never copied into backends/, index, UI, or APK.",
                }
            ],
            "source": f"{src.name} work copy @ {git_head(src)}",
            "notes": "Research state. Excluded from the build by construction.",
        }
        (dst / "backend.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
        copy_notice(src, dst)
    (RESEARCH / "README.md").write_text(
        "# Research backends\n\n"
        "These bundles are intentionally outside `backends/` and never enter the "
        "Gradle backend index, assets, or APK. CVE-2026-145930 remains research "
        "state per the operator constraint. CVE-2026-99233 has verified read/write "
        "primitives but no verified cred/root endgame on the target build, so it "
        "also stays research state until a device root run is recorded.\n"
    )


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--cve-repo", required=True, help="path to the CVE REPO working-copy directory")
    args = parser.parse_args()
    cve_repo = Path(args.cve_repo).expanduser().resolve()
    if not cve_repo.is_dir():
        raise SystemExit(f"not a directory: {cve_repo}")
    BACKENDS.mkdir(parents=True, exist_ok=True)
    RESEARCH.mkdir(parents=True, exist_ok=True)
    build_98260(cve_repo)
    build_99490(cve_repo)
    build_99491(cve_repo)
    build_143204(cve_repo)
    build_143466(cve_repo)
    build_97935(cve_repo)
    build_research(cve_repo)
    print("built backends:")
    for d in sorted(BACKENDS.iterdir()):
        if d.is_dir() and d.name != "_template":
            print(" ", d.name)


if __name__ == "__main__":
    main()
