# Shark 使用手册

Shark 是单一产品线的 Android 临时 Root 工具，applicationId 为 `com.shark.kty`。
它通过外部 **Stellar**（优先）或 **Shizuku** 以 shell 身份运行设备端 CVE 提权后端，
成功后由 KernelSU 系管理器加载 LKM，并交由应用侧 `RootVerifier` 独立验证 root。

> 当前版本已移除 Full/Lite 双版本、Shark Shell、无线 ADB 配对、starter、
> Dynamic Switching、管理器热切换和 universal ksud。只保留外部 Shell 通道。

## 快速开始

1. 安装要使用的管理器 APK：KernelSU、KernelSU Next、FinaSU、BakaSU、
   SukiSU Ultra、YukiSU 或 SukiSU Nova。管理器 APK 不随 Shark 分发。
2. 启动 Stellar 或 Shizuku，并授权 Shark 的 shell 权限。
3. 在首页选择 ROOT 管理器。Shark 会在任务开始前只解析一次管理器；任务运行期间
   不会切换管理器。
4. 在「提权后端」中选择当前内核匹配的后端/profile。
5. 按需打开拓展功能（软重启、清理模块目录、SUSFS、VFS 等）。
6. 点「一键越狱」，等待日志出现 `SharkBackend: root 已验证`。

## 提权后端

后端以 CVE 工程为单位，随包构建的 `VERIFIED` 后端如下：

| 后端 | 主要 profile | 执行上下文 | 说明 |
| --- | --- | --- | --- |
| CVE-2026-98260 | 28 个 6.18.21 / 6.12.69 / 6.12.58 / 6.12.38 / 6.12.23 / 6.6.118 / 6.6.127 / 6.1.157 profile | shell | POSIX CPU timer UAF；27 个管理器 late-load，1 个 legacy_prebound |
| CVE-2026-99490 | 6.12.58 gdf8d34（vivo PD2505），6.18.21 g7fcbff P3 | shell | Wacom shared->pen UAF；管理器 late-load |
| CVE-2026-99491 | 6.18.21 g7fcbff / g5489049，6.12.69 gb1d12d48，6.12.58 gdf8d34 w61258 | shell | real_cred / w61258；管理器 late-load |
| CVE-2026-143204 | 6.18.21 g5489049（app），6.12.58 gdf8d34（shell） | app / shell | TCP OOO-queue UAF；管理器 late-load |
| CVE-2026-143466 | 6.12.58 gdf8d34 | shell | stale pinet6；管理器 late-load |
| CVE-2026-97935 | 6.12.58 gdf8d34 | shell | tracing histogram UAF；静态 ELF 入口，无 Python 依赖 |

`CVE-2026-145930` 仍为研究态，只存在于 `research/backends/`，不会进入 APK。
`CVE-2026-99233` 目前只有已验证的读写原语，cred/root 收尾未验证，同样保持研究态。
CVE-2026-98260 的 `k6_12_81_gc3e244` 没有全量 kallsyms，按操作者确认作为
`legacy_prebound` 例外保留原 prebound + `ksud insmod` 路径；`k6_12_58_g0a092`
在上游 `K61258_plant.c` 中 `gate = 0`，源码本来就是 non-gate `ksud late-load`，
按原路径接入；其余 vivo/iQOO profile 均走管理器 late-load。

## vivo / iQOO late-load 规则

有全量 kallsyms 的 vivo/iQOO profile 声明 `loadPolicy: "ksu_late_load"`，解析出的
`ManagerSpec.capabilities` 必须包含 `ksu.late_load`；缺少能力时，Shark 会在启动
后端前返回 `MANAGER_LATE_LOAD_UNAVAILABLE`。没有全量 kallsyms 且明确标记为
`legacy_prebound` 的 profile 保留原路径（当前仅 `k6_12_81_gc3e244`），不伪装成
late-load 成功。

## 成功判定

后端退出码 0 只代表流程结束。Shark 会独立检查：

- `/proc/modules` 中 `kernelsu ... Live`；
- 管理器 `ksud debug su` 或 `su` 返回 uid 0；
- profile 声明的其他验证条件。

验证失败会返回 `ROOT_UNVERIFIED`，不会写入成功历史。

## 拓展功能

- **越狱后软重启**：成功后按设定时间执行 `ctl.restart zygote`。
- **越狱后清理模块目录**：通过管理器 `ksud debug su` 清理模块目录。
- **SUSFS 支持**：仅对支持的内核/profile 显示。
- **VFS 支持**：仅对 6.18.21 的兼容 profile 显示。

## 异常处理

| 错误码 | 含义 / 处理 |
| --- | --- |
| `KERNEL_UNSUPPORTED` | 当前 `uname -r` 没有匹配的 VERIFIED profile |
| `SHELL_CHANNEL_UNAVAILABLE` | Stellar/Shizuku 未连接 |
| `SHELL_PERMISSION_REQUIRED` | 外部 Shell 通道尚未授权 |
| `MANAGER_MISSING` | 未安装支持的根管理器 |
| `MANAGER_MISMATCH` | 已安装管理器不在该 profile 的 supported 列表 |
| `MANAGER_LATE_LOAD_UNAVAILABLE` | vivo/iQOO late-load profile 缺少 `ksu.late_load` 能力，或 profile 未声明合法加载策略 |
| `TIMEOUT` | 后端执行超时 |
| `ROOT_UNVERIFIED` | 后端退出 0，但应用侧 root/manager 验证失败 |
| `UNKNOWN` | 其他后端或运行时错误，查看日志 |

## 构建与验证

```bash
cd app
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
```

后端 bundle 位于仓库根目录 `backends/<backend_id>/`。构建任务
`prepareSharkBackends` 只读取 `VERIFIED` 项，生成
`assets/backends/backend_index.json`，并把入口 ELF 复制到 `jniLibs/arm64-v8a/`。
研究态后端只放在 `research/backends/`，不参与构建。

仅用于自己的设备；运行前请备份数据，并了解内核漏洞链可能造成重启或数据丢失。
