package com.shark.kty.backend

import android.content.Context
import android.util.Log
import com.shark.kty.HistoryStore
import com.shark.kty.backend.bundle.BackendBundleLoader
import com.shark.kty.backend.catalog.BackendCatalog
import com.shark.kty.backend.channel.BackendStager
import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.channel.ShellChannels
import com.shark.kty.backend.manager.ManagerCapability
import com.shark.kty.backend.manager.ManagerCatalog
import com.shark.kty.backend.manager.ManagerPolicy
import com.shark.kty.backend.manager.ManagerResolution
import com.shark.kty.backend.manager.ManagerSpec
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.DeviceContext
import com.shark.kty.backend.model.ExecutionContext
import com.shark.kty.backend.runner.BackendRunner
import com.shark.kty.backend.runner.CommandSpec
import com.shark.kty.backend.verify.RootVerifier
import com.shark.kty.backend.verify.VerifyResult
import kotlinx.coroutines.CancellationException
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class BackendController(private val context: Context) {
    data class Snapshot(
        val running: Boolean,
        val backendId: String? = null,
        val profileId: String? = null,
        val managerId: String? = null,
        val state: String? = null,
    )

    private val appContext = context.applicationContext
    private val registry = BackendCatalog.registry(appContext)
    private val bundleLoader = BackendBundleLoader(appContext)
    private val runner = BackendRunner()
    private val verifier = RootVerifier(runner)
    private val lock = AtomicBoolean(false)

    @Volatile
    var snapshot: Snapshot? = null
        private set

    suspend fun run(
        device: DeviceContext,
        selected: BackendProfileMatch?,
        preferredManager: String?,
        options: BackendOptions,
        onLog: (String) -> Unit,
    ): BackendResult {
        val match = selected ?: registry.match(device).firstOrNull()
        if (match == null) {
            return BackendResult(
                success = false,
                errorCode = BackendError.KERNEL_UNSUPPORTED,
                message = "当前机型/内核没有匹配的提权后端",
                backendId = "",
                profileId = "",
            )
        }
        val backend = match.backend
        val profile = match.profile
        logEvent(
            "backend.match",
            "backend=${backend.id.value} profile=${profile.id} score=${match.score}",
        )
        if (backend.status != com.shark.kty.backend.model.BackendStatus.VERIFIED) {
            return BackendResult(
                success = false,
                errorCode = BackendError.BACKEND_NOT_VERIFIED,
                message = "后端未通过 VERIFIED 审核",
                backendId = backend.id.value,
                profileId = profile.id,
            )
        }
        if (!lock.compareAndSet(false, true)) {
            return BackendResult(
                success = false,
                errorCode = BackendError.RUNNING,
                message = "已有提权任务在运行",
                backendId = backend.id.value,
                profileId = profile.id,
            )
        }
        val startedAt = System.currentTimeMillis()
        snapshot = Snapshot(true, backend.id.value, profile.id, null, "starting")
        var historyStarted = false
        var manager: ManagerSpec? = null
        try {
            val currentChannel = ShellChannels.current()
            val channel: ShellChannel? = when (profile.context) {
                ExecutionContext.SHELL -> {
                    if (currentChannel == null) {
                        return fail(
                            BackendError.SHELL_CHANNEL_UNAVAILABLE,
                            "Stellar/Shizuku 未连接",
                            backend.id.value,
                            profile.id,
                            null,
                            onLog,
                        )
                    }
                    if (!currentChannel.isGranted()) {
                        return fail(
                            BackendError.SHELL_PERMISSION_REQUIRED,
                            "${currentChannel.label} 未授权",
                            backend.id.value,
                            profile.id,
                            null,
                            onLog,
                        )
                    }
                    currentChannel
                }
                ExecutionContext.APP -> currentChannel?.takeIf { it.isGranted() }
            }

            if (device.isVivoIqoo &&
                profile.loadPolicy != "ksu_late_load" &&
                profile.loadPolicy != "legacy_prebound"
            ) {
                return fail(
                    BackendError.MANAGER_LATE_LOAD_UNAVAILABLE,
                    "vivo/iQOO profile 必须声明 loadPolicy=ksu_late_load 或 legacy_prebound",
                    backend.id.value,
                    profile.id,
                    null,
                    onLog,
                )
            }

            if (profile.loadPolicy == "legacy_prebound" &&
                (backend.id.value != "cve_2026_98260" || profile.id != "k6_12_81_gc3e244")
            ) {
                return fail(
                    BackendError.MANAGER_LATE_LOAD_UNAVAILABLE,
                    "legacy_prebound 仅允许操作者确认的 cve_2026_98260/k6_12_81_gc3e244 例外",
                    backend.id.value,
                    profile.id,
                    null,
                    onLog,
                )
            }

            val resolution = BackendCatalog.managerResolver(appContext).resolve(
                policy = profile.managerPolicy,
                preferred = preferredManager,
                device = device,
                loadPolicy = profile.loadPolicy,
                channel = channel,
            )
            when (resolution) {
                is ManagerResolution.Failed -> {
                    logEvent(
                        if (resolution.code == BackendError.MANAGER_LATE_LOAD_UNAVAILABLE) {
                            "manager.mismatch"
                        } else {
                            "manager.missing"
                        },
                        "backend=${backend.id.value} profile=${profile.id} code=${resolution.code}",
                    )
                    return fail(
                        resolution.code,
                        resolution.message,
                        backend.id.value,
                        profile.id,
                        null,
                        onLog,
                    )
                }
                is ManagerResolution.Resolved -> manager = resolution.spec
            }
            val resolvedManager = manager
            if (profile.loadPolicy == "ksu_late_load" &&
                !resolvedManager.has(ManagerCapability.KSU_LATE_LOAD)
            ) {
                return fail(
                    BackendError.MANAGER_LATE_LOAD_UNAVAILABLE,
                    "manager ${resolvedManager.id.value} 缺少 ksu.late_load",
                    backend.id.value,
                    profile.id,
                    resolvedManager.id.value,
                    onLog,
                )
            }
            logEvent(
                "manager.resolve",
                "backend=${backend.id.value} profile=${profile.id} manager=${resolvedManager.id.value} " +
                    "package=${resolvedManager.packageName} capabilities=" +
                    resolvedManager.capabilities.joinToString(",") { it.id },
            )

            val localDataDir = bundleLoader.extract(backend.id.value)
            val dataDir = if (profile.context == ExecutionContext.SHELL) {
                val shell = channel ?: return fail(
                    BackendError.SHELL_CHANNEL_UNAVAILABLE,
                    "SHELL backend requires an external shell channel",
                    backend.id.value,
                    profile.id,
                    resolvedManager.id.value,
                    onLog,
                )
                val requiredFiles = profile.env.values
                    .filter { it.startsWith("\${dataDir}/files/ksyms/") }
                    .map { it.removePrefix("\${dataDir}/files/") }
                    .toSet()
                try {
                    BackendStager.stage(shell, localDataDir, backend.id.value, requiredFiles)
                } catch (t: Throwable) {
                    return fail(
                        BackendError.UNKNOWN,
                        "backend data staging failed: ${t.message ?: t.javaClass.simpleName}",
                        backend.id.value,
                        profile.id,
                        resolvedManager.id.value,
                        onLog,
                    )
                }
            } else {
                localDataDir
            }
            val nativeDir = File(appContext.applicationInfo.nativeLibraryDir)
            val request = BackendRequest(
                backend = backend,
                profile = profile,
                device = device,
                manager = resolvedManager,
                shellChannel = channel,
                dataDir = dataDir,
                nativeDir = nativeDir,
                appFilesDir = if (profile.context == ExecutionContext.SHELL) dataDir else appContext.filesDir,
                options = options,
            )
            val adapter = BackendCatalog.adapterFor(backend)
            val command = adapter.buildCommand(request)

            HistoryStore.start(
                appContext,
                backend.id.value,
                profile.id,
                resolvedManager.id.value,
                resolvedManager.displayName,
                backend.displayName,
                device.kernelRelease,
                device.model,
            )
            historyStarted = true
            logEvent(
                "backend.start",
                "backend=${backend.id.value} profile=${profile.id} context=${profile.context.id} " +
                    "manager=${resolvedManager.id.value} load_policy=${profile.loadPolicy ?: "none"}",
            )
            onLog(
                "SharkBackend: starting ${backend.displayName} / ${profile.id} " +
                    "(${profile.context.id}, ${resolvedManager.displayName})",
            )
            snapshot = Snapshot(true, backend.id.value, profile.id, resolvedManager.id.value, "running")
            appContext.getSharedPreferences("shark_backend", Context.MODE_PRIVATE).edit()
                .putString("status", "RUNNING")
                .apply()
            val process = runner.run(command, channel) { line ->
                HistoryStore.append(line)
                onLog(line)
            }
            logEvent(
                "backend.exit",
                "backend=${backend.id.value} profile=${profile.id} exit=${process.exitCode} " +
                    "timed_out=${process.timedOut}",
            )
            if (process.timedOut) {
                logEvent(
                    "backend.timeout",
                    "backend=${backend.id.value} profile=${profile.id} timeout_ms=${profile.timeoutMs}",
                )
                return finish(
                    success = false,
                    code = BackendError.TIMEOUT,
                    message = "后端执行超时",
                    exit = process.exitCode,
                    verify = null,
                    backendId = backend.id.value,
                    profileId = profile.id,
                    managerId = resolvedManager.id.value,
                    startedAt = startedAt,
                    historyStarted = historyStarted,
                    onLog = onLog,
                )
            }
            if (process.exitCode == null || process.exitCode !in command.expectedExitCodes) {
                return finish(
                    success = false,
                    code = BackendError.UNKNOWN,
                    message = "后端非预期退出：${process.exitCode ?: "null"}",
                    exit = process.exitCode,
                    verify = null,
                    backendId = backend.id.value,
                    profileId = profile.id,
                    managerId = resolvedManager.id.value,
                    startedAt = startedAt,
                    historyStarted = historyStarted,
                    onLog = onLog,
                )
            }
            val verify = verifier.verify(profile.verify, request)
            if (!verify.ok) {
                logEvent(
                    "backend.verify.fail",
                    "backend=${backend.id.value} profile=${profile.id} manager=${resolvedManager.id.value} " +
                        "detail=${verify.detail}",
                )
                return finish(
                    success = false,
                    code = BackendError.ROOT_UNVERIFIED,
                    message = "root 验证失败：${verify.detail}",
                    exit = process.exitCode,
                    verify = verify,
                    backendId = backend.id.value,
                    profileId = profile.id,
                    managerId = resolvedManager.id.value,
                    startedAt = startedAt,
                    historyStarted = historyStarted,
                    onLog = onLog,
                )
            }
            logEvent(
                "backend.verify.ok",
                "backend=${backend.id.value} profile=${profile.id} manager=${resolvedManager.id.value} " +
                    "verify=${verify.code}",
            )
            return finish(
                success = true,
                code = "OK",
                message = "root 已验证：${verify.detail}",
                exit = process.exitCode,
                verify = verify,
                backendId = backend.id.value,
                profileId = profile.id,
                managerId = resolvedManager.id.value,
                startedAt = startedAt,
                historyStarted = historyStarted,
                onLog = onLog,
            )
        } catch (e: CancellationException) {
            logEvent("backend.cancel", "backend=${backend.id.value} profile=${profile.id}")
            val result = finish(
                success = false,
                code = BackendError.CANCELLED,
                message = "任务已取消",
                exit = null,
                verify = null,
                backendId = backend.id.value,
                profileId = profile.id,
                managerId = manager?.id?.value,
                startedAt = startedAt,
                historyStarted = historyStarted,
                onLog = onLog,
            )
            throw e
        } catch (t: Throwable) {
            return finish(
                success = false,
                code = BackendError.UNKNOWN,
                message = t.message ?: t.javaClass.simpleName,
                exit = null,
                verify = null,
                backendId = backend.id.value,
                profileId = profile.id,
                managerId = manager?.id?.value,
                startedAt = startedAt,
                historyStarted = historyStarted,
                onLog = onLog,
            )
        } finally {
            snapshot = Snapshot(false)
            lock.set(false)
        }
    }

    private fun fail(
        code: String,
        message: String,
        backendId: String,
        profileId: String,
        managerId: String?,
        onLog: (String) -> Unit,
    ): BackendResult {
        appContext.getSharedPreferences("shark_backend", Context.MODE_PRIVATE).edit()
            .putString("status", code)
            .apply()
        onLog("SharkBackend: $code $message")
        return BackendResult(
            success = false,
            errorCode = code,
            message = message,
            backendId = backendId,
            profileId = profileId,
            managerId = managerId,
        )
    }

    private fun finish(
        success: Boolean,
        code: String,
        message: String,
        exit: Int?,
        verify: VerifyResult?,
        backendId: String,
        profileId: String,
        managerId: String?,
        startedAt: Long,
        historyStarted: Boolean,
        onLog: (String) -> Unit,
    ): BackendResult {
        val duration = System.currentTimeMillis() - startedAt
        appContext.getSharedPreferences("shark_backend", Context.MODE_PRIVATE).edit()
            .putString("status", if (success) "SUCCESS" else code)
            .apply()
        if (historyStarted) {
            HistoryStore.finish(success, exit, duration, if (success) null else "$code: $message")
        }
        onLog(if (success) "SharkBackend: $message" else "SharkBackend: $code $message")
        return BackendResult(
            success = success,
            errorCode = code,
            message = message,
            exitCode = exit,
            verify = verify,
            backendId = backendId,
            profileId = profileId,
            managerId = managerId,
            durationMs = duration,
        )
    }

    suspend fun isManagerLive(): Boolean =
        verifier.isManagerLive("kernelsu", ShellChannels.current()?.takeIf { it.isGranted() })

    suspend fun cleanModuleDirs(
        device: DeviceContext,
        managerId: String?,
        onLog: (String) -> Unit,
    ): Boolean {
        val find = "find /data/adb/modules /data/adb/modules_update " +
            "/data/adb/modules_updates -mindepth 1 -maxdepth 1 " +
            "-exec rm -rf {} + 2>/dev/null"
        return runRootOps(device, managerId, "clean_module_dirs", onLog) { ksud ->
            if (ksud != null) "printf '$find\\n' | '$ksud' debug su" else "su -c '$find'"
        }
    }

    suspend fun softReboot(
        device: DeviceContext,
        managerId: String?,
        onLog: (String) -> Unit,
    ): Boolean = runRootOps(device, managerId, "soft_reboot", onLog) { ksud ->
        if (ksud != null) {
            "printf 'setprop ctl.restart zygote\\n' | '$ksud' debug su"
        } else {
            "su -c 'setprop ctl.restart zygote'"
        }
    }

    private suspend fun runRootOps(
        device: DeviceContext,
        managerId: String?,
        profileId: String,
        onLog: (String) -> Unit,
        script: (String?) -> String,
    ): Boolean {
        val channel = ShellChannels.current()?.takeIf { it.isGranted() }
        val manager = resolveManager(device, managerId, channel) ?: return false
        val context = if (channel != null) ExecutionContext.SHELL else ExecutionContext.APP
        val result = runner.run(
            CommandSpec(
                backendId = BackendId("custom_root_ops"),
                profileId = profileId,
                context = context,
                argv = listOf("/system/bin/sh", "-c", script(manager.ksudPath)),
                env = linkedMapOf(
                    "PATH" to "/system/bin:/system/xbin:/data/adb/ksu/bin",
                    "HOME" to "/",
                ),
                cwd = "/",
                timeoutMs = 30_000L,
            ),
            channel,
        ) { line -> onLog(line) }
        return result.exitCode == 0
    }

    private suspend fun resolveManager(
        device: DeviceContext,
        managerId: String?,
        channel: ShellChannel?,
    ): ManagerSpec? {
        val profile = managerId?.let { ManagerCatalog.byId(it) } ?: return null
        val resolution = BackendCatalog.managerResolver(appContext).resolve(
            policy = ManagerPolicy(
                required = true,
                supported = listOf(profile.id.value),
                default = profile.id.value,
            ),
            preferred = profile.id.value,
            device = device,
            loadPolicy = "ksu_late_load",
            channel = channel,
        )
        return (resolution as? ManagerResolution.Resolved)?.spec
    }

    private fun logEvent(event: String, fields: String) {
        Log.i("SharkBackend", "$event $fields")
    }
}
