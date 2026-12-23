# AGENTS.md

本文件约束所有在本仓库内工作的 coding agent。开始任务前先阅读：

1. [提权后端设计](docs/PRIVILEGE_BACKEND_DESIGN.md)
2. [提权后端施工方案](docs/PRIVILEGE_BACKEND_IMPLEMENTATION.md)
3. [提权后端接入指南](docs/PRIVILEGE_BACKEND_INTEGRATION.md)
4. 当前任务的 `git status` 与相关源文件

设计文档是架构基线；施工方案是实施顺序。两者与临时需求冲突时，先说明冲突点并等待确认；不要自行恢复已删除架构。

## 项目概况

- Android 应用：`Shark`（单产品线，原名/原 Lite 线）
- applicationId：`com.shark.kty`
- Kotlin + Jetpack Compose + COUI-Kit `17.0.2`
- 仓库已完成单产品线与 backend bundle 迁移；历史 Full/Lite、Shark Shell、DYNAMIC 代码已删除，**不要重新引入**。
- 主要构建入口：
  ```bash
  cd app
  ./gradlew :app:assembleDebug
  ./gradlew :app:assembleRelease
  ```

## 硬性架构约束

### 产品线

- 只允许单一 `Shark` 产品线。
- 不允许重新引入：
  - `full` / `lite` product flavor；
  - `versionNameSuffix = "-lite"`；
  - `Shark Lite`、`-lite` 版本后缀、`manual_lite.md`；
  - `BuildConfig.LITE`、`SHARK_LITE`、Full/Lite 双 jniLibs 或双 APK 资产选择。
- 当前 Lite 的实际可见能力就是新 Shark 的基线；Full 独有逻辑应按施工方案删除或迁移，不得藏在新的运行时开关里。
- 不再保留现有的按内核、机型、品牌变体裁剪的构建选项：
  - 禁止恢复 `sharkVivo`、`sharkVivo61821`、`sharkWacom`、`sharkWacom61258`、`sharkOnly61821`；
  - 禁止恢复 `VIVO_IQOO_SUPPORT`、`VIVO_61821_SUPPORT`、`WACOM61821_SUPPORT`、`WACOM61258_SUPPORT`、`ONLY_61821`；
  - 禁止通过 `packaging.excludes`、条件 sourceSet 或 Gradle property 删除某个内核、机型或后端 profile 的 `libshark_backend_*`/`libk*.so`；
  - 所有 `VERIFIED` 后端及其 profile 入口都必须随包构建；某设备不支持某 profile 只能由运行时 `match` 判定，不能由构建开关排除；
  - 保留现有 `arm64-v8a` ABI 过滤，不得以本规则为由改变 ABI 支持范围。

### 已删除能力

以下能力不得重新引入，也不得作为 fallback：

- Dynamic Switching、`ManagerKind.DYNAMIC`；
- hot manager switch；
- universal ksud / `libksud_universal.so`；
- Shark Shell 自有后端；
- `ShellServer`、`ShellBinder`、`BinderDelivery`；
- `SharkShell`、`SharkShellActivator`；
- `starter.cpp`、`adb_pairing.cpp`；
- 无线 ADB 配对启动自有 Shell 的链路；
- 以 Shark Shell 为依赖的自动越狱/开机 keeper 链路；
- `PrivBackend.SELF`。

Shell 通道只能是外部：

```text
shell.stellar
shell.shizuku
```

根管理器（KernelSU 系、APatch、Magisk 等）不是提权后端，只是后端依赖/profile。

### KSU KO 加载与 CVE 工作副本

- **有全量 kallsyms 的 vivo/iQOO profile 必须使用 KernelSU 管理器的 `late-load` 方案加载 KSU KO**；以 `CVE-2026-143204`、`CVE-2026-99490` 的 live-kallsyms + `ksud late-load` 实现为基线。
- 禁止把“预绑定符号 + `finit_module`/`ksud insmod`”作为 late-load 的 fallback；不得在 adapter 中伪装成 late-load 成功。
- 没有全量 kallsyms 且操作者明确允许的 profile 可声明 `loadPolicy: "legacy_prebound"`，保留原 prebound + `ksud insmod` 路径。当前唯一例外是 `cve_2026_98260/k6_12_81_gc3e244`；新增例外必须记录在 profile notes、`NOTICE` 和 README。
- `ksu_late_load` profile 必须校验 `ManagerSpec.capabilities` 包含 `ksu.late_load`；缺失时返回 `MANAGER_LATE_LOAD_UNAVAILABLE`，启动前失败。`legacy_prebound` profile 不要求该能力，但不得被当作 late-load 成功。
- `KsuManagerAdapter` 负责解析 `ksud`/`libksud.so`、包名、模块和 late-load 参数；`BackendAdapter` 负责让后端入口走 late-load，不能再自己实现一套预绑定符号加载。
- 任何需要修改 CVE 仓库代码、脚本、profile 或构建配置的情况：
  1. 先把**最新的**原仓库复制到 `/Users/tubi/Desktop/CVE REPO/<原仓库目录名>/`，例如 `/Users/tubi/Desktop/CVE REPO/CVE-2026-143204/`；
  2. 所有修改只在该副本进行；
  3. `/Users/tubi/Desktop/CVE-*` 原始仓库保持只读，不得修改其中任何文件；
  4. Shark 应用只从 `CVE REPO` 下的工作副本导入标准化 backend bundle。
- 如果某个旧 vivo 后端仍包含预绑定符号 + `finit_module` 路径，先在其 `CVE REPO` 工作副本中改造成 late-load；不能直接把它加入发布 `backends/`，除非操作者明确将其列为 `legacy_prebound` 例外并记录（当前仅 `gc3e244`）。

## 后端模型约束

### 命名

必须遵守设计文档的 ID 规则：

```text
backend_id  := cve_<year>_<number> | custom_<slug>
profile_id  := [a-z0-9_]+
manager_id  := <family>[.<variant>]
channel_id  := shell.stellar | shell.shizuku
```

- 后端 ID 使用完整 CVE 数字，例如 `cve_2026_143204`，不得截断为 `cve_2026_14320`。
- 文件/目录：
  - `backends/<backend_id>/backend.json`
  - `backends/<backend_id>/files/...`
  - `app/app/src/main/jniLibs/arm64-v8a/libshark_backend_<backend_id>.so`
  - `research/backends/<backend_id>/` 只放研究态后端。
- 日志 tag 使用 `SharkBackend`；事件使用 `backend.*`、`manager.*`。
- 环境变量使用 `SHARK_BACKEND_*`、`SHARK_MANAGER_*`。

### CVE 后端状态

- 允许状态：`RESEARCH`、`CANDIDATE`、`VERIFIED`、`DEPRECATED`。
- 只有 `VERIFIED` 后端可以进入 `backends/`、构建索引和 APK。
- **`CVE-2026-145930` 当前是研究态**：只允许放 `research/backends/cve_2026_145930/`，不得加入 `backends/`、不得打包 entry、不得进入 UI/后端索引，除非操作者明确确认已验证并明确要求接入。
- 新后端不能因为“代码能编译”就自动视为 VERIFIED；必须完成设备/内核 root 验证和 `RootVerifier` 验证。

### 后端捆绑格式

- 后端由 `backends/<id>/backend.json` 描述。
- 后端入口必须是 arm64 ELF（放 `jniLibs`）或 `/system/bin/sh` 可执行脚本（放 assets 数据目录）。
- 不在设备上假设有 Python。Python 入口（如 `run_until_root.py`）接入前必须改成 ELF 或 `/system/bin/sh` 入口。
- ELF 必须从 `nativeLibraryDir` 运行，不能从可写 `filesDir` 或外部存储 `chmod +x` 后直接执行。
- backend 数据/配置由 assets 解压到 `filesDir/backends/<id>/`。
- `backend.json` 的 profile 至少包含：`id`、`context`、`match`、`verify`、`managerPolicy`（如需要）和 `timeoutMs`。
- 构建 Gradle 任务只读取 `backends/` 中 `VERIFIED` 项，不依赖桌面绝对路径。

### 执行契约

- 任何后端都必须通过 `BackendAdapter -> CommandSpec -> BackendRunner` 执行。
- 不得在 `MainActivity` 或 UI 层新增 `when (exploitKind)` / CVE 分支，不得在 UI 层拼 `su`、`ksud`、`sh -c` 或直接调用 `PrivService.newProcess`。
- `BackendRunner` 必须保持后台无关：只接收 `CommandSpec`，负责启动、日志、超时、取消；不感知 CVE、manager 或 shell 实现。
- 各后端的 argv/env 可以不同，但差异必须封装在 `BackendAdapter` 中。
- 如果只是简单静态参数，可用 `ManifestBackendAdapter`；复杂多阶段/KMI/参数计算用自定义 `BackendAdapter`。
- 退出码 0 只代表流程跑完，不代表 root 成功；必须由应用侧 `RootVerifier` 独立验证。
- `RootVerifier` 失败必须返回 `ROOT_UNVERIFIED`，不能写入成功历史。

### 管理器注入

- 应用只产生 `ManagerSpec`；上层不得直接设置 `PYB110_MANAGER`、`CHAIN_MANAGER`、`KSU_PACKAGE`。
- 上述旧变量只允许在：
  - 旧后端 `BackendAdapter`；
  - `ManagerLegacyEnvMapper`；
  - 明确标注的 `legacy/` 兼容层。
- 管理器选择在任务开始前由 `ManagerResolver` 按固定顺序解析一次：
  1. 用户固定且兼容；
  2. profile 默认；
  3. `supported` 顺序第一个已安装；
  4. 失败（`MANAGER_MISSING` / `MANAGER_MISMATCH`）。
- 不允许运行中自动切换管理器，不引入 Dynamic 模式或 hot switch。
- `ksud`/APK/lib 目录探测统一由 `ManagerResolver`/`KsuManagerAdapter` 完成，后端不再各自重复一套路径猜测。
- 后端不再自行查找包管理器；只读 `SHARK_MANAGER_SPEC` 或 `SHARK_MANAGER_*`。

## 代码位置和设计边界

- 后端新代码放在 `com.shark.kty.backend` 下，不在 `MainActivity.kt` 继续堆叠后端逻辑。
- `MainActivity.kt` 只保留 UI、状态收集、导航；业务调用 `BackendController`。
- 旧 `PrivBackend`/`PrivService`/`ManagerKind`/`ExploitKind` 已删除，不得恢复。
- `JailbreakCore` 的原 release 映射、`runnerLib()`、`buildEnv()` 已迁入 backend/profile/adapter/legacy 层。
- `Bootstrap`、`ShellSupervisor`、`AutoJailbreaker`、`BootFlow` 等 full-only 链路按 P1 审计删除；不得为它们恢复 Shark Shell。
- 不修改桌面上的 `CVE-*` 研究目录；只能通过导入工具/人工方式复制标准 bundle 到本仓库。
- 不改变 `applicationId com.shark.kty`，除非操作者明确要求。
- 保留现有 COUI 17.0.2 与现有 Duotone 图标规范；不要把 UI 图标改回 Material 图标导入。
- 保留第三方 license/NOTICE；导入后端时一并保留其许可/声明文件。

## 构建和验证要求

- 修改后至少运行：
  ```bash
  cd app
  ./gradlew :app:assembleDebug
  ```
- 影响发布/打包、清单、权限、native libs 或资源时，再运行：
  ```bash
  ./gradlew :app:assembleRelease
  ```
- 不再使用 `:app:assembleLiteRelease`、`:app:assembleFullDebug` 等旧 flavor 任务；迁移完成后也不应存在这些任务。
- 有单元测试的任务补充/运行对应测试（如 `:app:testDebugUnitTest`）。
- 运行 grep gate，确认没有把旧架构带进业务代码：
  ```bash
  # 在仓库根目录执行
  rg -n "BuildConfig\\.LITE|SHARK_LITE|Shark Lite|ManagerKind\\.DYNAMIC|SharkShell|PrivBackend\\.SELF" app/app/src
  rg -n "sharkVivo|sharkVivo61821|sharkWacom|sharkWacom61258|sharkOnly61821|VIVO_IQOO_SUPPORT|VIVO_61821_SUPPORT|WACOM61821_SUPPORT|WACOM61258_SUPPORT|ONLY_61821" app
  rg -n "PYB110_MANAGER|CHAIN_MANAGER|KSU_PACKAGE" app/app/src/main/java
  ```
  第二个 grep 中不得出现按内核/机型裁剪的构建选项；第三个 grep 的命中必须是 adapter/legacy 中的显式映射，否则改为 `ManagerSpec`。
- 若适配 CVE 仓库代码，检查 vivo/iQOO 分支不再出现预绑定符号 + `finit_module` 的 KSU KO 加载路径；必须由 late-load 完成，并保留验证证据（`kernelsu ... Live` 等）。`legacy_prebound` 例外仅限操作者明确列出的 profile（当前 `gc3e244`）。
- 如果 lint 有既有基线错误，不得新增同类错误；在改动说明里列出新增警告与处理情况。
- 设备验证涉及 root/内核时，必须记录：设备/内核/版本、Shell 通道及授权状态、manager、backend/profile、验证结果。

## Agent 工作流程

1. 读 `docs/PRIVILEGE_BACKEND_DESIGN.md`、`docs/PRIVILEGE_BACKEND_IMPLEMENTATION.md`、`docs/PRIVILEGE_BACKEND_INTEGRATION.md` 和本文件。
2. 检查 `git status`；不要覆盖或回退用户未提交的修改。
3. 确认当前施工阶段；按 P0→P1→P2→P3→P4→P5 顺序推进，不跳阶段。
4. 改代码前读相关文件；改动跨文件时优先用 `apply_patch`，并保持阶段可编译。
5. 运行构建/测试/grep gate。
6. 向操作者报告：完成了什么、验证了什么、尚存哪些已知问题、是否触碰了 legacy 兼容路径。
7. **不要自行 git commit 或 push**，除非操作者明确要求。
8. 不要为了“让测试通过”而恢复已删除架构、放宽匹配、默认接受未验证后端或绕过 RootVerifier。

## 禁止模式速查

| 禁止 | 正确做法 |
|---|---|
| 在 `MainActivity` 加 CVE `when` 分支 | 新增 `backends/<id>/backend.json` + adapter |
| 在 UI 拼 `su -c` / `ksud` | `BackendAdapter.buildCommand()` 或 manager adapter |
| 直接读 `PYB110_MANAGER` / `CHAIN_MANAGER` / `KSU_PACKAGE` | `ManagerSpec`/`BackendController` |
| 以 `exit 0` 判定 root 成功 | `RootVerifier` 独立验证 |
| 运行中自动换 manager | 启动前固定解析一次 |
| 恢复 Shark Shell / ADB 配对作为 fallback | 明确失败并提示外部 Stellar/Shizuku 授权 |
| 用 `-PsharkVivo` / `-PsharkWacom` / `ONLY_61821` 等构建选项去掉内核/机型/后端变体 | 所有 VERIFIED 后端全量打包，设备匹配交给 `BackendProfile.match` |
| vivo/iQOO 用预绑定符号 + `finit_module` 加载 `ksu.ko` | 使用 `ManagerSpec` 的 KSU `late-load`；仅操作者明确列出的 `legacy_prebound` 例外保留原路径 |
| 直接修改 `/Users/tubi/Desktop/CVE-*` 原仓库 | 先复制最新仓库到 `/Users/tubi/Desktop/CVE REPO/<原目录名>/`，只改副本 |
| 接入未验证的 CVE-2026-145930 | 保留 `research/backends/`，不打包 |
| 在设备上运行 Python 脚本 | 先移植为 ELF 或 `/system/bin/sh` 入口 |
| 从 `filesDir` 直接执行 ELF | ELF 放 `jniLibs`/`nativeLibraryDir` |
| 恢复 Full/Lite flavor 或 `-lite` 文案 | 单产品线 Shark |

## 当前后端状态（2026-12-23）

发布目录 `backends/` 仅包含 VERIFIED：

```text
cve_2026_98260   28 个 profile；27 个 late-load，gc3e244 为唯一 legacy_prebound 例外
cve_2026_99490   PD2505 6.12.58 + 6.18.21 g7fcbff P3；均走 late-load
cve_2026_99491   real_cred 三个 profile + vivo 6.12.58 w61258；均走 late-load
cve_2026_143204  6.18.21 app + 6.12.58 vivo shell
cve_2026_143466  6.12.58 gdf8d34
cve_2026_97935   6.12.58 gdf8d34；静态 ELF 入口
```

研究目录 `research/backends/`（不参与构建/索引/APK）：

```text
cve_2026_145930  研究态，不打包
cve_2026_99233   读写原语已验证，cred/root 收尾未验证
```

导入/校验工具：

```text
tools/build_backends.py --cve-repo "/Users/tubi/Desktop/CVE REPO"
tools/import_backend.py --check backends
```

设备验证未完成前，不要把新的预绑定符号 + `finit_module`/`ksud insmod` 路径加入
`backends/`；先在 CVE REPO 工作副本改造成管理器 late-load。`gc3e244` 的
`legacy_prebound` 是操作者确认的唯一例外。
