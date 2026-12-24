# Third-party notices

## Repository code — GPL-2.0-only

`src/`, `tools/`, `profiles/`, `docs/`, `notes/`, the READMEs and the
profile file are Copyright (c) 2026 CVE-2026-97935 research contributors,
licensed under GPL-2.0-only (`LICENSE`, `NOTICE`,
`LICENSES/GPL-2.0-only.txt`).

## Vulnerability disclosure (reference only, no exploit code bundled)

- CVE-2026-97935 (Linux kernel tracing named histogram trigger UAF).
  Introduced by Linux commit `a4072fe85ba3` ("tracing: Add a clock attribute
  for hist triggers"); fixed upstream by commit
  `6ede78d0563a2a3ae3e46f9c07cedb5d79645429` (Linux 7.3-rc3).
- The vulnerable-build facts and structure layouts follow the public CVE
  report, kernel sources and the target build's BTF/symbol metadata.
  No upstream exploit or PoC source is bundled or copied.

## Adapted techniques — GPL-2.0-only (same organization)

- The tracefs kprobe read pattern (`capable`/`@addr` triggered by
  `finit_module`, `module_sect_read` gate leak), the vivo gate zeroing
  (`hooks_defend` `phle` and `module_notify_list+0x40` `nhle`), the private
  mount namespace with a live kallsyms view and dummy `kptr_restrict`, and
  the FinaSU `libksud.so late-load` endgame are adapted from the author's
  CVE-2026-143466 repository (GPL-2.0-only), which in turn credits
  CVE-2026-143204 (GPL-2.0-only).
- The named hist trigger UAF trigger, IPv6 `MCAST_MSFILTER` reclaim, fake
  `hist_trigger_data`/`tracing_map` write primitive, runtime profile
  loader, and clean-boot validation are original to this repository.

## Trace-format reference — MPL-2.0 (no Rust source bundled)

- `CVE-2026-99490` (`pd2505/src/trace.rs`), Copyright (c) 2026
  Aoki-Shinshi, MPL-2.0. Its kmem raw-trace record format and reference
  parser informed the C parser in `src/cve97935.c`; no source file from that
  project is bundled. The MPL-2.0 text is included at
  `LICENSES/MPL-2.0.txt` for the referenced project.

## Target build metadata (not code)

- `device/gdf8d34/` contains a kernel config, a 124051-entry symbol table
  and a BTF blob extracted from the target build
  `6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k`. These are public
  kernel metadata; no kernel source, firmware image or proprietary binary
  is bundled.
- Device facts (vivo PD2618 / V2618A, Android 17 build
  `PD2618C_A_17.0.11.7.W10`, the `hooks_defend` module and the FinaSU
  manager package name) are recorded for reproducibility.

## External components (not bundled)

- FinaSU (`me.yuki.fina`) / KernelSU `libksud.so` and `kernelsu.ko` are
  supplied by the device; they are not distributed here.
- No third-party C libraries beyond the toolchain libc are used; the
  runtime profile loader is part of this repository.
