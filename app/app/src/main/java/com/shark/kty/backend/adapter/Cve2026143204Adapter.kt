package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.runner.CommandSpec

class Cve2026143204Adapter(descriptor: BackendDescriptor) : LegacyBackendAdapter(descriptor) {
    override suspend fun buildCommand(request: BackendRequest): CommandSpec =
        buildLegacy(
            request = request,
            extraEnv = mapOf("UAR_UNLOAD_GUARD" to if (request.options.unloadGuard) "1" else "0"),
            includePyb110 = false,
        )
}
