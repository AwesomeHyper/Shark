package com.shark.kty.backend.verify

import com.shark.kty.backend.BackendError
import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.ExecutionContext
import com.shark.kty.backend.runner.BackendRunner
import com.shark.kty.backend.runner.CommandSpec
import com.shark.kty.backend.runner.ProcessResult
import kotlinx.coroutines.delay

class RootVerifier(
    private val runner: BackendRunner = BackendRunner(),
) {
    suspend fun isManagerLive(
        module: String,
        channel: com.shark.kty.backend.channel.ShellChannel?,
        timeoutMs: Long = 8_000L,
    ): Boolean {
        val context = if (channel != null && channel.isAvailable() && channel.isGranted()) {
            ExecutionContext.SHELL
        } else {
            ExecutionContext.APP
        }
        val spec = CommandSpec(
            backendId = BackendId("custom_root_verify"),
            profileId = "manager_live",
            context = context,
            argv = listOf("/system/bin/sh", "-c", "cat /proc/modules 2>/dev/null"),
            env = linkedMapOf(
                "PATH" to "/system/bin:/system/xbin:/data/adb/ksu/bin",
                "HOME" to "/",
            ),
            cwd = "/",
            timeoutMs = timeoutMs,
        )
        val result = runner.run(spec, channel) { }
        if (result.timedOut) return false
        return result.lines.any { line ->
            Regex("^${Regex.escape(module)}\\s+.*\\bLive\\b").containsMatchIn(line)
        }
    }

    suspend fun verify(spec: VerifySpec, request: BackendRequest): VerifyResult {
        return try {
            when (spec.type) {
                "managerLive" -> verifyManagerLive(spec, request)
                "uid0" -> verifyUid0(spec, request)
                "kernelMarker" -> verifyKernelMarker(spec, request)
                "custom" -> verifyCustom(spec, request)
                else -> VerifyResult(false, BackendError.ROOT_UNVERIFIED, "unknown verify type: ${spec.type}")
            }
        } catch (t: Throwable) {
            VerifyResult(false, BackendError.ROOT_UNVERIFIED, t.message ?: t.javaClass.simpleName)
        }
    }

    private suspend fun verifyManagerLive(spec: VerifySpec, request: BackendRequest): VerifyResult {
        val module = request.manager?.moduleName ?: spec.marker ?: "kernelsu"
        var live = false
        for (attempt in 0 until 3) {
            live = managerLiveOnce(request, module, spec.timeoutMs)
            if (live) break
            if (attempt < 2) delay(400)
        }
        if (!live) {
            return VerifyResult(false, BackendError.ROOT_UNVERIFIED, "module $module is not Live")
        }
        if (spec.requireUid0) {
            val uid = verifyUid0(spec, request)
            if (!uid.ok) return uid
        }
        return VerifyResult(true, "OK", "module $module Live")
    }

    private suspend fun managerLiveOnce(
        request: BackendRequest,
        module: String,
        timeoutMs: Long,
    ): Boolean {
        val probe = probe(
            request,
            listOf("/system/bin/sh", "-c", "cat /proc/modules 2>/dev/null"),
            timeoutMs,
        )
        if (probe.timedOut) return false
        val pattern = Regex("^${Regex.escape(module)}\\s+.*\\bLive\\b")
        if (probe.lines.any { pattern.containsMatchIn(it) }) return true

        val ksud = request.manager?.ksudPath
        val rootProbe = if (ksud != null) {
            probe(
                request,
                listOf(
                    "/system/bin/sh",
                    "-c",
                    "printf 'cat /proc/modules\\n' | '$ksud' debug su 2>/dev/null",
                ),
                timeoutMs,
            )
        } else {
            probe(
                request,
                listOf("/system/bin/sh", "-c", "su -c 'cat /proc/modules' 2>/dev/null"),
                timeoutMs,
            )
        }
        return rootProbe.lines.any { pattern.containsMatchIn(it) }
    }

    private suspend fun verifyUid0(spec: VerifySpec, request: BackendRequest): VerifyResult {
        val ksud = request.manager?.ksudPath
        val argv = if (ksud != null) {
            listOf(
                "/system/bin/sh",
                "-c",
                "printf 'id -u\\n' | '$ksud' debug su 2>/dev/null",
            )
        } else {
            listOf("/system/bin/sh", "-c", "su -c 'id -u' 2>/dev/null")
        }
        var lastUid: String? = null
        for (attempt in 0 until 3) {
            val probe = probe(request, argv, spec.timeoutMs)
            if (probe.timedOut) {
                return VerifyResult(false, BackendError.ROOT_UNVERIFIED, "uid0 probe timed out")
            }
            lastUid = probe.lines
                .map { it.trim() }
                .lastOrNull { it.matches(Regex("^[0-9]+$")) }
            if (lastUid == "0") {
                return VerifyResult(true, "OK", "uid=0")
            }
            if (attempt < 2) delay(400)
        }
        return VerifyResult(false, BackendError.ROOT_UNVERIFIED, "uid probe returned ${lastUid ?: "no uid"}")
    }

    private suspend fun verifyKernelMarker(spec: VerifySpec, request: BackendRequest): VerifyResult {
        val marker = spec.marker
            ?: return VerifyResult(false, BackendError.ROOT_UNVERIFIED, "kernelMarker requires marker")
        val argv = if (marker.startsWith("/")) {
            listOf("/system/bin/sh", "-c", "cat '$marker' 2>/dev/null")
        } else {
            listOf("/system/bin/sh", "-c", "cat /proc/modules 2>/dev/null")
        }
        val probe = probe(request, argv, spec.timeoutMs)
        if (probe.timedOut) {
            return VerifyResult(false, BackendError.ROOT_UNVERIFIED, "kernel marker probe timed out")
        }
        val ok = if (marker.startsWith("/")) {
            probe.lines.any { it.isNotBlank() }
        } else {
            probe.lines.any { it.contains(marker) }
        }
        return if (ok) {
            VerifyResult(true, "OK", "marker=$marker")
        } else {
            VerifyResult(false, BackendError.ROOT_UNVERIFIED, "kernel marker missing: $marker")
        }
    }

    private suspend fun verifyCustom(spec: VerifySpec, request: BackendRequest): VerifyResult {
        val command = spec.command
            ?: return VerifyResult(false, BackendError.ROOT_UNVERIFIED, "custom verify requires command")
        val probe = probe(request, command, spec.timeoutMs)
        return if (probe.exitCode == 0 && !probe.timedOut) {
            VerifyResult(true, "OK", "custom verify passed")
        } else {
            VerifyResult(false, BackendError.ROOT_UNVERIFIED, "custom verify failed exit=${probe.exitCode}")
        }
    }

    private suspend fun probe(
        request: BackendRequest,
        argv: List<String>,
        timeoutMs: Long,
    ): ProcessResult {
        val channel = request.shellChannel?.takeIf { it.isAvailable() && it.isGranted() }
        val context = if (channel != null) ExecutionContext.SHELL else ExecutionContext.APP
        val spec = CommandSpec(
            backendId = BackendId("custom_root_verify"),
            profileId = "verify",
            context = context,
            argv = argv,
            env = linkedMapOf(
                "PATH" to "/system/bin:/system/xbin:/data/adb/ksu/bin",
                "HOME" to "/",
            ),
            cwd = "/",
            timeoutMs = timeoutMs,
        )
        return runner.run(spec, channel) { }
    }
}
