package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.BackendResult
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.DeviceContext
import com.shark.kty.backend.runner.CommandSpec
import com.shark.kty.backend.runner.ProcessResult

class ManifestBackendAdapter(protected val descriptor: BackendDescriptor) : BackendAdapter {
    override val id: BackendId = descriptor.id

    override fun match(context: DeviceContext): List<BackendProfileMatch> =
        descriptor.profiles.mapNotNull { profile ->
            val score = profile.match.score(context) ?: return@mapNotNull null
            BackendProfileMatch(descriptor, profile, score)
        }

    override suspend fun buildCommand(request: BackendRequest): CommandSpec {
        BackendEnv.writeManagerSpec(request)
        val entry = request.profile.entry ?: descriptor.entry
        val args = request.profile.args.map { BackendEnv.expand(it, request) }
        val argv = when {
            entry.endsWith(".sh") -> listOf("/system/bin/sh", BackendEnv.scriptEntry(request, entry)) + args
            entry.endsWith(".so") -> listOf(BackendEnv.nativeEntry(request, entry)) + args
            entry.startsWith("/") -> listOf(entry) + args
            else -> error("unsupported backend entry: $entry")
        }
        val env = BackendEnv.base(request)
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

    override suspend fun verifyResult(
        result: ProcessResult,
        request: BackendRequest,
    ): BackendResult? = null
}
