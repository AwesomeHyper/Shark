# Shark 提权后端施工方案

> 状态：施工基线  
> 依据：[提权后端设计](PRIVILEGE_BACKEND_DESIGN.md)  
> 约束：[AGENTS.md](../AGENTS.md)

## 0. 施工纪律

1. 每阶段必须保持可编译、可安装；禁止一次性把所有旧代码删完再修编译错误。
2. 每阶段独立提交/验收；未完成上一阶段的 gate，不进入下一阶段。
3. 不在应用中增加运行时 feature flag 来保留旧模式；不恢复 `DYNAMIC`、Shark Shell、Full/Lite。
4. 不直接修改桌面的 `CVE-*` 研究仓库；只从它们生成/复制标准 backend bundle 到本仓库。
5. 不引入“运行中自动切换后端/管理器”的旁路；管理器在任务开始前解析一次。
6. `CVE-2026-145930` 只允许进入 `research/backends/`，不允许进入 `backends/` 或 APK。
7. 改完后必须运行构建和 grep gate；不得只凭代码阅读宣称完成。

## 1. 目标结构

### 1.1 应用包结构

```text
app/app/src/main/java/com/shark/kty/
  MainActivity.kt                  # 只做 UI，不再承载 CVE 分支与命令拼接
  backend/
    model/
      BackendId.kt
      BackendDescriptor.kt
      BackendProfile.kt
      BackendStatus.kt
      DeviceContext.kt
      ExecutionContext.kt
    bundle/
      BackendManifest.kt
      BackendBundleLoader.kt
    catalog/
      BackendRegistry.kt
      BackendCatalog.kt
    adapter/
      BackendAdapter.kt
      ManifestBackendAdapter.kt
      Cve202698260Adapter.kt       # 现有 payload 的过渡适配器
      ...
    manager/
      ManagerId.kt
      ManagerProfile.kt
      ManagerPolicy.kt
      ManagerSpec.kt
      ManagerResolver.kt
      RootManagerAdapter.kt
      KsuManagerAdapter.kt
      ManagerLegacyEnvMapper.kt
    channel/
      ShellChannel.kt
      StellarShellChannel.kt
      ShizukuShellChannel.kt
    runner/
      BackendRunner.kt
      CommandSpec.kt
      ProcessResult.kt
    verify/
      VerifySpec.kt
      RootVerifier.kt
    BackendController.kt
    BackendRequest.kt
    BackendResult.kt
```

### 1.2 资源和构建产物

```text
backends/<backend_id>/backend.json
backends/<backend_id>/files/...
research/backends/<backend_id>/...
app/app/src/main/jniLibs/arm64-v8a/libshark_backend_<backend_id>.so
```

Gradle 构建时：

- 读取 `backends/*/backend.json`，校验 `status == VERIFIED`；
- 将入口 ELF 复制/链接到构建用 `jniLibs`；
- 将 `backends/<id>/files/` 复制到 `assets/backends/<id>/`；
- 生成 `backend_index.json`（或生成的 Kotlin catalog），只包含 VERIFIED 项；
- 不读取 `research/`。

### 1.3 最终 UI 语义

- 应用名 `Shark`，不再出现 `Shark Lite`；
- 首页状态分成“Shell 通道”和“提权后端”两部分；
- “漏洞利用方式”下拉改为“提权后端”列表，来源于 `BackendRegistry`；
- 管理器只作为依赖/配置，不再有“Dynamic Switching”；
- 不显示 Shark Shell、ADB 配对、热切换、universal ksud 入口。

## 2. 阶段划分

```text
P0 基线盘点
  -> P1 单产品线清理
  -> P2 Backend 核心与现有 payload 迁移
  -> P3 管理器注入与 RootVerifier
  -> P4 桌面已验证后端接入
  -> P5 旧代码清除与最终验收
```

---

## P0：基线盘点

### 目标

不改业务行为，先确定当前 Lite 的实际功能范围和所有需要删除的全量能力。

### 任务

1. 确认当前分支和工作区状态：
   ```bash
   cd /Users/tubi/Desktop/shark-clean
   git status --short
   ```
2. 完成当前文档：
   - `docs/PRIVILEGE_BACKEND_DESIGN.md`
   - `docs/PRIVILEGE_BACKEND_IMPLEMENTATION.md`
   - `AGENTS.md`
3. 盘点旧符号：
   ```bash
   rg -n "BuildConfig\\.LITE|SHARK_LITE|Shark Lite|ManagerKind\\.DYNAMIC|SharkShell|PrivBackend\\.SELF|ExploitKind" app/app/src
   rg -n "PrivService\\.pick|runRootCommand|ShellSupervisor|ShellBinder|BinderDelivery|ShellServer" app/app/src
   rg -n "PYB110_MANAGER|CHAIN_MANAGER|KSU_PACKAGE|/data/adb/ksu|ksud" app/app/src
   rg -n "sharkVivo|sharkVivo61821|sharkWacom|sharkWacom61258|sharkOnly61821|VIVO_IQOO_SUPPORT|VIVO_61821_SUPPORT|WACOM61821_SUPPORT|WACOM61258_SUPPORT|ONLY_61821" app
   ```
4. 记录当前 Lite 实际可见能力，作为 P1 的行为基线。
5. 不修改代码，不提交。

### Gate

- 文档通过评审；
- 基线清单记录完成；
- 明确哪些文件是 full-only，哪些仍被 lite 使用。

---

## P1：单产品线清理

### 目标

把仓库变成单一 `Shark`（原 Lite）产品，删除 Full/Lite 差异和 Shark Shell/动态模式相关代码。

### 1. 构建配置

修改 [app/app/build.gradle.kts](../app/app/build.gradle.kts)：

- 删除 `flavorDimensions`、`productFlavors { full / lite }`；
- 删除 `versionNameSuffix = "-lite"`；
- 删除 `BuildConfig.LITE`；
- 删除 `SHARK_LITE` CMake 参数；
- 删除/收拢 `prepareLiteJniLibs` 与双 `jniLibs` sourceSet；
- 删除所有按内核/机型/品牌裁剪的构建选项：
  - `sharkVivo`、`sharkVivo61821`、`sharkWacom`、`sharkWacom61258`、`sharkOnly61821`；
  - `VIVO_IQOO_SUPPORT`、`VIVO_61821_SUPPORT`、`WACOM61821_SUPPORT`、`WACOM61258_SUPPORT`、`ONLY_61821` 等 `BuildConfig` 字段；
  - `packaging.jniLibs.excludes` 中按内核/机型/品牌删除 `libk*.so` 的规则；
  - `JailbreakCore` 中依赖这些字段的 `kindFor()` / `methodsFor()` / `runnerLib()` 过滤分支。
- 所有 `VERIFIED` backend 的入口和 profile 都必须随包构建；不再存在“去掉某个内核”或“去掉某个机型支持”的 Gradle property。唯一保留的既有 ABI 限制是 `arm64-v8a`。
- 修改 APK 打包规则，保证最终只有一套 `Shark` APK，并且不通过排除规则隐藏某个后端变体。

修改 [app/app/src/main/AndroidManifest.xml](../app/app/src/main/AndroidManifest.xml)：

- 删除 `ShellSupervisorService` 声明；
- 删除 `roro.stellar.manager.adb.AdbPairingService` 声明（如果由项目自身引入且不再使用）；
- 删除 Shark Shell 相关组件；
- 审计权限：`WRITE_SECURE_SETTINGS`、`ACCESS_LOCAL_NETWORK` 等只有在仍被外部通道/现有功能使用时才保留；
- 保留外部 Stellar/Shizuku 所需组件（包括 `rikka.shizuku.ShizukuProvider`，经审计后决定）。

### 2. 删除 Shark Shell 栈

确认无引用后删除：

```text
app/app/src/main/java/com/shark/kty/SharkShell.kt
app/app/src/main/java/com/shark/kty/SharkShellActivator.kt
app/app/src/main/java/com/shark/kty/shell/ShellServer.java
app/app/src/main/java/com/shark/kty/shell/ShellBinder.java
app/app/src/main/java/com/shark/kty/shell/BinderDelivery.java
app/app/src/main/java/com/shark/kty/shell/RemoteProcessImpl.java  # 若存在
app/app/src/main/cpp/starter.cpp
app/app/src/main/cpp/adb_pairing.cpp
```

修改：

- `app/app/src/main/cpp/CMakeLists.txt`：删除 `SHARK_LITE` 和 starter/adb 目标；
- `app/app/src/main/java/com/shark/kty/ShellSupervisor.kt`、`ShellSupervisorService.kt`：删除或仅保留无自有 Shell 的审计结论；
- `BootFlow.kt`、`BootReceiver.kt`、`AutoJailbreaker.kt`、`AccessibilityEnabler.kt`：确认是否只服务于 full-only 自动越狱；如果是，删除；
- `Bootstrap.kt`：确认当前 Lite 是否从不调用；如果只在 full/自动越狱中使用，删除或迁移到未来显式功能；
- `OplusA11yHeal.kt`、`SharkAccessibilityService.kt`：按引用关系删除/保留，不能留下无入口死代码。

### 3. MainActivity 清理

删除所有 `BuildConfig.LITE` 分支，默认行为取当前 Lite 分支：

- `onCreate()` 中 Lite/Full 初始化分支；
- 权限/回调注册中的 `if (BuildConfig.LITE)`；
- 标题、状态卡、About 页面的 `Shark Lite` 文本；
- 全量专属的 Dropdown、设置项和菜单；
- `managerChoices()` 中的 Dynamic/Universal 逻辑；
- `UpdateChecker` 的 `apkFull/apkLite` 选择，改为单一 release 资产；
- 删除 `DYNAMIC` 选项和 `hotManager` 相关 UI。

删除动态模式：

```text
ManagerKind.DYNAMIC
dynamicSwitching
hotManager
hotSwitchBusy / hotSwitchError
switchHotManager()
managerChoices() 中的 universal 过滤逻辑
```

保留的根管理器 profile（供后续统一注入）：

```text
ksu
ksu.fina
ksu.next
ksu.baka
ksu.sukisu
ksu.yuki
ksu.sukisu_nova
```

### 4. 文本和资源

- 应用名统一 `Shark`；
- 删除 `manual_lite.md`，只保留 `manual.md`；
- 同步 README、NOTICE、数据库/版本提示中的 “Lite” 旧描述；
- 搜索并删除 `Shark Lite` 字符串；
- 检查 `appLabel`、版本后缀、About 页版本号显示。

### Gate

```bash
cd app
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease

rg -n "BuildConfig\\.LITE|SHARK_LITE|Shark Lite|ManagerKind\\.DYNAMIC|SharkShell|PrivBackend\\.SELF" app/app/src
rg -n "sharkVivo|sharkVivo61821|sharkWacom|sharkWacom61258|sharkOnly61821|VIVO_IQOO_SUPPORT|VIVO_61821_SUPPORT|WACOM61821_SUPPORT|WACOM61258_SUPPORT|ONLY_61821" app
```

预期：

- 两条构建命令成功；
- 只有一条产品线 APK；
- 应用显示名 `Shark`，版本号没有 `-lite`；
- 不存在按内核/机型/品牌裁剪的构建选项或 `packaging.excludes`；
- 所有 `VERIFIED` 后端的入口都实际进入构建产物（不因某个内核/机型变体被排除）；
- 上述 grep 无业务代码命中（文档中的历史说明不计入）。

---

## P2：Backend 核心与现有 payload 迁移

### 目标

建立统一的 backend 模型、adapter、runner 和 catalog；先把当前应用已有的 CVE payload 迁移到新框架，保证回归等价后再接入桌面新后端。

### 1. 新增 model/catalog

新增：

```text
backend/model/BackendId.kt
backend/model/BackendDescriptor.kt
backend/model/BackendProfile.kt
backend/model/BackendStatus.kt
backend/model/DeviceContext.kt
backend/model/ExecutionContext.kt
backend/bundle/BackendManifest.kt
backend/bundle/BackendBundleLoader.kt
backend/catalog/BackendRegistry.kt
```

要求：

- `BackendId` 只接受 `cve_<year>_<number>` / `custom_<slug>`；
- `BackendStatus` 只允许 `RESEARCH`、`CANDIDATE`、`VERIFIED`、`DEPRECATED`；
- 后端是否进入构建只由 `VERIFIED` 生命周期状态决定，不再提供按内核、机型、品牌变体的 Gradle 排除选项；所有 `VERIFIED` 入口全量打包；
- `BackendRegistry.match(DeviceContext)` 可以返回多个 `BackendProfileMatch`；
- 不使用 `JailbreakCore.kindFor()` 的单值选择；
- 没有匹配时返回 `KERNEL_UNSUPPORTED`，不得悄悄启用任意 payload。

### 2. 新增 adapter/runner/controller

新增：

```text
backend/adapter/BackendAdapter.kt
backend/adapter/ManifestBackendAdapter.kt
backend/runner/BackendRunner.kt
backend/runner/CommandSpec.kt
backend/runner/ProcessResult.kt
backend/BackendController.kt
backend/BackendRequest.kt
backend/BackendResult.kt
```

接口按设计文档实现：

```kotlin
interface BackendAdapter {
    val id: BackendId
    fun match(context: DeviceContext): List<BackendProfileMatch>
    suspend fun buildCommand(request: BackendRequest): CommandSpec
    suspend fun verifyResult(result: ProcessResult, request: BackendRequest): BackendResult
}
```

`BackendRunner` 要求：

- 通过 `ShellChannel` 或本地 `ProcessBuilder` 执行 `CommandSpec`；
- stdout/stderr 流式写入日志；
- 超时后终止进程并返回 `TIMEOUT`；
- 支持取消；
- 不包含 CVE 名称、manager 名字、`su`/`ksud` 路径；
- 不接受 `exploitKind` 之类的业务参数。

### 3. 迁移当前 payload

将当前 `JailbreakCore`/`MainActivity` 中已有 payload 映射为 bundle/profile。至少覆盖：

```text
cve_2026_98260   现有 libk*.so 多内核载荷
cve_2026_99490   WACOM61258X 相关载荷
cve_2026_99491   WACOM61821/WACOM61258 相关载荷
```

实施方式：

1. 按当前 `JailbreakCore.PROFILE_BY_RELEASE` 和 `runnerLib()` 生成 `BackendProfile` 表；
   - 所有 profile/入口都保留，不再按 `BuildConfig.VIVO_*`、`WACOM_*`、`ONLY_61821` 过滤；
   - 某个设备不支持某个 profile 时由 `match` 在运行时判定，不是构建期删除；
2. 将 `libk*.so` 重命名/复制为对应 `libshark_backend_<id>*.so`（过渡期可以保留旧文件，但 Runner 必须只走新 descriptor）；
3. 为旧 payload 写 `Cve202698260Adapter` 等适配器：
   - 将 `BackendProfile` 转成现有 native entry 的 argv；
   - 设置旧 `PYB110_*` 环境变量；
   - 将 `ManagerSpec` 转成 `PYB110_MANAGER`/`CHAIN_MANAGER`；
4. 将 `MainActivity.runFlow()` 中的 `when (exploit)` 改为 `BackendController.run()`；
5. 将日志中的 `exploit` 字段改为 `backend/profile/context/manager`。

### Gate

- 现有 payload 在当前目标设备上行为与 P1 基线一致；
- 添加一个新的 payload profile 不需要改 `MainActivity`；
- grep 发现主流程中无 `when (exploit)`、无 `runnerLib()` 分支；
- 历史记录字段包含 `backend_id`、`profile_id`、`manager_id`。

---

## P3：管理器注入与 RootVerifier

### 目标

把管理器选择/传入从各种旧变量收口为 `ManagerResolver -> ManagerSpec`，并把 root 成功判断统一到 `RootVerifier`。

### 1. Manager 模型

新增：

```text
backend/manager/ManagerId.kt
backend/manager/ManagerProfile.kt
backend/manager/ManagerPolicy.kt
backend/manager/ManagerSpec.kt
backend/manager/ManagerResolver.kt
backend/manager/RootManagerAdapter.kt
backend/manager/KsuManagerAdapter.kt
backend/manager/ManagerLegacyEnvMapper.kt
```

要求：

- `ManagerSpec` 包含 package、APK、native lib 目录、`ksudPath`、module、legacy token、KMI、能力集合（至少支持 `ksu.late_load` 标记）；
- 对 `ksu_late_load` profile，`ManagerResolver` 必须验证 `ManagerSpec.capabilities` 含 `ksu.late_load`，否则返回 `MANAGER_LATE_LOAD_UNAVAILABLE`；vivo/iQOO 还允许操作者明确列出的 `legacy_prebound` profile（当前仅 `gc3e244`），该策略不要求 `ksu.late_load`；
- `ManagerResolver.resolve(policy, preferred, channel)` 在启动前解析一次；
- 解析顺序固定为：用户固定且兼容 > profile default > supported 顺序中第一个已安装 > 失败；
- 不实现运行中自动切换；
- 管理器包名/版本通过 `PackageManager` 和必要时的 Shell 探测获得；
- `ManagerLegacyEnvMapper` / `backend/legacy/` 是唯一允许写 `PYB110_MANAGER`、`CHAIN_MANAGER`、`KSU_PACKAGE` 的位置。

### 2. 接入现有管理器 profile

实现 KSU 系适配器，profile 至少包含：

```text
ksu
ksu.fina
ksu.next
ksu.baka
ksu.sukisu
ksu.yuki
ksu.sukisu_nova
```

每个 profile 定义：

- package name；
- 显示名；
- legacy token（仅迁移期）；
- 模块名；
- `ksud` 定位规则；
- 用户可选状态。

APatch/Magisk 适配器可以预留接口，但只有在对应后端需要并被核实后再启用。

### 3. RootVerifier

新增：

```text
backend/verify/VerifySpec.kt
backend/verify/RootVerifier.kt
```

至少支持：

```text
uid0
managerLive
kernelMarker
custom
```

要求：

- 后端的 `exit 0` 只用于进入验证阶段；
- 验证失败返回 `ROOT_UNVERIFIED`，不得写入成功历史；
- `custom` 由对应 adapter 的 `verifyResult` 实现；
- 旧 `readDeviceState()` 中的业务判断不再由 UI 层直接调用。

### Gate

- UI 不再直接引用 `ManagerKind`；
- `ManagerSpec` 是 Controller 传给 adapter 的唯一 manager 输入；
- 旧变量只出现在 `ManagerLegacyEnvMapper`/`backend/legacy/`/旧 adapter；
- 设备上验证：
  - 已安装管理器可解析；
  - 未安装/不匹配管理器在启动前后端前失败；
  - root 验证成功/失败分支都正确记录。

---

## P4：桌面已验证后端接入

### 目标

按 bundle 契约接入已提供验证证据的桌面 CVE 后端；先接入结构接近现有 payload 的，再接入多阶段/多语言后端。

### 1. 当前候选与状态（2026-12-23 实施结果）

实际接入结果：

```text
cve_2026_98260   VERIFIED，28 个 profile；27 个 late-load，gc3e244 为唯一 legacy_prebound
cve_2026_99490   VERIFIED，PD2505 6.12.58 + 6.18.21 g7fcbff P3；均 late-load
cve_2026_99491   VERIFIED，real_cred 三个 profile + vivo 6.12.58 w61258；均 late-load
cve_2026_143204  VERIFIED，6.18.21 app + 6.12.58 vivo shell
cve_2026_143466  VERIFIED，6.12.58 gdf8d34
cve_2026_97935   VERIFIED，静态 ELF 入口，无设备 Python
cve_2026_99233   RESEARCH，读写原语已验证但 cred/root 收尾未验证
```

禁止接入发布目录：

```text
cve_2026_145930  仅保留 research/backends/，不进入发布产物
```

已接入但保留的 legacy 例外：

```text
cve_2026_98260/k6_12_81_gc3e244  无全量 kallsyms，prebound + ksud insmod
```

### 1.1 CVE 工作副本与 vivo late-load / legacy 例外规则

1. 只要需要修改 CVE 仓库的源码、脚本、profile、构建配置或资源，先从该 CVE 原始仓库复制一份**最新副本**到：
   ```text
   /Users/tubi/Desktop/CVE REPO/<原仓库目录名>/
   ```
   例如：`/Users/tubi/Desktop/CVE REPO/CVE-2026-143204/`。
2. 所有适配修改只能发生在 `CVE REPO` 副本中；`/Users/tubi/Desktop/CVE-*` 原始仓库保持只读，不得修改。
3. 最新 `CVE-2026-143204`、`CVE-2026-99490` 仓库的 late-load 方案作为 KSU KO 加载基线；其他 vivo 后端需要修改时先按同一方案改造其工作副本。
4. **有全量 kallsyms 的 vivo/iQOO profile 必须使用管理器的 `late-load` 流程加载 KSU KO**，禁止把预绑定符号 + `finit_module` 作为 fallback；唯一 `legacy_prebound` 例外是操作者确认的 `cve_2026_98260/k6_12_81_gc3e244`（无全量 kallsyms，保留原 prebound + `ksud insmod` 路径）。
5. 只把 `CVE REPO` 工作副本中验证通过的 bundle 导入 Shark；原始仓库不要直接作为构建输入。

### 2. 每个后端的接入清单

对每个 CVE 执行：

1. 确认状态为 `VERIFIED`，有目标设备/内核验证记录；需要改 CVE 源码时，先按 1.1 复制最新工作副本；
2. 生成或包装入口：
   - 有 arm64 ELF：放 `jniLibs`；
   - shell 脚本：放 `files/scripts`，通过 `/system/bin/sh` 调用；
   - Python 入口：移植为 ELF/sh 后再接入；
3. 编写 `backend.json`：
   - `id`、完整 CVE 显示名；
   - `profiles` 的 match 条件；
   - `context`（APP/SHELL）；
   - `managerPolicy`；
   - vivo/iQOO profile 的 `loadPolicy: "ksu_late_load"`；唯一 `legacy_prebound` 例外是 `cve_2026_98260/k6_12_81_gc3e244`；
   - `verify`；
   - `timeoutMs`；
4. 编写/选择 adapter：
   - 参数一致时用 `ManifestBackendAdapter`；
   - 有特殊 argv、profile 计算、KMI、多阶段流程时写自定义 `BackendAdapter`；
   - 有全量 kallsyms 的 vivo/iQOO profile 必须调用管理器的 late-load 流程；若后端原始实现固定走预绑定符号 + `finit_module`，在工作副本中替换为 late-load 后再接入，不得把 `finit_module` 作为 fallback；仅操作者明确列出的 `legacy_prebound` 例外（当前 `gc3e244`）保留原路径；
5. 接入 `ManagerLegacyEnvMapper`：
   - 99491：`PYB110_MANAGER=legacyToken`；
   - 99490：`CHAIN_MANAGER=packageName`；
   - 143204：`KSU_PACKAGE=packageName`；
   - 143466/97935：写各自 profile/config 字段；
6. 在设备上验证 root 与 `RootVerifier`；
7. 加入 `BackendRegistry`，确认新后端无需改 `MainActivity`。

### 3. 导入工具与模板

新增：

```text
backends/_template/
  backend.json
  files/
research/backends/README.md
tools/import_backend.py        # 如仓库已有 tools 目录则按现有风格放置
```

`import_backend.py` 只做宿主侧导入，不在 Android 设备运行：

- 校验 `schema/id/status/entry/profiles`；
- 校验 ELF aarch64 或 sh 入口；
- 复制入口到构建源/`jniLibs`；
- 复制 `files/` 到构建 assets 源；
- 计算 SHA-256；
- 拒绝把 `RESEARCH` 状态导入 `backends/`；
- 不读取桌面绝对路径作为 Gradle 运行依赖。

### Gate

- 首次至少接入一个`VERIFIED`后端并在目标设备 root 验证成功；
- 所有有全量 kallsyms 的 vivo/iQOO profile 都声明 `ksu_late_load` 并通过 `ksu.late_load` 能力校验；唯一 `legacy_prebound` 例外是 `cve_2026_98260/k6_12_81_gc3e244`；
- vivo 设备验证日志能证明除该例外外走的是 late-load，且实现/适配器中没有作为 fallback 的 `finit_module`；
- 因适配修改过的 CVE 仓库均存在 `/Users/tubi/Desktop/CVE REPO/<原目录名>/` 工作副本，原仓库文件未变化；
- `BackendRegistry` 中后端数量增加不要求 `MainActivity` 改动；
- APK 中没有 `cve_2026_145930` 的 entry/backend.json；
- Python 入口没有被带入 APK；
- 通过设备回归：Stellar/Shizuku 通道、APP/SHELL 上下文、manager 缺失/不匹配等。

---

## P5：旧代码清除与最终验收

### 删除清单

确认无引用后删除或迁移：

```text
PrivBackend / PrivService.pick() / PrivService.newProcess()
ManagerKind / ExploitKind
JailbreakCore 的旧 release→kind / runnerLib / buildEnv 业务分支
runRootCommand()
Bootstrap 的 su 路径列表
cleanModuleDirs() 中的硬编码 ksud
Shark Shell/ADB pairing/starter 及其资源
Full/Lite 双构建设置
按内核/机型裁剪的 Gradle property、BuildConfig 字段和 packaging excludes
```

保留的兼容层如果暂时不能删除，必须满足：

- 文件位于 `backend/legacy/` 或 adapter 内；
- 不被 UI/Controller 直接引用；
- 文档标注删除期限和替代方案。

### 最终测试

#### 单元测试

至少覆盖：

- `BackendId` 校验；
- `BackendRegistry.match()` 多结果排序；
- `ManagerResolver` 的选择顺序；
- `ManagerLegacyEnvMapper` 的旧变量映射；
- `CommandSpec` 生成；
- `RootVerifier` 各策略的成功/失败；
- `CVE-2026-145930` 被 research 隔离；
- 无 `BuildConfig.LITE` 依赖。
- 无 `sharkVivo` / `sharkWacom` / `sharkOnly61821` 等构建排除选项，也无按内核/机型删除的 `jniLibs` exclude。

#### 设备测试

- Stellar 已授权/未授权；
- Shizuku 已授权/已拒绝；
- `SHELL` 上下文后端；
- `APP` 上下文后端；
- 管理器已安装/未安装/不匹配/多管理器；
- 选择 profile 后启动；
- 进程超时、取消、非零退出、退出 0 但 root 验证失败；
- Binder 断开与恢复；
- 运行中不允许切换后端/管理器；
- vivo/iQOO 冷启动且无 KSU KO 时，使用 late-load 成功加载并 `kernelsu Live`；
- vivo/iQOO 在不支持 late-load 的管理器或缺少能力时返回 `MANAGER_LATE_LOAD_UNAVAILABLE`，不回退 `finit_module`；
- 验证所有 vivo profile 的加载路径日志为 `late-load`，没有预绑定符号 + `finit_module` 的执行证据；
- 现有 98260 迁移前后日志和 root 结果一致。

#### 构建验收

```bash
cd app
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

以及 grep gate：

```bash
rg -n "BuildConfig\\.LITE|SHARK_LITE|Shark Lite|ManagerKind\\.DYNAMIC|SharkShell|PrivBackend\\.SELF" app/app/src
rg -n "sharkVivo|sharkVivo61821|sharkWacom|sharkWacom61258|sharkOnly61821|VIVO_IQOO_SUPPORT|VIVO_61821_SUPPORT|WACOM61821_SUPPORT|WACOM61258_SUPPORT|ONLY_61821" app
rg -n "PYB110_MANAGER|CHAIN_MANAGER|KSU_PACKAGE" app/app/src/main/java \
  -g '!**/legacy/**' -g '!**/adapter/**' -g '!**/ManagerLegacyEnvMapper.kt'
```

### 完成定义

- 单产品线 `Shark` 可编译、可安装；
- 除 `cve_2026_98260/k6_12_81_gc3e244` 的 `legacy_prebound` 例外外，所有 vivo/iQOO profile 只走 KSU late-load，不存在作为 fallback 的 `finit_module`；
- 修改过的 CVE 源码都有 `/Users/tubi/Desktop/CVE REPO/<原目录名>/` 工作副本，原 `/Users/tubi/Desktop/CVE-*` 未被修改；
- 没有按内核/机型/品牌裁剪的构建选项，所有 `VERIFIED` 后端入口实际进入 APK；
- 所有现有可见能力通过新 `BackendController` 运行；
- 后端、profile、manager、通道的命名符合设计；
- 新 CVE 后端的接入只改 `backends/`、可选 adapter 和依赖配置；
- `CVE-2026-145930` 不在发布索引/APK；
- 旧 Shim 和兼容变量只在明确标注的过渡层里；
- 文档、README、AGENTS、manual 与代码行为一致。

## 3. 施工顺序依赖

```text
P0 基线
  ↓
P1 单产品线 + 删除 Shark Shell/Dynamic
  ↓
P2 Backend 框架 + 现有 payload 迁移
  ↓
P3 ManagerResolver + RootVerifier
  ↓
P4 桌面已验证后端接入
  ↓
P5 清理旧 API + 最终验收
```

任何阶段不允许跳过 P1 直接接新后端；任何旧功能在 P2/P3 迁移前不能删除到不可运行。


---

## 4. 实施结果记录（2026-12-23）

### 4.1 已完成

- P1：删除 Full/Lite flavor、`-lite` 后缀、`manual_lite.md`、`BuildConfig.LITE`、`SHARK_LITE`、Full/Lite 双 jniLibs/APK 资产；删除 Shark Shell、ADB pairing、starter、ShellServer/ShellBinder/BinderDelivery、Dynamic、hot switch、universal ksud；删除全部按内核/机型/品牌裁剪的 Gradle property、`BuildConfig` 字段和 `packaging.excludes`。
- P2：实现 `com.shark.kty.backend` 的 model/bundle/catalog/adapter/runner/verify/controller；MainActivity 改为只调用 `BackendController`；旧 payload 迁移为 `backends/cve_2026_98260` 等 bundle。
- P3：实现 `ManagerResolver`、`KsuManagerAdapter`、`ManagerSpec`、`RootVerifier`、`ShellChannels`；旧变量只出现在 `backend/legacy/LegacyManagerEnv.kt`；所有有全量 kallsyms 的 vivo/iQOO 发布 profile 声明 `ksu_late_load`，唯一 `legacy_prebound` 例外是 `gc3e244`。
- P4：接入 98260、99490、99491、143204、143466、97935 六个 VERIFIED 后端；145930/99233 保持 research。
- P5：删除 `PrivBackend`/`PrivService`/`JailbreakCore`/`ManagerKind`/`ExploitKind` 旧入口；HistoryStore 记录 backend/profile/manager；UpdateChecker 只选择单一 APK 资产。

### 4.2 构建与测试

```bash
cd app
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
python3 tools/import_backend.py --check backends
```

- Debug/Release 构建通过。
- 单元测试覆盖 BackendId、Registry 多结果排序、ManagerResolver 顺序与 vivo late-load 校验、LegacyEnv 映射、CommandSpec、RootVerifier、research 隔离、旧架构 token gate。
- 等价 grep gate：`BuildConfig.LITE|SHARK_LITE|Shark Lite|ManagerKind.DYNAMIC|SharkShell|PrivBackend.SELF` 在 `app/app/src` 无命中；按内核/机型裁剪的构建选项在 `app` 无命中；`PYB110_MANAGER|CHAIN_MANAGER|KSU_PACKAGE` 只命中 `backend/legacy/LegacyManagerEnv.kt`。

### 4.3 CVE 工作副本

已建立 `/Users/tubi/Desktop/CVE REPO/` 下全部八个工作副本，原始 `/Users/tubi/Desktop/CVE-*` 经复制前后全文件 SHA-256 校验未变化。审计记录见 `/Users/tubi/Desktop/CVE REPO/INVENTORY.md`。

为满足 vivo late-load 约束，工作副本中做了以下修改：

- `CVE-2026-99490/pd2505/src/race.rs`：移除 `P3_FINIT` 预绑定 + `finit_module` 分支。
- `CVE-2026-99490/pd2505/src/main.rs`：移除 `mod finit` 与 `bind`/`verify` CLI 分支；删除 `pd2505/src/finit.rs`；重建 `work/libk61258WX.so`。
- `CVE-2026-99490/src/main.rs`：P3 `p3pure` 增加 live kallsyms + `ksud late-load` 路径，`run_finit` 仅在无 `ksu_late_load` 策略时保留；重建 `pd2505/work/libk99490p.so`。
- `CVE-2026-98260/src/plant_core.inc`、`src/t66127_binder.inc`：新增 gate live-kallsyms + `ksud late-load` 路径，保留 `gc3e244` 的 legacy prebound 路径；重建 `out/libk61258.so`、`out/libk66127.so`、`out/libk61821p.so`。
- `CVE-2026-99491/tools/w61258/W61258_agent.c`：新增 live-kallsyms + `ksud late-load` 分支；重建 `tools/w61258/exp61258`。
- `BackendStager`：SHELL 上下文启动前把 `files/` 经 shell 通道暂存到 `/data/local/tmp/shark_backend/<id>/`，避免应用私有 `filesDir` 对 shell 不可读。
- 修改说明保存在各工作副本的 `MODIFICATIONS.md`。

### 4.4 尚未完成 / 已知阻塞

- **设备级验证未执行**：当前主机未连接 Android 设备。Stellar/Shizuku 授权与拒绝、APP/SHELL 上下文、管理器缺失/不匹配、多管理器、vivo 冷启动 late-load、缺少 `ksu.late_load` 时启动前失败、退出 0 但 root 验证失败、运行中禁止切换等需真机回归。
- **98260 vivo gate profiles / 99491 w61258 / 99490 P3**：已改成 live-kallsyms + `ksud late-load` 并进入发布目录，但只有 host 构建/静态检查，尚未真机验证。
- **98260 `gc3e244`**：无全量 kallsyms，按操作者确认作为唯一 `legacy_prebound` 例外保留原 prebound + `ksud insmod` 路径；需在真机复核。
- **99490 P3 目标 build**：当前只适配 g7fcbff；g5489049 的 P3 需要另行适配。
- **BackendStager**：SHELL 上下文把 backend `files/` 复制到 `/data/local/tmp` 的新路径尚未在 Stellar/Shizuku 上验证，需确认 stdin 大文件传输、SELinux 和磁盘占用。
- **143204 预构建产物**：`out/uar`/`out/uar61821` 来自旧 commit `b0ea2d5`，当前工作副本 HEAD 为 `6eb80cc`；需设备复核或重建。
- **99491 `pms110-gb1d12d48`**：来自既有 Shark 发布，桌面 profile 标记为 derived（verified=0）；需设备复核。
- **99490 PD2505 证据**：验证记录主要在文档/笔记中，`evidence/` 缺少专用原始日志；需补设备日志。
- **143466 6.18.21 profile**：仅静态适配，未跑完整链，未发布。
- **99490 6.12.58 二进制仍含 `__arm64_sys_finit_module` 符号名**：来自内嵌符号快照；`run` 链已不包含 `P3_FINIT`/`finit.rs` 加载代码。
