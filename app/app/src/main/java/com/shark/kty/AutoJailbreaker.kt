package com.shark.kty

import android.content.Context
import kotlinx.coroutines.delay

enum class AutoKind { SUCCESS, FAILURE, SKIP }

data class AutoResult(val kind: AutoKind, val message: String)

/**
 * The boot jailbreak flow, run inside the shell keeper's foreground service.
 */
object AutoJailbreaker {
    suspend fun run(context: Context, progress: (String) -> Unit): AutoResult {
        val result = runInternal(context, progress)
        Diag.log(context, "auto result: ${result.kind} ${result.message}")
        return result
    }

    private suspend fun runInternal(context: Context, progress: (String) -> Unit): AutoResult {
        val prefs = context.getSharedPreferences("pyb110", Context.MODE_PRIVATE)
        Diag.log(context, "auto run: pref=" + prefs.getBoolean("auto_jailbreak", false))
        if (!prefs.getBoolean("auto_jailbreak", false)) {
            return AutoResult(AutoKind.SKIP, "自动越狱未开启")
        }

        /* A panic during the last auto attempt leaves the flag set; do not
         * keep bootlooping: drop the switch and say why. */
        if (prefs.getBoolean("auto_attempt", false)) {
            prefs.edit().putBoolean("auto_attempt", false).apply()
            val reason = getprop("ro.boot.bootreason")
            if (reason.contains("kernel_panic") || reason.contains("watchdog")) {
                prefs.edit().putBoolean("auto_jailbreak", false).apply()
                return AutoResult(AutoKind.FAILURE, "上次自动越狱引发重启，已关闭开机自动越狱")
            }
        }

        if (PrivService.pick() == null) {
            progress("启动 Shark Shell…")
            ShellSupervisor.ensureServer(context) { progress(it) }
        }
        var backend = PrivService.pick() != null
        for (i in 0 until 3) {
            if (backend) break
            delay(1000)
            backend = PrivService.pick() != null
        }
        if (!backend || !PrivService.granted()) {
            return AutoResult(AutoKind.FAILURE, "Shark Shell 未就绪")
        }

        val release = runCatching { android.system.Os.uname().release }
            .getOrDefault(JailbreakCore.KERNEL_UNKNOWN)
        val kind = JailbreakCore.kindFor(release)
            ?: return AutoResult(AutoKind.FAILURE, "当前内核不支持自动越狱：$release")
        val active = runCatching { JailbreakCore.readDeviceState().first }.getOrDefault(false)
        if (active) {
            return AutoResult(AutoKind.SKIP, "KernelSU 已在运行，跳过自动越狱")
        }

        val managerKind = prefs.getString("manager", "KERNELSU") ?: "KERNELSU"
        val managerPkg = JailbreakCore.managerRuntime(managerKind).second
        val preflight = runCatching {
            PrivService.newProcess(
                arrayOf(
                    "sh", "-c",
                    "[ -n \"\$(pm path '$managerPkg' 2>/dev/null)\" ] || " +
                        "[ -x /data/adb/ksu/bin/ksud ] || [ -x /data/adb/ksud ]"
                ),
                arrayOf("PATH=/system/bin:/system/xbin:/data/adb/ksu/bin", "HOME=/"), "/"
            ).waitFor()
        }.getOrDefault(-1)
        if (preflight != 0) {
            return AutoResult(AutoKind.FAILURE, "未安装管理器 $managerPkg，跳过自动越狱")
        }
        if (!RunLock.tryAcquire()) {
            return AutoResult(AutoKind.SKIP, "已有越狱任务在运行，跳过自动越狱")
        }

        try {
            prefs.edit().putBoolean("auto_attempt", true).apply()
            val nativeDir = context.applicationInfo.nativeLibraryDir
            val lib = JailbreakCore.runnerLib(nativeDir, kind, release)
                ?: return AutoResult(AutoKind.FAILURE, "当前内核不支持自动越狱：$release")
            val cfg = JailbreakCore.EnvConfig(
                kind = kind,
                release = release,
                managerKind = managerKind,
                antiRootGuard = prefs.getBoolean("antiroot_guard", true),
                unloadGuard = prefs.getBoolean("unload_guard", true),
                susfsSupport = prefs.getBoolean("susfs_support", false),
                vfsSupport = prefs.getBoolean("vfs_support", false),
                universal = managerKind == "DYNAMIC" && JailbreakCore.supportsUniversal(kind),
                chaseRetry = prefs.getBoolean(
                    "chase_retry", JailbreakCore.defaultChaseRetry(kind)
                )
            )
            val env = JailbreakCore.buildEnv(context, cfg, nativeDir)
            val model = JailbreakCore.resolveDeviceName()
            HistoryStore.start(
                context, JailbreakCore.managerLabel(managerKind), kind, release, model
            )
            progress("开始越狱…")
            var lastLine = ""
            val startedAt = System.currentTimeMillis()
            val rc = JailbreakCore.runStreaming(arrayOf(lib, "run"), env, nativeDir) { line ->
                HistoryStore.append(line)
                lastLine = line
                if (line.isNotBlank()) progress(line.take(90))
            }
            val ok = runCatching { JailbreakCore.readDeviceState().first }.getOrDefault(false) ||
                (rc == 0 && kind == "WACOM61258X")
            val success = rc == 0 && ok
            HistoryStore.finish(success, rc, System.currentTimeMillis() - startedAt)
            if (success) {
                if (!BootFlow.bootstrapDone(context)) {
                    Bootstrap.ensurePrivileges(context) { line ->
                        android.util.Log.i("SharkShell", "bootstrap: $line")
                    }
                }
                /* OPPO wipes non-whitelisted accessibility at each unlock; its
                 * cloud list gets replaced by OTA, so repair it when due. */
                if (OplusA11yHeal.ensure(context) { line ->
                        android.util.Log.i("SharkShell", "a11y heal: $line")
                    }
                ) {
                    AccessibilityEnabler.enable(context)
                }
                return AutoResult(AutoKind.SUCCESS, "自动越狱成功，KernelSU 已加载")
            }
            val tail = if (lastLine.isNotBlank()) "（$lastLine）" else ""
            return AutoResult(AutoKind.FAILURE, "自动越狱失败 exit=$rc$tail，打开 Shark 查看日志")
        } finally {
            prefs.edit().putBoolean("auto_attempt", false).apply()
            RunLock.release()
        }
    }

    private fun getprop(key: String): String = runCatching {
        val p = Runtime.getRuntime().exec(arrayOf("/system/bin/getprop", key))
        val text = p.inputStream.bufferedReader().use { it.readText() }.trim()
        p.waitFor()
        text
    }.getOrDefault("")
}
