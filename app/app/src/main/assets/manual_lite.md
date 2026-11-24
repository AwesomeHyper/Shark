# Shark Lite 使用手册

## 前置

1. 已安装并启用一个 KernelSU 系管理器（KernelSU / SukiSU / KernelSU-Next / BakaSU / FinaSU / YukiSU / SukiSU Nova，单选）。
2. 已安装 **Stellar**（推荐）或 **Shizuku**，并在其中完成无线调试配对与授权。

## 首次使用

1. 打开 Stellar，完成无线调试配对，确认 Stellar 自身服务已启动。
2. 打开 Shark Lite，首页会显示“Stellar 未运行（点击打开）”或“授权 Stellar”。
3. 按提示打开 Stellar / 授予 Shark 权限；状态卡显示“Stellar 已授权”后点“一键越狱”。
4. 越狱成功后按提示打开管理器安装/激活 KernelSU 模块。

Lite 不提供开机自动越狱。重启后需要重新打开 Stellar（配对状态保留）再进入 Shark Lite 手动越狱。

## 首页

- **ROOT管理器**：选择当前设备使用的管理器。Lite 不提供 Dynamic Switching 与热切换，ksud 从已安装的管理器 APK 原地执行。
- **拓展功能**：SUSFS、VFS 与越狱后软重启。
- **使用手册**、日志、历史与更新与完整版一致。

## 拓展功能

- **SUSFS 支持**：越狱后加载 `libsusfs_guard_lkm*.so`（6.18/6.12 线；6.6 线不显示）。
- **VFS 支持**：仅 6.18.21 入口显示，越狱后加载 `libhybridmount.so`。
- **越狱后软重启**：可选立即/1/2/3 分钟后 `ctl.restart zygote`，用于让模块生效。

## ColorOS 机型

OPPO / OnePlus / realme 上，Lite 默认在越狱后：

- 停用安全弹窗（风险提示 HAL）；
- 卸载内核安全防护（`oplus_secure_guard_new`）。

这两项没有开关，也不再显示在界面上。

## Lite 不包含

- 通用管理器热切换与 Dynamic Switching（`libksud_universal.so`）
- Droidspaces 模块下载
- 自带无线/有线 ADB 配对界面
- 开机自动越狱、无障碍自启动与相关前台服务

## 注意

- 仅支持信息卡中列出的内核版本；不受支持的机型不会启动越狱。
- 越狱过程会停泊僵尸进程，**不要 kill -9**；异常时重启手机。
- 提示 `EXIT=13`（`page event ids not found` / `votes=0`）时，关闭开发者选项中的系统跟踪后重启，再立即运行。
- 运行后内存占用升高：探测阶段会临时扩大 ftrace 缓冲区，异常退出时可能残留；root shell 执行 `echo 0 > /sys/kernel/tracing/tracing_on`、`echo 1 > /sys/kernel/tracing/buffer_size_kb` 还原，重启也会恢复。
- 同一内核下管理器加载失败时可尝试 KernelSU-Next（v3.4.2 已验证）。
- 解锁与越狱有风险，请自行备份数据。
