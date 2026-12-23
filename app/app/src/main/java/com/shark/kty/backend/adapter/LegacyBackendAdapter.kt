package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.BackendResult
import com.shark.kty.backend.manager.ManagerLegacyEnvMapper
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.DeviceContext
import com.shark.kty.backend.runner.CommandSpec
import com.shark.kty.backend.runner.ProcessResult
import java.io.File

abstract class LegacyBackendAdapter(protected val descriptor: BackendDescriptor) : BackendAdapter {
    override val id: BackendId = descriptor.id

    override fun match(context: DeviceContext): List<BackendProfileMatch> =
        descriptor.profiles.mapNotNull { profile ->
            val score = profile.match.score(context) ?: return@mapNotNull null
            BackendProfileMatch(descriptor, profile, score)
        }

    override suspend fun verifyResult(
        result: ProcessResult,
        request: BackendRequest,
    ): BackendResult? = null

    protected fun buildLegacy(
        request: BackendRequest,
        extraEnv: Map<String, String> = emptyMap(),
        includePyb110: Boolean = true,
    ): CommandSpec {
        BackendEnv.writeManagerSpec(request)
        val entry = request.profile.entry ?: descriptor.entry
        val args = request.profile.args.map { BackendEnv.expand(it, request) }
        val argv = when {
            entry.endsWith(".sh") -> listOf("/system/bin/sh", BackendEnv.scriptEntry(request, entry)) + args
            entry.endsWith(".so") -> listOf(BackendEnv.nativeEntry(request, entry)) + args
            else -> error("unsupported backend entry: $entry")
        }
        val env = linkedMapOf<String, String>()
        env.putAll(BackendEnv.base(request))
        env.putAll(ManagerLegacyEnvMapper.map(descriptor.id, request.manager))
        if (includePyb110) env.putAll(pyb110Env(request))
        env.putAll(extraEnv)
        return CommandSpec(
            backendId = descriptor.id,
            profileId = request.profile.id,
            context = request.profile.context,
            argv = argv,
            env = env,
            cwd = request.dataDir.absolutePath,
            timeoutMs = request.profile.timeoutMs,
            resultFile = env["SHARK_BACKEND_RESULT"],
        )
    }

    private fun pyb110Env(request: BackendRequest): Map<String, String> {
        val release = request.device.kernelRelease
        val gate = LegacyPayloadPolicy.isGateKernel(release)
        val susfs = request.options.susfsSupport &&
            LegacyPayloadPolicy.supportsSusfs(descriptor.id, release)
        val vfs = request.options.vfsSupport &&
            LegacyPayloadPolicy.supportsVfs(descriptor.id, release)
        val susfsKo = if (release.startsWith("6.18.")) {
            "libsusfs_guard_lkm.so"
        } else {
            "libsusfs_guard_lkm_612.so"
        }
        return linkedMapOf(
            "PYB110_DIR" to request.nativeDir.absolutePath,
            "PYB110_FILES_DIR" to request.appFilesDir.absolutePath,
            "PYB110_LATE_LOAD" to "1",
            "PYB110_LOAD_POLICY" to (request.profile.loadPolicy ?: ""),
            "PYB110_UNLOAD_GUARD" to if (request.options.unloadGuard) "1" else "0",
            "PYB110_GATE" to if (gate) "1" else "0",
            "PYB110_DISABLE_ANTIROOT" to if (request.options.antiRootGuard) "1" else "0",
            "PYB110_CHASE" to if (request.options.chaseRetry) "1" else "0",
            "PYB110_SUSFS" to if (susfs) "1" else "0",
            "PYB110_VFS" to if (vfs) "1" else "0",
            "PYB110_SUSFS_KO" to File(request.nativeDir, susfsKo).absolutePath,
            "PYB110_VFS_KO" to File(request.nativeDir, "libhybridmount.so").absolutePath,
        )
    }
}
