# Third-party notices

## Repository code — MPL-2.0

The original Rust harness (`src/`, `Cargo.toml`, `SCOPE.md`, design notes
and the safe-observation records) is Copyright (c) 2026 Aoki-Shinshi and
licensed under MPL-2.0 (`LICENSE`, `NOTICE`).

- No external Rust crates: `Cargo.lock` contains only this package.
- The repository references public Linux kernel sources and the author's
  separate CVE-2026-98499 read tool and CVE-2026-99163 string-read tool as
  external facts/tools; no source code from them is bundled or copied.
- Kernel symbols, structure offsets and CVE facts are public information.
- Test-device logs and traces under `evidence/` are the author's own
  records, included as evidence; they contain no third-party data and
  have device identifiers (Wi-Fi MAC, SSID) redacted.

## PYB110 6.18.21 port additions — MPL-2.0

The port additions in this repository (trace-only chain, `src/fake.rs`,
`src/profile_pyb110.rs`, `docs/CHAIN.md`, README updates and `evidence/`)
are released under MPL-2.0 together with the upstream harness; see
`NOTICE`.

## PD2505 6.12.58 port additions — MPL-2.0

The independent `pd2505/` crate (chain implementation, `docs/pd2505/`,
and the build scripts) is released under MPL-2.0 together with the rest
of this repository; see `NOTICE`. The crate has no external Rust
dependencies (`Cargo.lock` contains only this package).

## Kernel-derived data — GPL-2.0

`pd2505/work/ksyms_raw.txt` (124051 `name` + link-address pairs recovered
from the kernel image of the author's own device) is embedded into the
PD2505 payload at build time. Structure offsets and link-time addresses
in `pd2505/src/profile.rs` and the `docs/` tables are likewise factual
data derived from that device image/BTF. The Linux kernel is licensed
under GPL-2.0 (with the Linux-syscall-note); the license text is kept in
`LICENSES/GPL-2.0.txt`. No Linux source code is redistributed here —
only symbol names/addresses and numeric offsets.

## Behavioral references

- `Aoki-Shinshi/CVE-2026-99490` (MPL-2.0): the upstream harness kept in
  `src/` and described in `LICENSE`/`NOTICE`.
- `mlc727/CVE-2026-99490` (AGPL-3.0) was read as a behavioral reference
  for the PD2505 chain (timing/topology of the wacom race and the
  manager-side late-load). No source code or documentation text from it
  is copied or bundled; `pd2505/` is an independent implementation, so no
  AGPL material is distributed in this repository.

## Evidence payloads

- `evidence/p3payload/liblog.orig.so` is an unmodified copy of the
  Android Open Source Project `liblog` used in the page-cache hook
  experiments. It is licensed under Apache-2.0; the license text is in
  `LICENSES/Apache-2.0.txt`.
- `evidence/p3payload/libp3log.so`, `libp3probe.so` and
  `libp3probe2.so` are builds of the probe sources kept next to them and
  fall under this repository's MPL-2.0 terms.

## Not bundled

The KernelSU manager APK, its embedded `libksud.so` / `kernelsu.ko`, the
`ksu-syms.txt` static symbol table and the PD2505 payload's runtime
artifacts (`ksyms_live.txt`, `ksud_path`, `kptr_dummy`, session marker
files) are not part of this repository. The manager binaries are
executed in place from the installed manager APK; the PD2505 payload
regenerates its kallsyms view per boot from the embedded snapshot.
