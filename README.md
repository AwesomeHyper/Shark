# Shark

Shark 是单一产品线的 Android 临时 Root 工具（applicationId `com.shark.kty`）。
它通过外部 **Stellar**（优先）或 **Shizuku** 获取 shell 权限，按设备内核匹配可插拔的
CVE 提权后端，再由 KernelSU 系管理器加载 LKM，最后由应用侧 `RootVerifier` 独立验证
uid 0 与 `kernelsu ... Live`。

> 已移除：Full/Lite 双版本与 `-lite` 后缀、Shark Shell、无线 ADB 配对、starter、
> Dynamic Switching、管理器热切换、universal ksud。Shell 通道只剩
> `shell.stellar` 和 `shell.shizuku`。

## 当前能力

- **单一产品线**：应用名、版本号和 APK 资产统一为 Shark。
- **提权后端**：CVE bundle 通过 `BackendAdapter -> CommandSpec -> BackendRunner`
  执行，后端退出 0 不等于成功。
- **管理器注入**：`ManagerResolver -> ManagerSpec` 在任务开始前只解析一次；
  旧变量只出现在 adapter/legacy 映射层。
- **vivo/iQOO**：有全量 kallsyms 的 profile 声明 `ksu_late_load`，并校验
  `ManagerSpec.capabilities` 含 `ksu.late_load`；没有全量且明确标记的
  `legacy_prebound` profile 保留原路径（当前仅 `cve_2026_98260/k6_12_81_gc3e244`）。
- **研究隔离**：`research/backends/` 不参与 Gradle 构建、索引和 APK。

## 已接入的 VERIFIED 后端

| 后端 | profile | 上下文 | KO 加载 | 备注 |
| --- | --- | --- | --- | --- |
| `cve_2026_98260` | 28 个 profile（20 个原 profile + 8 个新增 vivo/iQOO） | shell | 27 个 late-load，1 个 legacy_prebound | `gc3e244` 无全量 kallsyms，保留原 prebound + ksud insmod |
| `cve_2026_99490` | 6.12.58 gdf8d34；6.18.21 g7fcbff P3 | shell | 管理器 late-load | P3 工作副本已加入 live kallsyms + late-load |
| `cve_2026_99491` | 6.18.21 g7fcbff / g5489049，6.12.69 gb1d12d48，6.12.58 gdf8d34 w61258 | shell | 管理器 late-load | real_cred + w61258 两条链 |
| `cve_2026_143204` | 6.18.21 g5489049；6.12.58 gdf8d34 | app / shell | 管理器 late-load | 6.12.58 由 wrapper 准备 ksyms |
| `cve_2026_143466` | 6.12.58 gdf8d34 | shell | 管理器 late-load | 仅实测 profile |
| `cve_2026_97935` | 6.12.58 gdf8d34 | shell | 管理器 late-load | 静态 ELF 入口，设备端无 Python |

研究态：`cve_2026_145930`（kTLS Dirty Wrap）、`cve_2026_99233`（读写原语已验证，
cred/root 收尾未验证）。`cve_2026_98260` 的 `gc3e244` 是唯一 `legacy_prebound`
例外；其余 vivo/iQOO profile 均走管理器 late-load。

## 支持的管理器

KernelSU、KernelSU Next、FinaSU、BakaSU、SukiSU Ultra、YukiSU、SukiSU Nova。
管理器 APK 不随 Shark 分发；`KsuManagerAdapter` 负责定位包名、APK、native lib、
`ksud`/`libksud.so`、模块名、legacy token 与 KMI。

## 项目结构

```text
backends/<backend_id>/          VERIFIED 后端 bundle（backend.json + files/ + LICENSE/NOTICE）
research/backends/              研究态后端，不参与构建
app/app/src/main/java/com/shark/kty/
  MainActivity.kt               仅 UI/状态/导航，调用 BackendController
  backend/
    model/ bundle/ catalog/
    adapter/                    BackendAdapter、ManifestBackendAdapter、各 CVE adapter
    manager/                    ManagerResolver、ManagerSpec、KsuManagerAdapter
    channel/                    shell.stellar / shell.shizuku / BackendStager
    runner/                     BackendRunner、CommandSpec
    verify/                     RootVerifier、VerifySpec
    legacy/                     旧变量兼容映射（仅此处出现旧变量名）
    BackendController.kt
  HistoryStore.kt
app/app/src/main/jniLibs/arm64-v8a/
  libshark_backend_*.so         由 Gradle 从 backends/ 复制
  libsusfs_guard_lkm*.so
  libhybridmount.so
tools/build_backends.py         从 CVE REPO 工作副本生成 bundle
tools/import_backend.py         导入/校验 VERIFIED bundle
```

## 构建与测试

```bash
cd app
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
```

构建任务 `prepareSharkBackends` 会：

1. 只读取 `backends/*/backend.json` 中 `status == VERIFIED` 的项；
2. 校验 backend ID、profile ID、入口（aarch64 ELF 或 `.sh`）；
3. 把 `files/` 复制到 `assets/backends/<id>/`；
4. 把入口/辅助 ELF 复制到生成的 `jniLibs/arm64-v8a/`；
5. 生成只包含 VERIFIED 后端的 `assets/backends/backend_index.json`。

`research/` 从不被该任务读取。保留 `arm64-v8a` ABI 过滤，不再有按内核/机型/品牌
裁剪的 Gradle property、`BuildConfig` 字段或 `packaging.excludes`。

## CVE 工作副本规则

需要修改 CVE 源码、脚本、profile 或构建文件时，只允许修改
`/Users/tubi/Desktop/CVE REPO/<原目录名>/` 副本；`/Users/tubi/Desktop/CVE-*`
原仓库保持只读。`backend.json` 记录来源 commit，bundle 保留原 LICENSE/NOTICE。
`tools/build_backends.py --cve-repo "/Users/tubi/Desktop/CVE REPO"` 负责生成，
`tools/import_backend.py --check backends` 负责校验。

## 已知限制

- 当前环境未连接 Android 设备，未完成设备级回归（Stellar/Shizuku 授权、APP/SHELL
  上下文、管理器缺失/不匹配、vivo 冷启动 late-load、退出 0 但 root 验证失败等）。
- `cve_2026_98260/k6_12_81_gc3e244` 仍使用原 prebound + `ksud insmod`；该 build
  没有全量 kallsyms，按操作者确认作为 `legacy_prebound` 例外接入。
- `cve_2026_98260/k6_12_58_g0a092` 在 `K61258_plant.c` 中 `gate = 0`，源码本身
  就是 non-gate `ksud late-load`；它没有全量 kallsyms，但按原路径接入，不列为
  `legacy_prebound`。
- 98260 的 6 个 gate profile、99491 w61258、99490 P3 已改成 live kallsyms +
  `ksud late-load`，但尚未完成真机验证。
- SHELL 上下文启动前会把 backend `files/` 通过 Stellar/Shizuku 暂存到
  `/data/local/tmp/shark_backend/<id>/`；该暂存路径、大文件 stdin 传输和 SELinux
  权限尚未真机验证。
- 143204 的预构建 `out/uar`/`out/uar61821` 来自旧 commit `b0ea2d5`，当前工作副本
  HEAD 为 `6eb80cc`；未重新构建，需要在设备上复核。
- 99491 的 `pms110-gb1d12d48` profile 来自既有 Shark 发布，桌面 profile 标记为
  derived（verified=0）；需要在设备上复核。
- 99490 P3 的源码 profile 是 `g7fcbff`；`g5489049` 的 99490 P3 需要另行适配，
  当前发布的是 `k6_18_21_g7fcbff_p3`。

## 文档

- [提权后端接入指南](docs/PRIVILEGE_BACKEND_INTEGRATION.md)
- [提权后端设计](docs/PRIVILEGE_BACKEND_DESIGN.md)
- [提权后端施工方案](docs/PRIVILEGE_BACKEND_IMPLEMENTATION.md)

## 许可

Shark 自研代码采用 GPL-3.0；导入的 CVE 后端保留各自许可证，详见 `NOTICE` 与
`backends/<id>/LICENSE`。
