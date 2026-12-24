# Shark 提权后端设计

> 状态：架构基线 v1（已落地，实施记录见 §15）  
> 适用范围：Shark 单产品线（原 Lite）  
> 关联文档：[施工方案](PRIVILEGE_BACKEND_IMPLEMENTATION.md)、[AGENTS.md](../AGENTS.md)

## 1. 目标

本设计解决四个问题：

1. 把“Shell 接入通道”“根管理器”“CVE 提权后端”三类概念拆开，避免继续使用一个枚举同时承担多种语义。
2. 删除 Full/Lite 双产品线、Dynamic 模式、Shark Shell 自有后端等已经决定移除的能力。
3. 让未来来自桌面 CVE 工程的后端可以按统一包格式接入，不修改 `MainActivity` 主流程。
4. 统一后端执行契约和管理器注入契约：
   - 各后端仍可保留不同的 argv/env；
   - 应用层只看到 `BackendAdapter -> CommandSpec` 和 `ManagerResolver -> ManagerSpec`；
   - 后端是否成功不能只信 `exit 0`，必须由应用侧 `RootVerifier` 验证。

## 2. 已冻结的约束

以下约束优先于历史实现：

| 项 | 约束 |
|---|---|
| 产品线 | 只保留单一 `Shark`，即当前 Lite 线；删除 Full/Lite flavor、`-lite` 版本后缀、`Shark Lite` 文案 |
| 构建 | 删除 `BuildConfig.LITE`、`SHARK_LITE`、Full/Lite 双 `jniLibs`/manual 配置 |
| 构建排除 | 删除全部按内核、机型、品牌变体裁剪的构建选项（`sharkVivo`、`sharkVivo61821`、`sharkWacom`、`sharkWacom61258`、`sharkOnly61821` 及对应的 `BuildConfig`/`packaging.excludes`）；不再通过 Gradle property 去掉某个内核或机型支持，所有 `VERIFIED` 后端及其 profile 入口全量构建 |
| KSU KO 加载 | **有全量 kallsyms 的 vivo/iQOO 机型使用 KernelSU 管理器的 `late-load` 方案加载 KSU KO（以 143204、99490 的 live-kallsyms + `ksud late-load` 实现为基线），禁止作为 fallback 的预绑定符号 + `finit_module` 路径**；无全量且操作者明确允许的 `legacy_prebound` 例外当前仅 `cve_2026_98260/k6_12_81_gc3e244`；后端源码需要修改时，只能改 `/Users/tubi/Desktop/CVE REPO/<仓库名>/` 的最新副本，原 `/Users/tubi/Desktop/CVE-*` 仓库只读 |
| Dynamic | 删除 `ManagerKind.DYNAMIC`、Dynamic Switching、hot manager switch、universal ksud |
| Shark Shell | 删除 Shark Shell 自有后端、自有 Binder、无线 ADB 配对、starter、`ShellServer`、`ShellBinder`、`BinderDelivery` |
| Shell 通道 | 只保留外部 `shell.stellar` 与 `shell.shizuku` |
| 根管理器 | 根管理器（KernelSU 系、APatch、Magisk 等）是依赖/profile，不是提权后端本身 |
| 提权后端 | 后端以 CVE 工程为单位，做成可插拔的 backend bundle |
| 未验证后端 | `CVE-2026-145930` 暂不接入发布后端，只保留研究态，不进入 APK 和后端索引 |
| 运行模式 | 不存在运行中动态切换后端/管理器；管理器在任务开始前确定性解析一次 |
| 入口格式 | 不假设设备有 Python；入口只能是 arm64 ELF 或 `/system/bin/sh` 脚本 |
| 成功判据 | 后端退出码不是最终判据；应用侧 `RootVerifier` 独立验证 root |

## 3. 当前代码需要拆开的部分

| 当前对象 | 问题 | 目标 |
|---|---|---|
| `PrivBackend`（`Privileged.kt`） | 混合了 Shell 通道和权限级别，且包含待删除的 `SELF` | 仅保留 `ShellChannel` 抽象，具体为 Stellar/Shizuku |
| `PrivService.pick()` | 带副作用的全局隐式选择，UI/Boot/越狱层直接依赖 | 由 `BackendController` + `ShellChannel` 显式管理 |
| `ManagerKind`（`MainActivity.kt`） | 混合管理器品牌和 `DYNAMIC` 模式 | 拆成 `RootManagerProfile` 与 `ManagerId`；删除 `DYNAMIC` |
| `ExploitKind`（`MainActivity.kt`） | 把 CVE、内核版本、lib 名称和运行参数混在一个枚举 | 拆成 `BackendId` + `BackendProfile` |
| `JailbreakCore` 的 release 表和 `buildEnv()` | 内核映射、payload 路径、管理器环境变量硬编码 | 迁入 backend 描述文件和 `ManagerLegacyEnvMapper` |
| `SharkShell*`、`shell/*`、`cpp/starter.cpp`、`adb_pairing.cpp` | 自有 Shell 后端 | 删除 |
| `runRootCommand()`、`Bootstrap`、`cleanModuleDirs` | 多处硬编码 `su`/`ksud`/`/data/adb` 路径 | 下沉到管理器适配器 |
| `UpdateChecker` 的 `apkFull/apkLite` | 遗留双产品线资源 | 改为单一 APK 资产 |

## 4. 领域模型

```text
BackendId
  └─ BackendDescriptor
       ├─ BackendProfile
       │    ├─ DeviceContext 匹配
       │    ├─ ExecutionContext (APP | SHELL)
       │    ├─ ManagerPolicy
       │    └─ VerifySpec
       ├─ BackendAdapter
       └─ BackendBundle (entry + files)

ManagerId
  └─ RootManagerProfile
       └─ RootManagerAdapter（包名、APK、libksud、模块、legacy token）

ShellChannel
  ├─ shell.stellar
  └─ shell.shizuku

运行期：
BackendController
  -> BackendRegistry.match(DeviceContext)
  -> ManagerResolver.resolve(ManagerPolicy)
  -> BackendAdapter.buildCommand(BackendRequest)
  -> BackendRunner.run(CommandSpec)
  -> RootVerifier.verify(VerifySpec)
  -> History / Logs / Snapshot
```

### 4.1 术语

- **Backend**：一个可独立运行的提权工程，例如 `cve_2026_143204`。
- **BackendProfile**：同一后端下针对内核、机型、上下文或执行变体的配置。
- **ExecutionContext**：
  - `SHELL`：通过 Stellar/Shizuku 的 uid 2000 Shell 上下文执行；
  - `APP`：直接由应用进程以应用 UID 执行。
- **ShellChannel**：外部 Shell 接入通道，只允许 Stellar 和 Shizuku。
- **ManagerSpec**：应用解析出的根管理器运行描述，不是“后端”。
- **CommandSpec**：应用与 Runner 之间唯一的命令描述，屏蔽各 CVE 参数差异。
- **BackendRunner**：无语义地启动进程、收集日志、处理超时和取消。
- **RootVerifier**：应用侧独立判断 root 是否成立。
- **BackendStatus**：`RESEARCH`、`CANDIDATE`、`VERIFIED`、`DEPRECATED`。

## 5. 命名规范

### 5.1 稳定 ID

全部使用小写 ASCII、下划线/点分隔，禁止空格、包名、版本号。

```text
backend_id  := cve_<year>_<number> | custom_<slug>
profile_id  := [a-z0-9_]+
manager_id  := <family>[.<variant>]
channel_id  := shell.stellar | shell.shizuku
```

示例：

```text
cve_2026_98260
cve_2026_99490
cve_2026_99491
cve_2026_143204
cve_2026_143466
cve_2026_97935
cve_2026_99233
```

CVE 编号必须保留完整数字。桌面上的 `CVE-2026-145930` 写作：

```text
cve_2026_145930
```

但该 ID 当前只允许出现在 `research/backends/`，不得出现在发布 `backends/` 或 APK 中。

Manager ID 示例：

```text
ksu
ksu.fina
ksu.next
ksu.baka
ksu.sukisu
ksu.yuki
ksu.sukisu_nova
apatch
magisk
su
```

### 5.2 Profile ID

`profile_id` 由后端自行定义，但必须是稳定的 `lower_snake`，例如：

```text
k6_18_21
k6_12_58
k6_12_58_real_cred
app_context
shell_context
```

### 5.3 文件、目录和资产

```text
backends/
  <backend_id>/
    backend.json
    files/
      profiles/
      configs/
      scripts/
    LICENSE
    NOTICE

research/
  backends/
    <backend_id>/
      ...

app/app/src/main/jniLibs/arm64-v8a/
  libshark_backend_<backend_id>.so
  libshark_backend_<backend_id>_<helper>.so

APK 运行时：
  filesDir/backends/<backend_id>/      # 由 assets 解压得到的数据目录
  nativeLibraryDir/libshark_backend_*  # 只放可执行入口/辅助 ELF
```

规则：

- 入口 ELF 必须命名为 `libshark_backend_<backend_id>.so`；
- 同后端辅助 ELF 命名为 `libshark_backend_<backend_id>_<helper>.so`；
- 数据/配置/脚本不得放进 `jniLibs`，应放 `backends/<id>/files/`，构建时进 `assets/backends/<id>/`；
- 不能从 `filesDir` 或外部存储 `chmod +x` 后直接执行 ELF；Android 10+ 的可执行文件应从 `nativeLibraryDir` 运行；
- `research/` 目录不参与 APK 构建，不生成 backend index。
- 构建不得按内核、机型、品牌或后端 profile 提供“排除某个变体”的 Gradle property、`BuildConfig` 开关或 `packaging.excludes`；所有通过 `VERIFIED` 审核的后端入口均随包构建。当前唯一保留的 ABI 限制是既有的 `arm64-v8a`。

### 5.4 环境变量

应用向后端提供统一的 `SHARK_*` 变量：

```text
SHARK_BACKEND_PROTOCOL=1
SHARK_BACKEND_ID=cve_2026_143204
SHARK_BACKEND_PROFILE=k6_18_21
SHARK_BACKEND_CONTEXT=shell
SHARK_BACKEND_DATA_DIR=...
SHARK_BACKEND_NATIVE_DIR=...
SHARK_BACKEND_RESULT=<可选结果文件>
SHARK_MANAGER_SPEC=<manager.json 路径>
SHARK_MANAGER_ID=ksu.fina
SHARK_MANAGER_PACKAGE=me.yuki.fina
SHARK_MANAGER_APK=...
SHARK_MANAGER_NATIVE_DIR=...
SHARK_MANAGER_KSUD=...
SHARK_MANAGER_MODULE=kernelsu
```

旧变量 `PYB110_*`、`CHAIN_MANAGER`、`KSU_PACKAGE` 只允许在旧后端 adapter/兼容映射中出现，不能出现在 `MainActivity`、`BackendController`、`BackendRunner` 或 `backend.json` 的公共接口里。

### 5.5 日志、事件、偏好

- Log tag：`SharkBackend`
- 事件名：
  ```text
  backend.match
  backend.start
  backend.exit
  backend.timeout
  backend.cancel
  backend.verify.ok
  backend.verify.fail
  manager.resolve
  manager.missing
  manager.mismatch
  ```
- 事件字段统一为 `key=value`：
  ```text
  backend=cve_2026_143204 profile=k6_18_21 context=shell manager=ksu.fina
  ```
- SharedPreferences：`shark_backend`
  - `backend_id`
  - `profile_id`
  - `manager_id`
  - `status`
  - 不使用旧 `pyb110` 中的 `manager`/`exploit_method` 作为新配置源。

## 6. 后端 Bundle 规范

`backends/<backend_id>/backend.json` 是构建和运行时的唯一入口描述。

### 6.1 目录结构

```text
backends/cve_2026_143204/
  backend.json
  files/
    profiles/
      k6_18_21.json
    scripts/
    manifests/
  LICENSE
  NOTICE
```

### 6.2 `backend.json` 字段

| 字段 | 必填 | 说明 |
|---|---:|---|
| `schema` | 是 | 当前为 `1` |
| `id` | 是 | `cve_*` / `custom_*` |
| `displayName` | 是 | 显示名称，使用完整 CVE 编号 |
| `status` | 是 | 仅打包 `VERIFIED` |
| `entry` | 是 | 入口 ELF 名称或脚本相对路径 |
| `adapter` | 否 | 自定义 `BackendAdapter` 类名；省略时使用 `ManifestBackendAdapter` |
| `profiles` | 是 | 一个或多个 `BackendProfile` |
| `files` | 否 | 需要解压的数据文件清单 |
| `source` | 否 | 研究仓库来源、commit、构建说明，仅诊断用 |

每个 profile：

| 字段 | 必填 | 说明 |
|---|---:|---|
| `id` | 是 | profile 稳定 ID |
| `context` | 是 | `app` 或 `shell` |
| `match` | 是 | 设备上下文匹配条件 |
| `args` | 否 | 传给入口的 argv 片段 |
| `env` | 否 | 额外环境变量，仅允许白名单字段 |
| `managerPolicy` | 否 | 根管理器依赖与选择策略 |
| `loadPolicy` | 否 | KSU KO 加载策略：`ksu_late_load`（默认）或操作者明确允许的 `legacy_prebound`；vivo/iQOO 仅 `gc3e244` 例外 |
| `verify` | 是 | root 验证方式 |
| `timeoutMs` | 否 | 默认 180000 |
| `notes` | 否 | 设备/风险说明，不参与逻辑 |

`match` 支持：

```json
{
  "kernelRelease": "6.18.21-android17-5-g5489049a8442-ab16881216-4k",
  "kernelSeries": "6.18.21",
  "manufacturer": "oneplus",
  "model": "PYB110",
  "sdk": 37,
  "arch": "arm64-v8a",
  "fingerprint": "optional"
}
```

一个字段可以精确字符串、字符串数组或正则表达式；匹配结果要按“设备+内核精确 > 内核精确 > 内核家族”排序。

### 6.3 示例

```json
{
  "schema": 1,
  "id": "cve_2026_143204",
  "displayName": "CVE-2026-143204",
  "status": "VERIFIED",
  "entry": "libshark_backend_cve_2026_143204.so",
  "adapter": "com.shark.kty.backend.adapter.Cve2026143204Adapter",
  "profiles": [
    {
      "id": "k6_18_21",
      "context": "shell",
      "match": {
        "kernelRelease": "6.18.21-android17-5-g5489049a8442-ab16881216-4k",
        "manufacturer": "oneplus"
      },
      "args": [],
      "env": {},
      "managerPolicy": {
        "required": true,
        "supported": ["ksu.fina", "ksu"],
        "default": "ksu.fina"
      },
      "verify": {
        "type": "managerLive",
        "manager": "ksu.fina"
      },
      "timeoutMs": 240000
    }
  ]
}
```

### 6.4 入口契约

- 前端必须把入口打包为 arm64 ELF（优先）或可被 `/system/bin/sh` 执行的脚本；
- 不允许把 Python 脚本当作默认入口。像 `CVE-2026-97935` 的 `run_until_root.py`，接入前必须改写成 ELF 或 `/system/bin/sh` 包装；
- 入口通过 `SHARK_BACKEND_*` 和 `SHARK_MANAGER_*` 接收信息；
- 入口内部继续使用自己的算法和参数，不要求改成统一 CLI；
- 应用读取 stdout/stderr 作为日志；可选读取 `SHARK_BACKEND_RESULT` 指向的 JSON 结果；
- 退出码建议：
  ```text
  0   流程完成，等待 RootVerifier
  10  内核/设备不匹配
  11  前置条件不满足
  12  利用失败
  13  安全中止
  14  超时/外部中止
  ```
- 退出码只用于“流程是否跑完”，最终 root 结论由 `RootVerifier` 产生。

### 6.5 后端状态

```text
RESEARCH    研究目录，不打包、不展示
CANDIDATE   已导入但未完成验证
VERIFIED    通过验证，可进入发布目录
DEPRECATED  保留但不推荐
```

`CVE-2026-145930` 当前只允许在 `research/backends/cve_2026_145930/`，不进入 `backends/`、不生成 index、不出现在 APK。

## 7. 统一执行契约

### 7.1 BackendAdapter

```kotlin
interface BackendAdapter {
    val id: BackendId

    fun match(context: DeviceContext): List<BackendProfileMatch>

    suspend fun buildCommand(request: BackendRequest): CommandSpec

    suspend fun verifyResult(
        result: ProcessResult,
        request: BackendRequest
    ): BackendResult
}
```

`BackendRequest` 至少包含：

```text
backend: BackendDescriptor
profile: BackendProfile
context: ExecutionContext
device: DeviceContext
manager: ManagerSpec?
shellChannel: ShellChannel?
dataDir: File
nativeDir: File
```

### 7.2 CommandSpec

```kotlin
data class CommandSpec(
    val backendId: BackendId,
    val profileId: String,
    val context: ExecutionContext,
    val argv: List<String>,
    val env: Map<String, String>,
    val cwd: String? = null,
    val timeoutMs: Long = 180_000,
    val resultFile: String? = null,
    val expectedExitCodes: Set<Int> = setOf(0)
)
```

`BackendRunner` 只负责执行 `CommandSpec`，不感知 CVE、profile、manager 或 shell 实现。`CommandSpec` 的 argv/env 由 adapter 决定，所以各 CVE 可以保留不同的实际命令。

### 7.3 通用与自定义 adapter

- **ManifestBackendAdapter**：从 `backend.json` 的 profile `args`/`env` 模板生成 `CommandSpec`；
- **Custom adapter**：当需要动态计算参数、改 profile、处理多阶段流程或特殊 KMI/管理器行为时，使用独立 Kotlin adapter；
- 两者都不能例外：最终都返回 `CommandSpec`，交给同一个 `BackendRunner`。

## 8. 统一管理器注入契约

### 8.1 ManagerSpec

```kotlin
data class ManagerSpec(
    val id: ManagerId,
    val family: ManagerFamily,
    val displayName: String,
    val packageName: String,
    val apkPath: String?,
    val nativeLibDir: String?,
    val ksudPath: String?,
    val moduleName: String,
    val legacyToken: String?,
    val kmi: String? = null,
    val capabilities: Set<ManagerCapability> = emptySet()
)
```

同时输出到文件：

```text
SHARK_MANAGER_SPEC=<dataDir>/manager.json
```

`manager.json` 是跨后端唯一的新管理器输入格式；旧后端不直接读它时，由 adapter 翻译成旧变量。

### 8.2 ManagerPolicy

```json
{
  "required": true,
  "supported": ["ksu.fina", "ksu"],
  "default": "ksu.fina"
}
```

解析顺序固定：

1. 取 `supported` 与已安装管理器交集；
2. 若用户固定的管理器在交集内，使用用户选择；
3. 否则使用 `default`；
4. 否则按 `supported` 顺序取第一个已安装管理器；
5. 无可用项：在启动后端之前失败，返回 `MANAGER_MISSING` 或 `MANAGER_MISMATCH`。

这不是动态模式，也没有 hot switch；每次任务开始前只解析一次，任务运行期间不变。

### 8.3 旧变量映射

旧变量只能由 `ManagerLegacyEnvMapper`/各后端 adapter 输出，统一映射规则：

| 后端 | 旧接口 | 来源 |
|---|---|---|
| `cve_2026_98260` | `PYB110_MANAGER`；部分载荷使用 `CHAIN_MANAGER` | `ManagerSpec.legacyToken` / `ManagerSpec.packageName` |
| `cve_2026_99491` | `PYB110_MANAGER`（短 token） | `ManagerSpec.legacyToken` |
| `cve_2026_99490` | `CHAIN_MANAGER`（包名） | `ManagerSpec.packageName` |
| `cve_2026_143204` | `KSU_PACKAGE`（包名） | `ManagerSpec.packageName` |
| `cve_2026_143466` | profile/config 内 manager 字段 | adapter 写配置 |
| `cve_2026_97935` | 改造后的入口/配置 | adapter 写配置 |

应用层、Controller、Runner、UI 不得直接出现这些旧变量名。

### 8.4 `ksud` 定位

`ksud` 查找统一由 `ManagerResolver`/`KsuManagerAdapter` 完成：

- 通过包名定位 APK；
- 通过 APK/native library 目录定位 `libksud.so`；
- 兼容被重命名的 `libksud.so` 候选；
- 解析模块名和 legacy token；
- 必要时通过当前 Shell 通道做可执行性/文件存在性探测。

后端不再重复实现 `pm path` + 路径猜测逻辑。

### 8.5 KSU KO 加载策略与 vivo legacy 例外

这是全局硬约束：

- **有全量 kallsyms 的 vivo/iQOO profile 必须使用 KernelSU 管理器的 `late-load` 流程加载 KSU KO**；
- **禁止**把旧式“预绑定符号 + `finit_module`/`ksud insmod`”作为 late-load fallback；
- 以 `CVE-2026-143204`、`CVE-2026-99490` 仓库的 live-kallsyms + `ksud late-load` 方案作为实现基线；
- 没有全量 kallsyms 且操作者明确允许的 profile 可声明 `loadPolicy: "legacy_prebound"`，保留原路径；当前唯一例外是 `cve_2026_98260/k6_12_81_gc3e244`。

统一表达方式：

```json
"loadPolicy": "ksu_late_load"
```

`ManagerSpec` 增加 `capabilities`，其中 `ksu.late_load` 表示管理器适配器能解析出可执行的 late-load 能力（`ksudPath`/`packageName`/必要 KMI 参数）。`ManagerResolver` 校验：

```text
profile.loadPolicy == "ksu_late_load"
&& ManagerSpec.capabilities contains "ksu.late_load"
```

不满足时在启动后端前返回 `MANAGER_LATE_LOAD_UNAVAILABLE`。vivo/iQOO 还允许明确声明的 `legacy_prebound`（当前仅 `gc3e244`）；该策略不要求 `ksu.late_load`，但不得伪装成 late-load 成功。

职责划分：

- `KsuManagerAdapter`：解析已安装管理器、`libksud.so`/`ksud`、包名、模块名和 late-load 所需参数；不把预绑定符号写死。
- `BackendAdapter`：把 `ManagerSpec` 传给后端入口，并把 `SHARK_MANAGER_*` 映射为该后端需要的旧参数；如果后端源码自身仍固定走 `finit_module`，必须先在 CVE 工作副本中改造为 late-load，adapter 不得伪装成成功。
- `RootVerifier`：late-load 成功后验证 `managerLive`/`kernelsu Live` 和 uid 0；只看 `exit 0` 不算成功。
- 日志必须能区分 `load_policy=ksu_late_load` 与 `legacy_prebound`；除明确例外外，vivo profile 不允许出现旧的 `finit_module`/`ksud insmod` 执行记录。

### 8.6 CVE 工作副本规则

只要需要修改任何提权 CVE 仓库的源码、脚本、profile 或构建配置：

1. 先把最新原仓库复制到：
   ```text
   /Users/tubi/Desktop/CVE REPO/<原仓库目录名>/
   ```
   例如：`/Users/tubi/Desktop/CVE REPO/CVE-2026-143204/`。
2. 所有适配修改只发生在 `CVE REPO` 下的副本；
3. `/Users/tubi/Desktop/CVE-*` 原仓库保持只读，不得修改；
4. Shark 应用只从 `CVE REPO` 副本导入标准化 backend bundle；
5. 修改后的副本要保留原仓库的 LICENSE/NOTICE、来源 commit 和修改说明。

目前在适配中明确作为 late-load 参考的仓库是：

```text
CVE-2026-143204
CVE-2026-99490
```

## 9. 执行上下文和通道

| 上下文 | 执行方式 | 前提 |
|---|---|---|
| `APP` | 应用进程内 `ProcessBuilder` | 后端入口可执行，应用 UID 能访问资源 |
| `SHELL` | `shell.stellar` 优先，`shell.shizuku` 回退 | 外部 Shell 通道已连接且已授权 |

Shell 选择规则：

```text
Stellar -> Shizuku
```

没有 Shark Shell，也没有自有 ADB 配对链路。

## 10. 后端匹配与选择

`DeviceContext` 至少包含：

```text
kernelRelease
kernelSeries
arch
sdk
manufacturer
model
fingerprint
selectedManager
```

`BackendRegistry.match(DeviceContext)` 返回多个 `BackendProfileMatch`，不再使用 `JailbreakCore.kindFor()` 的单值映射。排序：

1. 设备/内核精确匹配；
2. 内核精确匹配；
3. 内核系列/正则匹配；
4. 用户指定优先于自动默认，但用户仍只能在匹配列表内选择。

运行期间不允许切换后端或管理器。默认匹配结果可以推荐，但不能静默换成另一个未声明的后端。

## 11. RootVerifier

`VerifySpec` 支持以下策略：

| 类型 | 说明 |
|---|---|
| `uid0` | 校验执行身份为 uid 0 |
| `managerLive` | 校验指定管理器模块处于 Live/可用状态 |
| `kernelMarker` | 校验内核 marker |
| `custom` | 由对应 adapter 的 `verifyResult` 实现 |

约束：

- 后端退出 `0` 只代表流程完成；
- `RootVerifier` 失败时结果为 `ROOT_UNVERIFIED`，不得写入成功历史；
- root 验证必须使用应用侧自己的探测逻辑，不能只解析后端自报的内容；
- 验证过程记录 `backend`/`profile`/`manager`/`verify` 字段，便于定位。

## 12. 生命周期、并发与错误

- 同一时间只允许一个 backend 任务运行，由 `RunLock` 保证；
- 任务状态通过 `BackendController` 的 snapshot 暴露；
- 取消任务时终止进程并等待退出，清理临时文件；
- 管理器安装/卸载/更新、Shell binder 断开时使缓存失效；
- 不使用动态 fallback：解析不到 manager/profile 就失败，用户看到明确错误。

错误码建议：

```text
BACKEND_NOT_VERIFIED
BACKEND_NOT_FOUND
PROFILE_NOT_FOUND
CONTEXT_UNAVAILABLE
SHELL_CHANNEL_UNAVAILABLE
SHELL_PERMISSION_REQUIRED
SHELL_PERMISSION_DENIED
MANAGER_MISSING
MANAGER_MISMATCH
MANAGER_LATE_LOAD_UNAVAILABLE
KERNEL_UNSUPPORTED
ENTRY_MISSING
TIMEOUT
CANCELLED
ROOT_UNVERIFIED
UNKNOWN
```

## 13. 现有对象到目标对象的映射

| 现有 | 目标 |
|---|---|
| `PrivBackend.SELF` | 删除 |
| `PrivBackend.STELLAR` | `shell.stellar` |
| `PrivBackend.SHIZUKU` | `shell.shizuku` |
| `ManagerKind.KERNELSU` | `manager_id = ksu` |
| `ManagerKind.FINASU` | `manager_id = ksu.fina` |
| `ManagerKind.NEXT` | `manager_id = ksu.next` |
| `ManagerKind.BAKASU` | `manager_id = ksu.baka` |
| `ManagerKind.SUKISU` | `manager_id = ksu.sukisu` |
| `ManagerKind.YUKISU` | `manager_id = ksu.yuki` |
| `ManagerKind.SUKISU_NOVA` | `manager_id = ksu.sukisu_nova` |
| `ManagerKind.DYNAMIC` | 删除 |
| `ExploitKind.CVE61821` | `cve_2026_98260` 的对应 profile |
| `ExploitKind.WACOM61821` | `cve_2026_99491` 的对应 profile |
| `ExploitKind.WACOM61258X` | `cve_2026_99490` 的对应 profile |
| `SharkShell.kt` | 删除 |
| `ShellServer.java` / `ShellBinder.java` / `BinderDelivery.java` | 删除 |
| `ShellSupervisor.kt` / `ShellSupervisorService.kt` | 删除或仅保留无自有 Shell 的审计结果 |
| `Bootstrap.kt` | 后移或删除，不再作为全量产品线能力 |
| `BuildConfig.LITE` 分支 | 删除，当前 Lite 行为为唯一行为 |

## 14. 验收标准

1. 只有 `Shark` 一个产品线，APK 名称/版本不带 `-lite`，没有 `Shark Lite`。
2. 代码中不再存在 `BuildConfig.LITE`、`SHARK_LITE`、`ManagerKind.DYNAMIC`、`SharkShell`、`PrivBackend.SELF`。
3. 不再有 `ShellServer`、`ShellBinder`、`BinderDelivery`、`starter.cpp`、`adb_pairing.cpp`。
4. Shell 只来自 Stellar/Shizuku。
5. 业务层不再直接拼 `su`/`ksud`/`/data/adb` 路径。
6. 新后端只需增加 `backends/<id>/`、manifest 和可选 adapter，不修改 `MainActivity`。
7. `BackendRegistry` 支持同一内核匹配多个后端/profile。
8. `ManagerSpec` 是唯一管理器输入；旧变量只存在于 mapper/adapter。
9. 每个 `VERIFIED` backend 必须通过 `RootVerifier`，退出 `0` 不等于成功。
10. `CVE-2026-145930` 不在发布 `backends/`、index、APK 中，只存在于研究目录。
11. 97935 或其他 Python 后端接入前已经改成 ELF 或 `/system/bin/sh` 入口。
12. 不再存在 `sharkVivo`、`sharkVivo61821`、`sharkWacom`、`sharkWacom61258`、`sharkOnly61821` 等构建裁剪选项，也没有按内核/机型/品牌删除 `libshark_backend_*` 的 `packaging.excludes`；所有 `VERIFIED` 后端及其 profile 入口都进入构建产物。
13. 所有有全量 kallsyms 的 vivo/iQOO profile 使用 `loadPolicy = ksu_late_load` 和管理器 `ksu.late_load` 能力；不存在作为 late-load fallback 的预绑定符号 + `finit_module`。唯一 `legacy_prebound` 例外是 `cve_2026_98260/k6_12_81_gc3e244`。
14. 任何需要修改的 CVE 仓库都有 `/Users/tubi/Desktop/CVE REPO/<仓库名>/` 工作副本；原始 `/Users/tubi/Desktop/CVE-*` 目录未被修改。以最新 `CVE-2026-143204`、`CVE-2026-99490` 的 late-load 方案为基线。


## 15. 实施记录（2026-12-23）

本节记录落地时对基线的最小扩展与当前发布范围；硬性约束未放宽。

### 15.1 已落地模块

- `BackendId` / `BackendDescriptor` / `BackendProfile` / `BackendStatus` / `DeviceContext` / `ExecutionContext`
- `BackendManifest` / `BackendBundleLoader`
- `BackendRegistry` / `BackendCatalog`
- `BackendAdapter` / `ManifestBackendAdapter` / 六个 CVE adapter
- `ManagerId` / `ManagerProfile` / `ManagerPolicy` / `ManagerSpec` / `ManagerResolver` / `RootManagerAdapter` / `KsuManagerAdapter` / `ManagerLegacyEnvMapper`
- `ShellChannel` / `StellarShellChannel` / `ShizukuShellChannel` / `ShellChannels`
- `BackendRunner` / `CommandSpec` / `ProcessResult`
- `VerifySpec` / `RootVerifier`
- `BackendController` / `BackendRequest` / `BackendResult`
- Gradle `prepareSharkBackends`：只读取 `backends/` 中 `VERIFIED` 项，生成 `assets/backends/backend_index.json` 并复制入口/辅助 ELF。
- `tools/build_backends.py`、`tools/import_backend.py`、`backends/_template/`、`research/backends/`。

### 15.2 对基线契约的扩展

- `BackendProfile.entry`：同一 CVE 后端可能需要多个内核入口（例如 98260 的 `libk*.so`），profile 可覆盖 descriptor 的默认 entry。
- `BackendProfile.loadPolicy`：`ksu_late_load`（默认）或 `legacy_prebound`；当前只有 `cve_2026_98260/k6_12_81_gc3e244` 使用后者。
- `BackendStager`：SHELL 上下文启动前把 `files/` 通过 Stellar/Shizuku 复制到 `/data/local/tmp/shark_backend/<id>/`，避免应用私有 `filesDir` 对 shell 不可读；多 MB 的 `files/ksyms/` 只复制 profile env 引用的那一份。APP 上下文继续使用私有目录。
- `BackendDescriptor.nativeFiles`：声明不作为 profile 入口、但必须随包的辅助 ELF（如 143204 的 `umh_ksu_helper`、vivo wrapper 使用的 ELF）。
- `VerifySpec.requireUid0`：在 `managerLive` 之后追加 uid 0 检查。
- `ManagerLegacyEnvMapper` 保留在 `backend/manager/`，旧变量字面量集中在 `backend/legacy/LegacyManagerEnv.kt`；grep 只会命中 legacy 层。
- 旧变量映射：98260/99491 使用 `PYB110_MANAGER`，99491 realcred 额外使用 `CVE99491_KSU_MANAGER`，99490 使用 `CHAIN_MANAGER`，143204 使用 `KSU_PACKAGE`，143466/97935 使用 `UAR_MANAGER`。

### 15.3 当前发布后端

| 后端 | profiles | 状态 | 说明 |
| --- | ---: | --- | --- |
| `cve_2026_98260` | 28 | VERIFIED | 27 个 late-load（含 6 个改造 gate 与 g0a092 非 gate 路径）；`gc3e244` 为唯一 legacy_prebound |
| `cve_2026_99490` | 2 | VERIFIED | PD2505 6.12.58 + 6.18.21 g7fcbff P3；均 late-load |
| `cve_2026_99491` | 4 | VERIFIED | real_cred 三个 profile + vivo 6.12.58 w61258；均 late-load |
| `cve_2026_143204` | 2 | VERIFIED | 6.18.21 app + 6.12.58 vivo shell |
| `cve_2026_143466` | 1 | VERIFIED | 6.12.58 gdf8d34 |
| `cve_2026_97935` | 1 | VERIFIED | 静态 ELF，无设备 Python |

研究态：`cve_2026_145930`、`cve_2026_99233`。上述 98260/99491/99490 的改造 profile 已进入发布目录，但设备级验证仍未执行。

### 15.4 设备验证边界

当前执行环境没有连接 Android 设备，因此 host 构建、单元测试、静态 grep gate 和 APK
内容校验已完成；Stellar/Shizuku 授权、APP/SHELL 上下文、管理器缺失/不匹配、
vivo 冷启动 late-load、退出 0 但 `RootVerifier` 失败等设备级回归仍需在真机完成。
SHELL 上下文现在会把 backend `files/` 通过 shell 通道暂存到 `/data/local/tmp`；
该暂存路径和真实 SELinux 权限也属于设备回归项。
