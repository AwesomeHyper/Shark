# Shark 使用手册

Shark 通过自托管 Shark Shell（完整版）或 Stellar / Shizuku（Lite）以 shell 身份驱动设备端 exploit，拿到临时内核权限后加载所选管理器的 LKM。首次使用先完成特权服务授权，再一键越狱。

> 支持范围按完整 `uname -r` 精确匹配，当前代码内置 31 个内核构建、13 类 exploit 入口，覆盖 6.18.21、6.12.81、6.12.69、6.12.58、6.12.38、6.12.23、6.6.127、6.6.118、6.1.157。部分 vivo 与 Wacom 链只在对应构建开关开启时提供，实际可选方式以信息卡中的「漏洞利用方式」为准。

## 快速开始

1. 先安装要用的 ROOT 管理器（KernelSU / FinaSU / KernelSU-Next / BakaSU / SukiSU Ultra / YukiSU / SukiSU Nova，**暂不支持 ci 版本的 KernelSU Next**）。
2. 激活特权服务：完整版在首页点「无线调试」按通知完成配对激活，或点「有线 ADB」在电脑上执行界面给出的命令，直到状态卡显示「Shark Shell 已授权」；Lite 版启动 **Stellar（推荐）** 或 **Shizuku** 并授权 Shark。
3. 在首页「ROOT 管理器」下拉选择目标管理器；想用 `Dynamic Switching` 时选择该项。同一内核有多个漏洞链时，在信息卡「漏洞利用方式」中切换。
4. 按需打开拓展功能。
5. 点「一键越狱」，等待日志出现 `DONE`。普通模式随后打开管理器授权 root；`Dynamic Switching` 在拓展功能里选择目标管理器完成切换并打开它。
6. 若日志显示 **MODULE NOT LOADED**，无需重启，可直接再次尝试；若上一轮失败留下了 holder，按下方异常处理操作。

每次进入 App 会自动检查更新：Gitee Releases 优先，GitHub 兜底；发现新版本会弹窗，可直接下载并交给系统安装器。也可在「关于」页手动点「检查更新」。

## 权限与准备

- **完整版**使用自托管 Shark Shell：通过无线调试配对或界面提供的有线 ADB 命令启动内嵌的 shell server，之后由 App 直接调用。**Lite** 使用 Stellar 优先、Shizuku 兜底。
- **管理器必须先安装**：ksud 不随包内置，运行时从管理器 APK 的 `lib/arm64` 原地执行；`Dynamic Switching` 使用内置的通用 loader。
- **建议在干净开机后执行**；`Dynamic Switching` 首次必须在没有已加载 KSU 的干净 boot 下运行。每个内核入口按完整 `uname -r` 精确匹配，未匹配的机型会提示不支持。
- `Dynamic Switching` 首次加载后可在拓展功能里热切换管理器，不需要重启；普通模式换管理器仍需重启。

## 一键越狱流程

**preflight**（内核 release / trace 通道）→ **漏洞链提权**（CVE-2026-98260 POSIX CPU timer UAF，或 CVE-2026-99491 / CVE-2026-99490 Wacom HID UAF）→ **cred 子进程一次性 `ksud late-load`** → 等模块与 `su` → **收尾**（管理器初始化、卸载内核防护、SUSFS、VFS、截图服务恢复、拉起管理器）。

- 98260 各内核有独立的 `K*_plant.c`，共享引擎在 `plant_core.inc`；vivo 机型（6.12.23 / vivo 构建的 6.12.58 / 6.6.127 / PD2606 等）会在唤醒 root 子进程前处理 `vr.ko` 使用的 tracepoint 槽位；6.6.127 与 6.12.58 OS7（`gdd6fd5c98918` 等）还要走 `hooks_defend` 加载门旁路。
- Wacom 链使用独立引擎（`libk61821w/r.so`、`libk61258w.so`、`libk61258WX.so`），不复用 98260 的 fake cred 流程；其中 `libk61258WX.so` 是预编译 99490 引擎，失败时以 payload 自身返回值为准。
- **快路径**常见为 2–4 秒，W61258 持久写链文档记录约 1.4–1.9 秒；回收未命中、门禁重试或额外收尾会拉长时间，属正常波动。
- **失败与重试**：98260 入口失败后 plant 持有的页会转交给 holder，同一 boot 可直接再点一次；Wacom 链若提示 PARKED/stale，按提示重启后再试。任何情况下都不要手工 kill 或 reap holder。

## 功能说明

- **首页**：特权服务状态卡、一键越狱入口、ROOT 管理器下拉、拓展功能、使用手册；信息卡显示内核版本、漏洞利用方式、设备型号、系统指纹与 SELinux 状态。
- **日志**：本次运行的实时流式日志。
- **历史**：每次运行保存一份 `.log`；点开看全文，左滑条目露出「导出」按钮，可分享给其他应用。
- **关于**：版本号、检查更新、源代码 / 社区 / 问题反馈入口，以及 AboutLibraries 生成的依赖清单和离线内置的开源许可全文。
- **拓展功能**：按当前内核与机型能力显示，包括越狱后禁用安全弹窗（仅欧加系）、越狱后软重启及时间、越狱后清理模块目录、越狱后卸载内核安全防护（仅欧加系）、打偏后追页重试、开机自动越狱（仅完整版）、SUSFS 支持、VFS 支持（仅 6.18.21）、管理器热切换（仅完整版且检测到通用模块已加载）。
- **Droidspaces 支持**（仅完整版、6.18.21）：点「下载模块」获取 GitHub 上 `Droidspaces-LKM` 的最新 release zip，确认后保存到 `Download/Shark/`，再到管理器里刷入；模块不内置在 APK 中。
- **Lite 版差异**：不提供自托管 Shark Shell、Dynamic Switching、热切换、Droidspaces、自动越狱与无障碍自启动；详见 Lite 使用手册。

## 两种 root 方式

### 普通模式

在 ROOT 管理器里选一家，App 用这家管理器 APK 自带的 `ksud` 加载它自己的 LKM。这就是该管理器原生的 root 环境。普通模式下换管理器还是需要重启。

### 拓展模式（Dynamic Switching）

在 ROOT 管理器里选 `Dynamic Switching`。App 会用内置的 `libksud_universal.so` 加载通用 KSU LKM（初始管理器是 KernelSU）。加载完成后，拓展功能里会出现「管理器热切换」：选中目标管理器即可切换，App 会自动重开目标管理器。切换只改内核里的 manager profile，不卸载模块、不重启。

通用 KO 和 stock KSU 同名同 hook，所以第一次必须在没有 KSU 的干净开机状态下加载；已经加载了 `kernelsu` 时不能热替换。

## 异常处理

| 日志 | 处理动作 |
| --- | --- |
| `PROBE_FAIL` / `kernel mismatch` | 当前内核不在支持列表（只按精确 `uname -r` 匹配）。 |
| `MANAGER` / `KSUD_MISSING` | 先安装对应的管理器 APK 再运行。 |
| `STALE_PLANT` | 上一轮 plant 仍在运行或已转成 holder；等它稳定或直接重启后重试。 |
| `PLANT_FAIL` | plant 会保留 holder 并退出；按日志提示在同一 boot 重试或重启。 |
| `LATE_LOAD_FAIL` | 模块未在限定时间内出现；查看日志里的 ksud 输出，确认管理器版本匹配后直接重试。 |
| `EXIT=13`（`page event ids not found` / `votes=0`） | 关闭开发者选项中的系统跟踪（“录制跟踪记录”“跟踪可调试应用”等）后重启，再立即运行。 |
| 运行后内存占用持续升高 | 探测阶段会临时开启/扩大 ftrace 缓冲区，异常退出时可能残留；root shell 执行 `echo 0 > /sys/kernel/tracing/tracing_on`、`echo 1 > /sys/kernel/tracing/buffer_size_kb` 还原，重启也会恢复。 |
| 同一内核下管理器加载失败 | 原版 KernelSU 失败时可换 KernelSU-Next（v3.4.2 已验证）。 |
| 内核崩溃/重启 | 属竞态 UAF 的固有风险，重启后再跑；若上次自动越狱触发 panic，App 会自动关闭自动越狱开关。 |

## 运行方式

- App 按完整 `uname -r` 选择入口并直接以原生库（`nativeLibraryDir`）原地运行；98260 入口的子进程 cwd/HOME/TMPDIR 在 App filesDir，不向 `/data/local/tmp` 部署工具。Wacom 链可能使用 `/data/local/tmp` 下的 workdir 或临时 KO 文件。
- 当前入口家族包括：CVE-2026-98260 的 `libk61821*.so`、`libk61269.so`、`libk61238.so`、`libk61258*.so`、`libk61223.so`、`libk66118.so`、`libk66127.so`、`libk61157.so`，以及 Wacom 的 `libk61821w.so` / `libk61821r.so` / `libk61258w.so` / `libk61258WX.so`。实际加载哪一个由 App 的 `JailbreakCore` 按 release 与构建开关决定，以日志首行 `Starting ...` / `EXPLOIT=...` 为准。
- SUSFS guard 与 Hybrid Mount VFS provider 均来自 App 内置原生库；SUSFS 只对支持的内核与入口开放，VFS 仅 6.18.21，具体以拓展功能页面显示为准。
- 所有链都按精确 `uname -r` 匹配；未匹配时点击「一键越狱」直接提示机型不受支持。
- 仅用于自己的设备，使用前自行备份数据。
