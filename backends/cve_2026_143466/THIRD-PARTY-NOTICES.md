# Third-party notices

## Repository code — GPL-2.0-only

`src/`, `tools/`, `scripts/`, `Makefile`, `docs/` and the READMEs are
Copyright (c) 2026 CVE-2026-143466 research contributors, licensed under
GPL-2.0-only (`LICENSE`, `NOTICE`, `LICENSES/GPL-2.0-only.txt`).

## Vulnerability disclosure (reference only, no code bundled)

- CVE-2026-143466 (stale `pinet6` after `IPV6_ADDRFORM`), part of the
  "Use-After-Rebirth" TCP socket role-transition class reported by Hyunwoo
  Kim (`@v4bel`).  The upstream research and PoC are at
  <https://github.com/V4bel/UAR>.  No upstream code is bundled or copied.
- Kernel fix `31c5ea8a3296e1486ac34bccea452bfe8c0bb1f9` ("ipv6: Remove
  IPV6_ADDRFORM", 6.12.121+).  The vulnerable-build facts follow the public
  report and kernel sources; no kernel source or firmware image is bundled.

## Adapted techniques — GPL-2.0-only (same organization)

- The tracefs kprobe read pattern (`capable`/`@addr` triggered by
  `finit_module`, `tcp_getsockopt` for a child `sk`, `module_sect_read`
  gate leak), the vivo gate zeroing (`hooks_defend` `phle` and
  `module_notify_list+0x40` `nhle`), the private mount namespace with a
  live kallsyms view and dummy `kptr_restrict`, the FinaSU
  `libksud.so late-load` endgame, and the flat-JSON runtime profile loader
  (`src/profile.c`, `src/profile.h`) are adapted from the author's
  CVE-2026-143204 repository (GPL-2.0-only).
- The perf `REGS_INTR` leak, blocked-`pt_regs` fake `sk_buff`, second-RCU
  slab-page reclaim, `sock_ofree` subtract writes and the child-armed
  kprobe check are original work of this repository.

## Target build metadata (not code)

- `device/gdf8d34/` contains kernel config, a 124051-entry symbol table and
  a BTF blob extracted from the target build
  `6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k`.
- `device/pyb110-g5489049/` and `device/g805aa6adea19/` contain kernel
  config, symbol tables (144226 / 142328 entries) and BTF blobs extracted
  from `6.18.21-android17-5-g5489049a8442-ab16881216-4k` and
  `6.18.21-android17-5-g805aa6adea19-abogki576585092-4k`.  These are public
  kernel metadata; no kernel source, firmware image or proprietary binary
  is bundled.
- Device facts (vivo PD2618 / V2618A, Android 17 build
  `PD2618C_A_17.0.11.7.W10`, the `hooks_defend` module and the FinaSU
  manager package name) are recorded for reproducibility.

## External components (not bundled)

- FinaSU (`me.yuki.fina`) / KernelSU `libksud.so` and `kernelsu.ko` are
  supplied by the device; not distributed here.
- No third-party crates or C libraries beyond the toolchain libc are used.
