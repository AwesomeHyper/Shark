# Shark 提权后端接入指南（详细版）

> 文档版本：2026-12-23
>
> 适用仓库：`com.shark.kty`（Shark 单产品线）
>
> 架构基线：[PRIVILEGE_BACKEND_DESIGN.md](PRIVILEGE_BACKEND_DESIGN.md)
>
> 施工顺序：[PRIVILEGE_BACKEND_IMPLEMENTATION.md](PRIVILEGE_BACKEND_IMPLEMENTATION.md)

本文面向需要把一个新的 CVE 提权链、一个内核变体或一个旧 payload 接入 Shark 的开发者。内容覆盖从 CVE 工作副本、设备端入口、late-load 改造、`backend.json`、adapter、manager 映射、Gradle 打包、测试到真机验收的完整流程。

---

## 0. 快速结论

新增一个提权后端，按以下顺序执行：

1. 从原始 CVE 仓库复制最新副本到 `/Users/tubi/Desktop/CVE REPO/<仓库名>/`，只修改副本。
2. 在工作副本中构建 arm64 ELF 或 `/system/bin/sh` 脚本入口；设备端不使用 Python。
3. 如果涉及 KSU KO 加载，优先按管理器 `ksud late-load` 设计；有全量 kallsyms 的 vivo/iQOO profile 必须走 live-kallsyms + late-load。
4. 在 `backends/<backend_id>/` 准备 `backend.json`、`files/`、`LICENSE`、`NOTICE`。
5. 简单参数用 `ManifestBackendAdapter`；需要旧环境变量或额外参数时继承 `LegacyBackendAdapter`。
6. 在 `tools/build_backends.py` 增加 `build_<id>()`，或在隔离目录生成 bundle 后用 `tools/import_backend.py --source` 导入。
7. 运行：
   ```bash
   python3 tools/build_backends.py --cve-repo "/Users/tubi/Desktop/CVE REPO"
   python3 tools/import_backend.py --check backends
   ```
8. 补充 `BackendCoreTest` 的设备匹配、profile 数量、入口和 ksyms 资产测试。
9. 运行：
   ```bash
   cd app
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ./gradlew :app:assembleRelease
   ```
10. 在目标真机上验证 `kernelsu ... Live`、uid 0、SELinux 状态和日志，再标记为 `VERIFIED`。

贯穿全程的四个硬约束：

- `backends/` 只放 `VERIFIED` 后端。
- 修改 CVE 代码只改 `CVE REPO` 工作副本，原始 `/Users/tubi/Desktop/CVE-*` 保持只读。
- 退出码 0 不代表成功，最终由应用侧 `RootVerifier` 独立验证。
- 管理器在任务开始前只解析一次；运行中不切换管理器。

---

## 1. 架构与数据流

### 1.1 运行时链路

```text
DeviceContext
  └─ BackendRegistry.match(device)
       └─ List<BackendProfileMatch>（按 score、backend id、profile id 排序）
            └─ BackendController.run(...)
                 ├─ 校验 VERIFIED、并发锁、SHELL 通道授权
                 ├─ ManagerResolver.resolve(...)
                 │    └─ ManagerSpec（package、ksud、KMI、capabilities）
                 ├─ BackendBundleLoader.extract(backend_id)
                 ├─ BackendStager.stage(...)            # 仅 SHELL 上下文
                 ├─ BackendAdapter.buildCommand(request)
                 │    └─ CommandSpec（argv、env、cwd、timeout、expectedExitCodes）
                 ├─ BackendRunner.run(...)
                 └─ RootVerifier.verify(profile.verify, request)
                      └─ managerLive / uid0 / kernelMarker / custom
```

### 1.2 构建链路

```text
/Users/tubi/Desktop/CVE REPO/<repo>/        # CVE 工作副本：payload、profile、ksyms
        │
        ▼
Shark 仓库/
  tools/build_backends.py                   # 读取 CVE 工作副本，生成 bundle
       └─ backends/<backend_id>/
            ├─ backend.json
            ├─ LICENSE / NOTICE
            └─ files/
                 ├─ native/       # arm64 ELF，进入 jniLibs
                 ├─ profiles/     # 设备/符号/链参数
                 ├─ scripts/      # /system/bin/sh 入口
                 └─ ksyms/        # 可选的完整 kallsyms 数据
  Gradle prepareSharkBackends
       ├─ assets/backends/<id>/backend.json + files/（不含 files/native）
       ├─ jniLibs/arm64-v8a/libshark_backend_*.so
       └─ assets/backends/backend_index.json
```

### 1.3 关键代码位置

| 位置 | 作用 |
| --- | --- |
| `app/app/src/main/java/com/shark/kty/backend/model/` | BackendId、BackendProfile、DeviceContext、ExecutionContext |
| `.../backend/bundle/BackendManifest.kt` | 解析 `backend.json`，校验字段 |
| `.../backend/bundle/BackendBundleLoader.kt` | 读取 assets 中的 VERIFIED bundle，并解压到应用私有目录 |
| `.../backend/catalog/BackendRegistry.kt` | 按设备匹配 profile，过滤 VERIFIED |
| `.../backend/catalog/BackendCatalog.kt` | 创建 registry、加载 adapter、创建 ManagerResolver |
| `.../backend/BackendController.kt` | 完整运行编排、错误处理、结果记录 |
| `.../backend/adapter/BackendAdapter.kt` | adapter 接口 |
| `.../backend/adapter/ManifestBackendAdapter.kt` | 无特殊环境变量时的通用 adapter |
| `.../backend/adapter/LegacyBackendAdapter.kt` | 旧 PYB110 变量、legacy manager 映射 |
| `.../backend/manager/ManagerResolver.kt` | 固定顺序解析管理器，校验 late-load 能力 |
| `.../backend/manager/KsuManagerAdapter.kt` | 解析管理器包、APK、native lib、ksud、KMI、capabilities |
| `.../backend/manager/ManagerLegacyEnvMapper.kt` | 管理器旧变量映射入口 |
| `.../backend/legacy/LegacyManagerEnv.kt` | 旧变量字面量唯一集中处 |
| `.../backend/channel/BackendStager.kt` | SHELL 上下文把 bundle 数据复制到 shell 可读目录 |
| `.../backend/runner/BackendRunner.kt` | 启动进程、日志、超时、取消 |
| `.../backend/verify/RootVerifier.kt` | 独立 root/manager 验证 |
| `.../backend/model/BackendProfile.kt` | `label` 与首页短标签 `displayLabel` |
| `tools/build_backends.py` | 从 CVE 工作副本生成 bundle |
| `tools/import_backend.py` | 导入/校验 VERIFIED bundle |

---

## 2. 不可违反的约束

### 2.1 后端状态

- 允许状态：`RESEARCH`、`CANDIDATE`、`VERIFIED`、`DEPRECATED`。
- 只有 `VERIFIED` 可以进入 `backends/`、构建索引和 APK。
- `prepareSharkBackends` 发现 `backends/` 中存在非 `VERIFIED` 后端会直接让构建失败。
- 研究态后端放在 `research/backends/`，不参与 Gradle 构建。
- 当前 `.gitignore` 默认忽略 `research/`；需要版本化研究目录时单独调整流程。

### 2.2 CVE 工作副本

修改 CVE 源码、脚本、profile、构建配置或资源时：

1. 先把最新原始仓库复制到：
   ```text
   /Users/tubi/Desktop/CVE REPO/<原仓库目录名>/
   ```
2. 所有修改只在该副本进行。
3. 原始 `/Users/tubi/Desktop/CVE-*` 保持只读。
4. Shark 只从 `CVE REPO` 工作副本生成 bundle。

### 2.3 设备端入口

- 入口必须是 arm64 ELF（放入 `files/native/`，最终进入 `nativeLibraryDir`）或 `/system/bin/sh` 脚本（放入 `files/`，最终进入 assets）。
- 设备端不假设存在 Python；Python 入口先移植为 ELF 或 shell。
- ELF 只从 `nativeLibraryDir` 执行；不要从可写 `filesDir` 或 `/sdcard` 直接执行。
- 脚本使用 `/system/bin/sh`，不要依赖 bash 专有语法。
- 入口 ELF 文件名必须匹配：
  ```text
  ^libshark_backend_[a-z0-9_]+\.so$
  ```
- 不作为 profile 入口、但必须随包的辅助 ELF 写入 `nativeFiles`。

### 2.4 执行契约

- 所有后端都经过 `BackendAdapter -> CommandSpec -> BackendRunner`。
- 不在 `MainActivity` 或 UI 层增加 CVE 分支、`su`、`ksud`、`sh -c` 或直接进程调用。
- `BackendRunner` 不感知 CVE、manager 或 shell 实现。
- 各后端差异封装在 adapter、`backend.json` 和 payload 中。
- 退出码 0 只表示流程结束；必须由 `RootVerifier` 检查 manager live / uid 0。
- `RootVerifier` 失败返回 `ROOT_UNVERIFIED`，不会写入成功历史。

### 2.5 管理器

- 应用只产生 `ManagerSpec`；新 payload 优先读取 `SHARK_MANAGER_*` 环境变量。
- `PYB110_MANAGER`、`CHAIN_MANAGER`、`KSU_PACKAGE` 等旧变量只允许出现在：
  - `backend/legacy/LegacyManagerEnv.kt`；
  - 明确标注的 adapter/legacy 层。
- `ManagerResolver` 在任务开始前解析一次，顺序固定：
  1. 用户固定且兼容；
  2. profile default；
  3. supported 顺序第一个已安装；
  4. 失败（`MANAGER_MISSING` / `MANAGER_MISMATCH`）。
- 不实现运行中自动切换、Dynamic 模式或 hot manager switch。
- `KsuManagerAdapter` 负责解析 package、APK、native lib、ksud、module、legacy token、KMI 和 capabilities；payload 不要各自重复一套包管理器路径猜测。

### 2.6 加载策略

- 有全量 kallsyms 的 vivo/iQOO profile 必须使用管理器 `ksud late-load`；推荐使用 143204/99490 的 live-kallsyms 模式。
- 不得把“预绑定符号 + `finit_module`/`ksud insmod`”作为 late-load 的 fallback。
- 没有全量 kallsyms 且操作者明确允许的 profile 可以声明 `loadPolicy: "legacy_prebound"`，保留原路径。
- 当前唯一允许的 `legacy_prebound` profile 是：
  ```text
  cve_2026_98260/k6_12_81_gc3e244
  ```
- `tools/import_backend.py` 和 `BackendController` 都对该例外做了精确限制；新增例外必须先得到操作者确认并同步更新文档。
- `ksu_late_load` profile 必须解析出 `ManagerCapability.KSU_LATE_LOAD`，否则启动前返回 `MANAGER_LATE_LOAD_UNAVAILABLE`。

### 2.7 单产品线

- 不引入 Full/Lite flavor、`-lite` 文案、`BuildConfig.LITE`、Shark Shell、ADB pairing、starter、Dynamic Switching、universal ksud。
- 不通过 Gradle property、sourceSet 或 `packaging.excludes` 裁剪某个内核、机型或后端 profile。
- 所有 `VERIFIED` 后端及其 profile 入口都进入构建产物，设备匹配由运行时 `BackendProfile.match` 决定。

---

## 3. Bundle 规范

### 3.1 目录布局

```text
backends/<backend_id>/
├─ backend.json
├─ LICENSE
├─ NOTICE
├─ THIRD-PARTY-NOTICES.md      # 可选
└─ files/
   ├─ native/
   │  ├─ libshark_backend_<backend_id>.so
   │  └─ libshark_backend_<backend_id>_helper.so
   ├─ profiles/
   │  └─ <device-or-kernel>.json
   ├─ scripts/
   │  └─ run.sh
   ├─ ksyms/
   │  └─ <build>.txt
   └─ ksyms_raw.txt
```

说明：

- `files/native/` 下的 ELF 在 Gradle 打包时被复制到 `jniLibs/arm64-v8a/`，不会出现在 assets 的 `files/native/`。
- `files/` 下除 `native/` 外的数据会进入 assets；SHELL 上下文运行前由 `BackendStager` 复制到 `/data/local/tmp/shark_backend/<backend_id>/`。
- `LICENSE`、`NOTICE` 会随 bundle 保留。
- `backend_id` 必须与目录名一致。

### 3.2 `backend.json` 顶层字段

| 字段 | 必填 | 说明 |
| --- | ---: | --- |
| `schema` | 是 | 当前固定为 `1` |
| `id` | 是 | `cve_<年份>_<编号>` 或 `custom_<slug>` |
| `displayName` | 是 | 展示名，推荐 `CVE-2026-<编号>` |
| `status` | 是 | `VERIFIED` 才能放入 `backends/` |
| `entry` | 是 | 默认入口；ELF 文件名或相对 `files/` 的脚本路径 |
| `adapter` | 否 | 完整 Kotlin 类名；省略时使用 `ManifestBackendAdapter` |
| `nativeFiles` | 否 | 不作为入口、但必须随包的辅助 ELF 文件名列表 |
| `profiles` | 是 | 至少一个 profile |
| `license` | 否 | 例如 `GPL-2.0-only`、`MPL-2.0` |
| `source` | 否 | 来源仓库和工作副本 commit |
| `notes` | 否 | 发布说明 |

`id` 规则：

```text
cve_<4位年份>_<数字>
custom_<小写字母/数字/下划线>
```

`entry` 规则：

- ELF：`libshark_backend_<backend_id>.so`，文件必须存在且为 aarch64 ELF。
- 脚本：以 `.sh` 结尾，文件位于 `files/<entry>`，例如 `scripts/run.sh`。
- profile 可以覆盖 backend 的 `entry`；profile 的 entry 也遵循同样规则。

### 3.3 Profile 字段

| 字段 | 必填 | 说明 |
| --- | ---: | --- |
| `id` | 是 | `[a-z0-9_]+`；建议 `k6_<major>_<minor>_<buildtag>[_suffix]` |
| `context` | 是 | `app` 或 `shell` |
| `match` | 是 | 设备匹配条件，非空 |
| `args` | 否 | 传给入口的 argv 片段，支持 `${...}` 展开 |
| `env` | 否 | 额外环境变量，支持 `${...}` 展开 |
| `managerPolicy` | 是（运行时） | 管理器依赖；解析器在缺失时返回 `MANAGER_MISSING` / `MANAGER_LATE_LOAD_UNAVAILABLE` |
| `loadPolicy` | 建议必填 | `ksu_late_load` 或 `legacy_prebound`；vivo/iQOO 与 late-load 必须声明 |
| `verify` | 是 | root/manager 验证配置 |
| `timeoutMs` | 否 | 默认 `180000`，必须大于 0 |
| `entry` | 否 | 覆盖 backend 默认入口 |
| `notes` | 否 | profile 说明 |
| `capabilities` | 否 | 预留能力标签，当前不参与管理器能力判定 |

建议的 profile ID 形式：

```text
k6_18_21_g3977f
k6_12_58_gdf8d34
k6_12_58_gdf8d34_w61258
k6_18_21_g7fcbff_p3
k6_18_21_g7fcbff_real_cred
k6_6_127
```

首页短标签由 `BackendProfileMatch.displayLabel` 生成：

- 去掉 `displayName` 的 `CVE-` 前缀；
- 取 profile ID 的第一个构建 tag；
- 如果第二个后缀是纯数字（用于区分同名 build），保留它；
- 其余链后缀（`_p3`、`_w61258`、`_real_cred`）只保留在日志完整标签 `label` 中。

示例：

```text
CVE-2026-98260 / k6_18_21_g3977f
  -> 首页显示：2026-98260 · g3977f
  -> 日志 label：CVE-2026-98260 · k6_18_21_g3977f

CVE-2026-99491 / k6_12_58_gdf8d34_w61258
  -> 首页显示：2026-99491 · gdf8d34
  -> 日志 label：CVE-2026-99491 · k6_12_58_gdf8d34_w61258
```

### 3.4 `match` 字段

支持字段：

```text
kernelRelease
kernelSeries
arch
sdk
manufacturer
brand
model
fingerprint
```

值形式：

```json
"kernelRelease": "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k"
```

```json
"manufacturer": ["vivo", "iqoo"]
```

```json
"kernelSeries": "regex:^6\\.12\\."
```

```json
"kernelRelease": {"exact": ["...", "..."]}
```

匹配评分（用于多后端排序）：

- `kernelRelease` 精确匹配：300；正则：150；
- `kernelSeries` 精确匹配：100；正则：80；
- `manufacturer` / `brand` / `model`：20；
- 其他字段：10。

`BackendRegistry.match` 按 score 降序、backend id、profile id 排序。多个后端可以同时匹配同一设备，首页会展示多个选项。

### 3.5 `args` / `env` 展开变量

`BackendEnv.expand` 支持：

```text
${nativeDir}        nativeLibraryDir 绝对路径
${dataDir}          APP：应用私有 backend 目录；SHELL：/data/local/tmp/shark_backend/<id>
${filesDir}         同上，语义为 backend 文件根目录
${backendId}
${profileId}
${managerId}
${managerPackage}
${managerKsud}
${managerKmi}
${managerModule}
```

示例：

```json
"args": [
  "--profile",
  "${dataDir}/files/profiles/pyb110-g5489049-cve99491-profile.json"
]
```

```json
"env": {
  "PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gdf8d34.txt"
}
```

### 3.6 `managerPolicy`

示例：

```json
"managerPolicy": {
  "required": true,
  "supported": ["ksu", "ksu.fina", "ksu.next"],
  "default": "ksu.fina"
}
```

当前支持的管理器 ID：

```text
ksu
ksu.fina
ksu.next
ksu.baka
ksu.sukisu
ksu.yuki
ksu.sukisu_nova
```

规则：

- `required` 默认 `true`。
- `supported` 为空时使用全部管理器。
- `default` 不在 `supported` 中时，解析器会继续按 supported 顺序选择已安装项。
- 所有 profile 都应提供 `managerPolicy`；解析器在缺失时返回失败，即使该链不依赖管理器。
- 使用 `loadPolicy` 的 profile 必须提供 `managerPolicy`；否则解析器返回失败。
- 管理器解析只执行一次；payload 不要在运行中重新选择管理器。

### 3.7 `loadPolicy`

```json
"loadPolicy": "ksu_late_load"
```

或唯一例外：

```json
"loadPolicy": "legacy_prebound"
```

语义：

- `ksu_late_load`：payload 使用管理器 `ksud late-load` 加载 KSU KO；`ManagerResolver` 校验 `ksu.late_load` capability。
- `legacy_prebound`：payload 保留原预绑定 + `ksud insmod` 路径；仅当前 `cve_2026_98260/k6_12_81_gc3e244` 允许。
- 未声明 `loadPolicy` 的非 vivo profile，在已提供 `managerPolicy` 时按旧行为运行；新接入建议显式声明 `ksu_late_load`。

### 3.8 `verify`

支持类型：

```json
"verify": {
  "type": "managerLive",
  "manager": "ksu",
  "requireUid0": true,
  "timeoutMs": 20000
}
```

`managerLive`：

- 读取 `/proc/modules`，匹配 `<module> ... Live`；
- 如果直接读取未命中，再通过管理器 `ksud debug su` 或 `su -c` 读取；
- 可选 `requireUid0` 追加 uid 0 检查；
- `manager` 字段当前主要用于说明；实际模块名优先取 `ManagerSpec.moduleName`。

`uid0`：

```json
"verify": {
  "type": "uid0",
  "timeoutMs": 20000
}
```

`kernelMarker`：

```json
"verify": {
  "type": "kernelMarker",
  "marker": "kernelsu",
  "timeoutMs": 20000
}
```

`marker` 以 `/` 开头时读取该文件，非空即通过；否则在 `/proc/modules` 中查找包含该字符串的行。

`custom`：

```json
"verify": {
  "type": "custom",
  "command": ["/system/bin/sh", "-c", "id -u | grep -qx 0"],
  "timeoutMs": 20000
}
```

`custom` 以进程退出码 0 作为通过条件。新接入优先使用 `managerLive` + `requireUid0`；只有通用检查不足以表达时才使用 `custom`。

### 3.9 完整示例

简单 ELF + late-load：

```json
{
  "schema": 1,
  "id": "cve_2026_123456",
  "displayName": "CVE-2026-123456",
  "status": "VERIFIED",
  "entry": "libshark_backend_cve_2026_123456.so",
  "adapter": "com.shark.kty.backend.adapter.ManifestBackendAdapter",
  "profiles": [
    {
      "id": "k6_12_58_gdf8d34",
      "context": "shell",
      "match": {
        "kernelRelease": "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
        "manufacturer": ["vivo", "iqoo"]
      },
      "args": ["run"],
      "env": {
        "PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gdf8d34.txt"
      },
      "managerPolicy": {
        "required": true,
        "supported": ["ksu", "ksu.fina"],
        "default": "ksu"
      },
      "loadPolicy": "ksu_late_load",
      "verify": {
        "type": "managerLive",
        "manager": "ksu",
        "requireUid0": true,
        "timeoutMs": 20000
      },
      "timeoutMs": 180000,
      "notes": "Example: full kallsyms + manager ksud late-load."
    }
  ],
  "license": "GPL-2.0-only",
  "source": "CVE-2026-123456 work copy @ <commit>"
}
```

脚本入口 + 辅助 ELF：

```json
{
  "schema": 1,
  "id": "cve_2026_123457",
  "displayName": "CVE-2026-123457",
  "status": "VERIFIED",
  "entry": "scripts/run.sh",
  "nativeFiles": ["libshark_backend_cve_2026_123457_worker.so"],
  "profiles": [
    {
      "id": "k6_12_58_gdf8d34_shell",
      "context": "shell",
      "match": {
        "kernelRelease": "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
        "manufacturer": ["vivo", "iqoo"]
      },
      "args": ["--profile", "${dataDir}/files/profiles/pd2618.json"],
      "managerPolicy": {
        "required": true,
        "supported": ["ksu", "ksu.fina"],
        "default": "ksu.fina"
      },
      "loadPolicy": "ksu_late_load",
      "verify": {
        "type": "managerLive",
        "requireUid0": true
      },
      "timeoutMs": 300000,
      "entry": "scripts/run.sh"
    }
  ],
  "license": "GPL-2.0-only"
}
```

---

## 4. 接入前设计决策

### 4.1 选择 APP 还是 SHELL 上下文

| 上下文 | 适用场景 | 运行方式 | 数据目录 |
| --- | --- | --- | --- |
| `app` | 不需要 shell 权限、可直接从应用进程调用；例如 UMH/helper 链 | `ProcessBuilder` | 应用私有 `dataDir` |
| `shell` | 需要 Stellar/Shizuku 的 shell 身份；大多数内核 exploit | Stellar/Shizuku `newProcess` | `/data/local/tmp/shark_backend/<id>/`（运行前暂存） |

选择原则：

- 需要 `/dev/uhid`、tracefs、shell 权限或管理器 `ksud debug su` 的链通常选 `shell`。
- APP 上下文仍可读取 `SHARK_MANAGER_*`；管理器解析不受上下文限制。
- SHELL 上下文必须已有 Stellar/Shizuku 且已授权，否则 `BackendController` 在启动前返回 `SHELL_CHANNEL_UNAVAILABLE` 或 `SHELL_PERMISSION_REQUIRED`。
- APP 上下文不要求 shell channel；`BackendRequest.shellChannel` 可以为空。

### 4.2 选择加载策略

按以下顺序判断：

1. 如果链本身就是管理器 late-load，声明 `ksu_late_load`。
2. 如果链当前使用预绑定 + `finit_module`/`ksud insmod`：
   - 有该内核 build 的全量 kallsyms：改造成 live-kallsyms + `ksud late-load`。
   - 没有全量 kallsyms，且操作者明确允许保留旧路径：声明 `legacy_prebound`；当前只允许 `cve_2026_98260/k6_12_81_gc3e244`。
3. 如果链不需要加载 KSU KO（例如只做其他 root 原语），仍然必须提供 `verify` 和 `managerPolicy`（解析器要求）；按实际需要限定支持的管理器。

### 4.3 管理器依赖

- 需要 KSU late-load：`managerPolicy` 必须包含至少一个支持 `ksu.late_load` 的管理器，且运行时解析出的 `ManagerSpec.capabilities` 必须包含 `ksu.late_load`。
- 管理器能力由 `KsuManagerAdapter` 计算：需要 KMI 可解析，并且能定位到 `ksud` 或 APK 内含 `ksud`。
- 如果 payload 依赖特定管理器（例如 FinaSU 的路径或行为），在 `supported` 中限定，并把 `default` 设为实际目标。
- 不要在选择 profile 后运行中换管理器；需要在任务开始前由用户选择或使用 default。

### 4.4 KMI

`KsuManagerAdapter.kmiFor` 当前映射：

```text
6.18.* -> android17-6.18-kg5
6.12.* -> android16-6.12
6.6.*  -> android15-6.6
6.1.*  -> android14-6.1
```

payload 的 late-load 逻辑应：

- 优先使用 `SHARK_MANAGER_KMI` / `PYB110_KMI` / `CHAIN_KMI`；
- 对 6.18 的 `-kg5` / 无后缀两种拼写做尝试；
- 如果管理器不识别 `--kmi`，再尝试不带 `--kmi` 的 `ksud late-load`；
- 不在 payload 中猜测或硬编码管理器 APK 路径。

### 4.5 全量 kallsyms

- 文件格式：每行两列 `addr name`，地址为链接时地址（slide 为 0 时）。
- 若原始 dump 是三列 `addr type name`，转换时去掉 type 列。
- 数量阈值：当前实现要求超过 100000 条有效符号，避免误用不完整 dump。
- 运行时对每条地址加 slide，输出：
  ```text
  %016llx T <name>
  ```
- 完整 dump 随 bundle 放入 `files/ksyms/`；`BackendStager` 只复制当前 profile env 引用的那一份。
- 如果多个 profile 共用同一 dump，可以把同一个文件路径写进各自 `PYB110_KSYMS_RAW`。

### 4.6 超时

- `timeoutMs` 是 `BackendRunner` 的进程超时，不是单条命令超时。
- 竞争窗口、late-load、管理器重启等耗时链要留足时间；当前 6.18 P3 使用 300000ms，98260 普通 profile 使用 180000ms。
- payload 内部的 `ksud late-load` 子进程还应有自己的 bounded timeout；不要无限等待。
- 超时后 `BackendController` 返回 `TIMEOUT`，不会继续 root 验证。

---

## 5. 标准接入流程

### Step 1：建立 CVE 工作副本

```bash
cp -a /Users/tubi/Desktop/CVE-2026-123456 \
      "/Users/tubi/Desktop/CVE REPO/CVE-2026-123456"
```

要求：

- 只修改 `CVE REPO` 副本。
- 记录工作副本 commit（`tools/build_backends.py` 会写入 `source`）。
- 保留上游 `LICENSE`、`NOTICE`、`THIRD-PARTY-NOTICES.md`。
- 如果工作副本不是 git 仓库，`git_head` 会记录 `work-copy`；建议初始化并保留提交信息。

### Step 2：构建设备端入口

#### ELF 入口

1. 用目标 NDK/工具链构建 aarch64 ELF。
2. 确认 ELF 头：
   ```bash
   file /path/to/payload
   readelf -h /path/to/payload | grep -E 'Class|Data|Machine'
   ```
   期望：ELF64、little endian、AArch64。
3. 复制到 bundle：
   ```text
   backends/<id>/files/native/libshark_backend_<id>.so
   ```
4. 确认不依赖设备上不存在的动态库；需要随包的辅助 ELF 放进 `nativeFiles`。

#### 脚本入口

脚本放在 `files/` 下，例如 `files/scripts/run.sh`：

```sh
#!/system/bin/sh
set -eu
D="${SHARK_BACKEND_DATA_DIR:?}"
N="${SHARK_BACKEND_NATIVE_DIR:?}"
E="${SHARK_BACKEND_ENTRY_ELF:?}"
if [ -f "$D/files/ksyms_raw.txt" ]; then
  cp -f "$D/files/ksyms_raw.txt" /data/local/tmp/ksyms_raw.txt 2>/dev/null || true
fi
exec "$N/$E" "$@"
```

要点：

- `SHARK_BACKEND_DATA_DIR` 在 SHELL 上下文指向 `/data/local/tmp/shark_backend/<id>`；在 APP 上下文指向应用私有目录。
- `SHARK_BACKEND_NATIVE_DIR` 指向 `nativeLibraryDir`。
- `SHARK_BACKEND_ENTRY_ELF` 由 adapter 的 `extraEnv` 或 profile 的 `env` 传入，指向辅助 ELF 文件名。
- 脚本只做数据准备和 `exec`，复杂逻辑放在 ELF 中。
- 脚本入口在 manifest 的 `entry` 或 profile 的 `entry` 中写相对 `files/` 的路径，例如 `scripts/run.sh`。

### Step 3：处理管理器与 late-load

#### 3.1 读取管理器信息

payload 优先读取：

```text
SHARK_MANAGER_ID
SHARK_MANAGER_PACKAGE
SHARK_MANAGER_APK
SHARK_MANAGER_NATIVE_DIR
SHARK_MANAGER_KSUD
SHARK_MANAGER_MODULE
SHARK_MANAGER_KMI
SHARK_MANAGER_LEGACY_TOKEN
```

旧 PYB110 payload 还使用 `LegacyManagerEnv` 映射出的变量；新增 payload 不要新增旧变量依赖。

#### 3.2 late-load 前准备

有全量 kallsyms 时，payload 需要：

1. 读取 `PYB110_KSYMS_RAW` / `SHARK_MANAGER_*` 对应的原始 dump。
2. 对每条符号加当前 slide，写入 `/data/local/tmp/shark_ksyms_live_<pid>.txt`。
3. 创建 dummy `kptr_restrict` 文件，内容为 `2`。
4. 在子进程中：
   ```c
   unshare(CLONE_NEWNS);
   mount(NULL, "/", NULL, MS_PRIVATE | MS_REC, NULL);
   mount(live_path, "/proc/kallsyms", NULL, MS_BIND, NULL);
   mount(kptr_path, "/proc/sys/kernel/kptr_restrict", NULL, MS_BIND, NULL);
   ```
5. 执行：
   ```text
   <ksud> late-load --kmi <kmi> --allow-shell --package-name <package>
   ```
   或在不支持 `--kmi` 的旧管理器上：
   ```text
   <ksud> late-load --allow-shell --package-name <package>
   ```
6. 等待 `kernelsu ... Live`，再进行管理器安装/收尾。

参考实现：

- 98260 gate live-kallsyms：[plant_core.inc](</Users/tubi/Desktop/CVE REPO/CVE-2026-98260/src/plant_core.inc#L3327>)、[t66127_binder.inc](</Users/tubi/Desktop/CVE REPO/CVE-2026-98260/src/t66127_binder.inc#L75>)
- 99491 w61258 agent：[W61258_agent.c](</Users/tubi/Desktop/CVE REPO/CVE-2026-99491/tools/w61258/W61258_agent.c#L449>)
- 99490 P3：[main.rs](</Users/tubi/Desktop/CVE REPO/CVE-2026-99490/src/main.rs#L7750>)
- 143204 late-load：[lateload.inc](</Users/tubi/Desktop/CVE REPO/CVE-2026-143204/src/lateload.inc#L616>)

#### 3.3 关键注意点

- `ksuinit::load_module` 只解析 KO 的 undefined symbols；但 live-kallsyms 仍应来自该 build 的完整 dump，避免漏符号。
- 在 vivo gate 的 fake-cred 子进程中读取 `/proc/modules` 可能卡在 `hks-dfd` gate；模块状态由外层父进程验证，子进程只负责加载。
- `unshare`/`mount` 需要足够的 root capability 和 SELinux 权限；要在真机验证。
- 不把 `insmod`/`finit_module` 作为 late-load 失败后的 fallback。
- 不要只看 `ksud` 退出码 0；必须等待 `/proc/modules` 出现 `Live`。
- `ksud late-load` 可能自行后台化；父进程要轮询模块状态，不要立即认定失败。
- 管理器不识别 `--kmi` 时，尝试不带 `--kmi` 的版本；这仍然是 late-load，不是预绑定。

#### 3.4 没有全量 kallsyms

- 如果当前 build 的 profile 本身 `gate = 0`，并且源码走 non-gate `ksud late-load`，可以按原路径接入，不需要全量 dump。例如当前 `cve_2026_98260/k6_12_58_g0a092`。
- 如果 `gate = 1` 且没有全量 dump，按操作者确认保留 `legacy_prebound`；当前只有 `cve_2026_98260/k6_12_81_gc3e244`。
- 不要为了减少工作量而把有全量 dump 的 profile 标成 `legacy_prebound`。

### Step 4：编写 `backend.json`

最小可用配置见 3.9。新增时检查：

- `id` 与目录名一致；
- `status` 为 `VERIFIED` 之前不要放入 `backends/`；
- `entry` 文件存在且类型正确；
- 每个 profile 的 `context`、`match`、`verify`、`managerPolicy`、`loadPolicy`、`timeoutMs` 完整；
- `args` 与 payload 的 CLI 匹配；例如 98260 的 Rust 入口需要 `["run"]`，漏掉会只打印 usage；
- `env` 的 `${dataDir}/files/...` 路径在 bundle 中存在；
- 需要全量 kallsyms 的 profile 设置 `PYB110_KSYMS_RAW`；
- `nativeFiles` 列出所有辅助 ELF；
- 许可证和来源信息完整。

### Step 5：选择或实现 adapter

#### 5.1 ManifestBackendAdapter

适合：

- 只有静态 argv/env；
- 不需要旧 PYB110 变量；
- 不需要额外的 manager 旧变量映射；
- 不需要自定义 `expectedExitCodes`。

在 manifest 中省略 `adapter` 或写：

```json
"adapter": "com.shark.kty.backend.adapter.ManifestBackendAdapter"
```

#### 5.2 LegacyBackendAdapter

适合：

- 需要 `PYB110_*` 环境变量；
- 需要 `ManagerLegacyEnvMapper` 的旧管理器变量；
- 需要根据 profile 生成额外环境变量；
- 需要 `SHARK_BACKEND_ENTRY_ELF` 等脚本辅助变量。

示例：

```kotlin
package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.runner.CommandSpec

class Cve2026123456Adapter(descriptor: BackendDescriptor) : LegacyBackendAdapter(descriptor) {
    override suspend fun buildCommand(request: BackendRequest): CommandSpec =
        buildLegacy(
            request = request,
            extraEnv = mapOf(
                "SHARK_BACKEND_ENTRY_ELF" to "libshark_backend_cve_2026_123456_worker.so",
                "MY_CHAIN_FLAG" to "1",
            ),
            includePyb110 = false,
        )
}
```

规则：

- 继承 `LegacyBackendAdapter` 时，默认会加入 `PYB110_*` 变量；不需要时传 `includePyb110 = false`。
- 需要旧管理器变量时，在 `LegacyManagerEnv` 增加对应 backend 分支。
- 不在 adapter 中查询 `PackageManager`、拼 `su` 或读取 `/data/adb` 管理器路径；统一使用 `request.manager`。
- 不在 adapter 中执行 root 验证；由 `RootVerifier` 负责。
- 不在 adapter 中把失败伪装成成功；`verifyResult` 默认返回 null，由 profile 的 `verify` 处理。

### Step 6：映射管理器环境变量

所有旧变量字面量集中在：

```text
app/app/src/main/java/com/shark/kty/backend/legacy/LegacyManagerEnv.kt
```

当前映射：

| backend | 旧变量 |
| --- | --- |
| `cve_2026_98260` | `PYB110_MANAGER`、`PYB110_KSUD`、`PYB110_KMI` |
| `cve_2026_99491` | `PYB110_MANAGER`、`PYB110_MANAGER_PKG`、`CVE99491_KSU_MANAGER`、`CVE99491_KSU_LIB`、`PYB110_KSUD`、`PYB110_KMI` |
| `cve_2026_99490` | `CHAIN_MANAGER`、`CHAIN_KSUD`、`CHAIN_KMI` |
| `cve_2026_143204` | `KSU_PACKAGE` |
| `cve_2026_143466`、`cve_2026_97935` | `UAR_MANAGER` |

新增 backend 时：

1. 优先让 payload 读取 `SHARK_MANAGER_*`，无需新增旧变量。
2. 如果 payload 已经固定使用旧变量，在 `LegacyManagerEnv` 增加分支，并只在 adapter 中使用。
3. 同步更新 `LegacyManagerEnv` 的单元测试/映射测试。
4. 运行 grep 确认旧变量只命中 `backend/legacy/LegacyManagerEnv.kt`。

### Step 7：接入 `tools/build_backends.py`

推荐做法是给新 backend 增加一个 `build_<id>` 函数，并加入 `main` 的调用列表。现有 helper：

```python
profile(
    profile_id,
    release,
    *,
    context="shell",
    entry=None,
    args=None,
    manager_default="ksu",
    manager_supported=None,
    timeout_ms=180000,
    notes=None,
    vivo=None,
    load_policy="ksu_late_load",
    env=None,
)
```

```python
write_backend(
    backend_id,
    display_name,
    *,
    entry,
    adapter,
    profiles,
    source_repo,
    license_name,
    native_files=None,
    notes=None,
)
```

示意：

```python
def build_123456(cve_repo: Path) -> None:
    src = cve_repo / "CVE-2026-123456"
    dst = BACKENDS / "cve_2026_123456"
    if dst.exists():
        shutil.rmtree(dst)
    dst.mkdir(parents=True)
    copy(
        src / "out" / "payload",
        dst / "files" / "native" / "libshark_backend_cve_2026_123456.so",
    )
    copy(
        src / "ksyms" / "gdf8d34.txt",
        dst / "files" / "ksyms" / "gdf8d34.txt",
    )
    profiles = [
        profile(
            "k6_12_58_gdf8d34",
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            entry="libshark_backend_cve_2026_123456.so",
            args=["run"],
            env={"PYB110_KSYMS_RAW": "${dataDir}/files/ksyms/gdf8d34.txt"},
            manager_default="ksu",
            timeout_ms=180000,
            notes="full kallsyms + manager late-load",
        )
    ]
    write_backend(
        "cve_2026_123456",
        "CVE-2026-123456",
        entry="libshark_backend_cve_2026_123456.so",
        adapter="com.shark.kty.backend.adapter.Cve2026123456Adapter",
        profiles=profiles,
        source_repo=src,
        license_name="GPL-2.0-only",
    )
```

注意：

- `profile()` 会自动根据 `VIVO_RELEASES` 添加 `manufacturer: ["vivo", "iqoo"]`；新增 vivo/iQOO 内核时先把它加入 `VIVO_RELEASES`。
- `write_backend()` 当前写入 `status: "VERIFIED"`；只对已完成验证的后端使用。
- `build_<id>()` 通常会清空并重建 `backends/<id>/`；不要在该目录手工保留未复制进工作副本的文件。
- `source_repo` 的 `git_head()` 写入 `source`；工作副本不是 git 仓库时记录 `work-copy`。

如果暂时不接入 builder，可以在隔离目录准备 bundle，再：

```bash
python3 tools/import_backend.py \
  --source /path/to/staged/cve_2026_123456 \
  --dest backends
```

`import_backend.py` 会校验并复制到 `backends/<id>/`，同时写入 `IMPORT.json`。

### Step 8：打包与 SHELL 数据暂存

`prepareSharkBackends` 行为：

1. 只读取 `backends/*/backend.json`；
2. 校验 backend id、profile id、状态、入口类型和 aarch64 ELF；
3. 把 `backend.json`、`files/`（不含 `files/native/`）、`LICENSE`、`NOTICE` 复制到 assets；
4. 把默认入口、profile 入口和 `nativeFiles` 中的 ELF 复制到 `jniLibs/arm64-v8a/`；
5. 生成 `assets/backends/backend_index.json`。

SHELL 上下文：

- `BackendBundleLoader` 先把 bundle 解压到应用私有 `filesDir/backends/<id>/`。
- `BackendStager` 再通过 Stellar/Shizuku 把 `files/` 复制到 `/data/local/tmp/shark_backend/<id>/`。
- `SHARK_BACKEND_DATA_DIR`、`SHARK_BACKEND_FILES_DIR`、`PYB110_FILES_DIR` 指向暂存目录。
- `files/ksyms/` 是多 MB 数据，默认只复制 profile env 引用的那一份；`files/ksyms_raw.txt` 是顶层文件，会正常复制。
- 如果新 payload 需要额外的 `files/ksyms/<other>.txt`，必须在该 profile 的 env 中引用它，或调整暂存逻辑。
- APP 上下文不使用 `BackendStager`，数据在应用私有目录，payload 直接读取。

注意：

- `SHARK_MANAGER_SPEC` 在 APP 上下文会写入 `dataDir/manager.json`；SHELL 上下文的 `dataDir` 是 shell 暂存目录，应用进程写入该文件不可靠。SHELL payload 请使用 `SHARK_MANAGER_*` 环境变量。
- `TMPDIR` 在 SHELL 上下文为 `/data/local/tmp`，在 APP 上下文为应用 `filesDir/tmp`。
- `SHARK_BACKEND_RESULT` 在 SHELL 上下文为 `/data/local/tmp/shark_result_<backend>_<profile>.json`，在 APP 上下文为 `dataDir/result.json`。

### Step 9：测试

至少补充/运行：

```bash
cd app
./gradlew :app:testDebugUnitTest
```

建议测试项：

- 新 backend 能被 `BackendManifest.parse` 解析；
- profile 数量、profile id、`args`、`loadPolicy` 符合预期；
- 目标 `kernelRelease` + manufacturer 匹配到新 backend；
- 每个 profile 的 `entry` 存在于 bundle；
- 每个 profile env 引用的 `files/ksyms/...` 存在于 bundle；
- adapter 能生成非空 `CommandSpec`，argv 从 `nativeLibraryDir` 或 `/system/bin/sh` 开始；
- `PYB110_LOAD_POLICY` 等加载策略变量正确；
- `legacy_prebound` 只出现在批准的 profile；
- `research` 后端不进入 `BackendRegistry`。

当前测试文件：

- [BackendCoreTest.kt](</Users/tubi/Desktop/shark-clean/app/app/src/test/java/com/shark/kty/backend/BackendCoreTest.kt>)

然后：

```bash
cd app
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

APK 检查：

```bash
unzip -l app/app/build/outputs/apk/release/app-release.apk | grep 'assets/backends/cve_2026_123456'
unzip -p app/app/build/outputs/apk/release/app-release.apk \
  assets/backends/backend_index.json
```

确认：

- `backend_index.json` 包含新 backend 和预期 profile 数量；
- APK 中存在 `assets/backends/<id>/backend.json` 和所需 `files/`；
- 入口 ELF 存在于 `lib/arm64-v8a/`；
- `research` 后端不在 APK。

### Step 10：真机验证与状态升级

真机验证至少记录：

```text
设备型号 / 品牌
内核 release（uname -r）
Android 版本 / SDK
SELinux 状态（getenforce）
Shell 通道（Stellar/Shizuku）及授权状态
管理器（package / version / KMI）
backend id / profile id / context
加载策略（ksu_late_load / legacy_prebound）
后端退出码 / 是否超时
/proc/modules 中的 kernelsu ... Live 行
uid 0 证据（ksud debug su 或 su -c id）
RootVerifier 结果
```

建议命令：

```bash
adb shell uname -a
adb shell getenforce
adb shell cat /proc/modules | grep -i kernelsu
adb logcat -s SharkBackend
```

通过条件：

- `RootVerifier` 返回成功；
- `managerLive` 通过；
- `requireUid0` 为 true 时 uid 0 通过；
- 失败时能看到明确的错误码和日志。

只有完成设备验证后，才把 `status` 从 `CANDIDATE` 改为 `VERIFIED` 并放入 `backends/`。

### Step 11：文档、许可证与发布

- 保留上游 `LICENSE`、`NOTICE`、`THIRD-PARTY-NOTICES.md`。
- 更新 `README.md` 的后端表、profile 数量和已知限制。
- 更新 `NOTICE`（根目录与 `app/app/src/main/assets/licenses/NOTICE.txt` 保持同步）。
- 更新 `app/app/src/main/assets/manual.md` 的后端表和异常处理。
- 如新增例外（例如 `legacy_prebound`），同步更新 `AGENTS.md`、`docs/`、`NOTICE`、`README.md`。
- 如果修改了 CVE 工作副本，更新该工作副本的 `MODIFICATIONS.md` 并记录产物哈希。

---

## 6. 模板

### 6.1 最小 `backend.json`

见 3.9。首次接入建议复制 `backends/_template/backend.json`，修改 `id`、`displayName`、`entry`、`profiles`、`source`。

### 6.2 adapter 模板

```kotlin
package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.runner.CommandSpec

class Cve2026123456Adapter(descriptor: BackendDescriptor) : LegacyBackendAdapter(descriptor) {
    override suspend fun buildCommand(request: BackendRequest): CommandSpec =
        buildLegacy(
            request = request,
            extraEnv = mapOf(
                "SHARK_BACKEND_ENTRY_ELF" to "libshark_backend_cve_2026_123456_worker.so",
            ),
            includePyb110 = false,
        )
}
```

### 6.3 管理器映射模板

```kotlin
"cve_2026_123456" -> {
    env["MY_MANAGER_PACKAGE"] = manager.packageName
    manager.ksudPath?.let { env["MY_MANAGER_KSUD"] = it }
    manager.kmi?.let { env["MY_MANAGER_KMI"] = it }
}
```

新增后确认旧变量只出现在 `LegacyManagerEnv.kt`。

### 6.4 脚本入口模板

```sh
#!/system/bin/sh
set -eu
D="${SHARK_BACKEND_DATA_DIR:?}"
N="${SHARK_BACKEND_NATIVE_DIR:?}"
E="${SHARK_BACKEND_ENTRY_ELF:?}"
exec "$N/$E" "$@"
```

### 6.5 live-kallsyms C 片段

```c
static int write_live_kallsyms(const char *raw, const char *out,
                               unsigned long long slide)
{
    FILE *in = fopen(raw, "r");
    FILE *dst = fopen(out, "w");
    char line[512];
    unsigned long long n = 0;

    if (!in || !dst) {
        if (in) fclose(in);
        if (dst) fclose(dst);
        return -1;
    }
    while (fgets(line, sizeof(line), in)) {
        char *p = line, *end, *name;
        unsigned long long addr;

        while (*p == ' ' || *p == '\t') p++;
        addr = strtoull(p, &end, 16);
        if (end == p) continue;
        name = end;
        while (*name == ' ' || *name == '\t') name++;
        char *nl = strpbrk(name, "\r\n");
        if (nl) *nl = 0;
        if (!*name || !addr) continue;
        fprintf(dst, "%016llx T %s\n", addr + slide, name);
        n++;
    }
    fclose(in);
    fflush(dst);
    fsync(fileno(dst));
    fclose(dst);
    chmod(out, 0644);
    return n > 100000ULL ? 0 : -1;
}
```

### 6.6 私有挂载命名空间片段

```c
if (unshare(CLONE_NEWNS) != 0) return -1;
if (mount(NULL, "/", NULL, MS_PRIVATE | MS_REC, NULL) != 0) return -1;
if (mount(live, "/proc/kallsyms", NULL, MS_BIND, NULL) != 0) return -1;
if (mount(kptr_dummy, "/proc/sys/kernel/kptr_restrict",
          NULL, MS_BIND, NULL) != 0) return -1;
```

之后在同一子进程中 `exec` 管理器 `ksud late-load`。

### 6.7 构建函数模板

见 Step 7。

---

## 7. 常见错误与排查

| 现象 / 错误 | 可能原因 | 处理 |
| --- | --- | --- |
| `KERNEL_UNSUPPORTED` | `kernelRelease`/manufacturer 未匹配 | 检查 `match` 是否精确到 `uname -r`；vivo/iQOO 是否加入 `VIVO_RELEASES` 或 `manufacturer` |
| `invalid backend id` | id 不符合 `cve_<year>_<number>` 或目录名不一致 | 修正 id/目录 |
| `refusing non-VERIFIED bundle` | `backends/` 中存在 CANDIDATE/RESEARCH | 移到 `research/` 或完成验证后再放回 |
| `entry ... is not an aarch64 ELF` | 入口不是 ELF64 AArch64 | 重新用 aarch64 工具链构建；检查 `readelf -h` |
| `script entry missing` | `entry` 是 `.sh` 但 `files/` 下不存在 | 放到 `files/scripts/...` 并检查 manifest |
| `SHELL_CHANNEL_UNAVAILABLE` | 未连接 Stellar/Shizuku | 先启动并授权外部 shell |
| `SHELL_PERMISSION_REQUIRED` | shell 通道未授权 | 在 Stellar/Shizuku 中授权 Shark |
| `MANAGER_MISSING` | 未安装支持的管理器，或 `managerPolicy` 缺失 | 检查包名和 `managerPolicy` |
| `MANAGER_MISMATCH` | 已安装管理器不在 `supported` | 调整 supported/default 或让用户选择 |
| `MANAGER_LATE_LOAD_UNAVAILABLE` | `ksu_late_load` 但 manager 没有 capability | 确认 KMI 可解析、ksud/APK 可用；检查 `KsuManagerAdapter` |
| `ROOT_UNVERIFIED` | 进程退出 0 但模块未 Live 或 uid 非 0 | 查看日志、`/proc/modules`、`ksud debug su` |
| `TIMEOUT` | `timeoutMs` 不足或 payload 卡住 | 增加 profile timeout；检查 late-load/竞争等待逻辑 |
| 后端非预期退出 | argv/args 错误、入口路径错误、payload 失败 | 对比 payload 的 CLI usage；例如 98260 需要 `["run"]` |
| 首页/菜单显示异常 | 名称过长或未按 profile 命名 | 使用短 `displayName` + `k6_..._<tag>` profile id；检查 `displayLabel` |
| 日志没有 `kernelsu ... Live` | late-load 未成功或模块未加载 | 检查 `ksud` 路径、KMI、live kallsyms、SELinux、mount namespace |
| `ksud` 报未知 `--kmi` | 管理器版本不支持 | 使用不带 `--kmi` 的 late-load fallback |
| kallsyms 数量不足 | dump 不完整/格式错误 | 使用完整 dump；两列 `addr name`；确认 >100000 条 |
| `unshare`/`mount` 失败 | 权限/SELinux/子进程上下文不足 | 在 fake-cred/root 子进程执行；检查 SELinux 日志 |
| SHELL 数据读取失败 | 应用 `filesDir` 对 shell 不可读 | 使用 `BackendStager` 暂存路径；检查 `SHARK_BACKEND_DATA_DIR` |
| SHELL 缺少 ksyms | `files/ksyms/...` 未被 profile env 引用 | 在 profile `env` 中写 `${dataDir}/files/ksyms/...` |
| 辅助 ELF 缺失 | 未加入 `nativeFiles` 或入口列表 | 加到 `nativeFiles`，重新运行 builder/import |
| 旧变量出现在新代码 | 直接在 adapter/payload 写 `PYB110_MANAGER` | 移到 `LegacyManagerEnv.kt`；新 payload 用 `SHARK_MANAGER_*` |
| `SHARK_MANAGER_SPEC` 在 SHELL 上下文读不到 | 应用进程未能写 shell 暂存目录 | 使用 `SHARK_MANAGER_*` 环境变量 |
| `legacy_prebound` 被导入器报错 | 不是批准的 gc3e244 | 新增例外需操作者确认并更新 importer/controller/docs |

---

## 8. 验收清单

### 8.1 Bundle

- [ ] `backend_id` 与目录名一致，格式合法。
- [ ] `status` 为 `VERIFIED`（仅在完成设备验证后）。
- [ ] `displayName` 清晰，推荐 `CVE-2026-<编号>`。
- [ ] `entry` 存在且类型正确。
- [ ] `profiles` 至少一个，id 合法。
- [ ] 每个 profile 的 `match`、`context`、`verify`、`managerPolicy` 完整。
- [ ] `loadPolicy` 明确；late-load profile 声明 `ksu_late_load`。
- [ ] `args` 与 payload CLI 一致。
- [ ] `env` 路径展开后文件存在。
- [ ] 全量 kallsyms 格式正确，数量足够。
- [ ] 辅助 ELF 已加入 `nativeFiles`。
- [ ] `LICENSE`、`NOTICE`、来源 commit 完整。

### 8.2 代码与构建

- [ ] adapter 类可被 `BackendCatalog.adapterFor` 加载。
- [ ] adapter 不查询管理器、不拼 `su`/`ksud`、不做 root 验证。
- [ ] 旧管理器变量只出现在 `LegacyManagerEnv.kt`。
- [ ] `build_backends.py` 能生成 bundle，`import_backend.py --check` 通过。
- [ ] `BackendCoreTest` 增加匹配/资产/命令测试。
- [ ] `:app:testDebugUnitTest` 通过。
- [ ] `:app:assembleDebug`、`:app:assembleRelease` 通过。
- [ ] APK `backend_index.json` 包含新 backend，profile 数量正确。
- [ ] APK 中不存在 research 后端。

### 8.3 真机

- [ ] Stellar/Shizuku 可用且已授权（SHELL 上下文）。
- [ ] 目标内核匹配到正确 backend/profile。
- [ ] 管理器解析为预期 package/ksud/KMI。
- [ ] late-load 后 `/proc/modules` 出现 `kernelsu ... Live`。
- [ ] `RootVerifier` 通过，uid 0 通过。
- [ ] 失败场景能返回正确错误码。
- [ ] 记录设备/内核/管理器/通道/backend/profile/结果证据。

---

## 9. 当前后端与参考实现

| 后端 | profile 数 | 说明 |
| --- | ---: | --- |
| `cve_2026_98260` | 28 | 27 个 late-load；`k6_12_81_gc3e244` 是唯一 `legacy_prebound`；`g0a092` 上游 `gate=0`，走 non-gate late-load |
| `cve_2026_99490` | 2 | PD2505 6.12.58 + P3 6.18.21 g7fcbff |
| `cve_2026_99491` | 4 | real_cred 三个 + vivo 6.12.58 w61258 |
| `cve_2026_143204` | 2 | 6.18.21 app + 6.12.58 vivo shell |
| `cve_2026_143466` | 1 | 6.12.58 gdf8d34 |
| `cve_2026_97935` | 1 | 6.12.58 gdf8d34，静态 ELF |

研究态（不进入 `backends/`、索引和 APK）：

- `cve_2026_145930`：kTLS Dirty Wrap，研究态。
- `cve_2026_99233`：读写原语已验证，cred/root 收尾未验证。

参考文件：

- 架构：[PRIVILEGE_BACKEND_DESIGN.md](PRIVILEGE_BACKEND_DESIGN.md)
- 施工记录：[PRIVILEGE_BACKEND_IMPLEMENTATION.md](PRIVILEGE_BACKEND_IMPLEMENTATION.md)
- 模板：[backends/_template/backend.json](../backends/_template/backend.json)
- 98260 工作副本修改说明：[MODIFICATIONS.md](</Users/tubi/Desktop/CVE REPO/CVE-2026-98260/MODIFICATIONS.md>)
- 99491 工作副本修改说明：[MODIFICATIONS.md](</Users/tubi/Desktop/CVE REPO/CVE-2026-99491/MODIFICATIONS.md>)
- 99490 工作副本修改说明：[MODIFICATIONS.md](</Users/tubi/Desktop/CVE REPO/CVE-2026-99490/MODIFICATIONS.md>)

---

## 10. 附录：命令与错误码速查

### 10.1 生成与校验

```bash
python3 tools/build_backends.py --cve-repo "/Users/tubi/Desktop/CVE REPO"
python3 tools/import_backend.py --check backends
```

### 10.2 构建与测试

```bash
cd app
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

### 10.3 APK 检查

```bash
unzip -p app/app/build/outputs/apk/release/app-release.apk \
  assets/backends/backend_index.json

unzip -l app/app/build/outputs/apk/release/app-release.apk \
  | grep 'assets/backends/<backend_id>'

unzip -l app/app/build/outputs/apk/release/app-release.apk \
  | grep 'lib/arm64-v8a/libshark_backend_'
```

### 10.4 架构 grep gate

```bash
# 在仓库根目录执行
grep -R -n -E 'BuildConfig\.LITE|SHARK_LITE|Shark Lite|ManagerKind\.DYNAMIC|SharkShell|PrivBackend\.SELF' app/app/src

grep -R -n -E 'sharkVivo|sharkVivo61821|sharkWacom|sharkWacom61258|sharkOnly61821|VIVO_IQOO_SUPPORT|VIVO_61821_SUPPORT|WACOM61821_SUPPORT|WACOM61258_SUPPORT|ONLY_61821' app

grep -R -n -E 'PYB110_MANAGER|CHAIN_MANAGER|KSU_PACKAGE' app/app/src/main/java
```

第三个 grep 的结果应只出现在 `backend/legacy/LegacyManagerEnv.kt`。

### 10.5 常见错误码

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
RUNNING
UNKNOWN
```

---

## 11. 结语

接入新后端的核心不是把 ELF 放进 APK，而是把以下五件事同时做对：

1. **匹配**：设备上下文、内核 release、厂商/品牌条件准确。
2. **管理器**：任务开始前解析一次，能力满足，旧变量只在兼容层。
3. **加载**：有全量 kallsyms 的 vivo/iQOO profile 走 late-load；例外有明确记录。
4. **数据**：APP/SHELL 上下文、assets/native 分工、shell 暂存、ksyms 文件都正确。
5. **验证**：退出码、模块 Live、uid 0 和管理器状态分别独立检查。

按本文流程完成后，再更新 README、NOTICE、manual、AGENTS 和真机验证记录。
