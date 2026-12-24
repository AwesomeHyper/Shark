package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.runner.CommandSpec

class Cve202697935Adapter(descriptor: BackendDescriptor) : LegacyBackendAdapter(descriptor) {
    override suspend fun buildCommand(request: BackendRequest): CommandSpec =
        buildLegacy(
            request = request,
            extraEnv = mapOf(
                "SHARK_BACKEND_ENTRY_ELF" to "libshark_backend_cve_2026_97935.so",
            ),
            includePyb110 = false,
        )
}
