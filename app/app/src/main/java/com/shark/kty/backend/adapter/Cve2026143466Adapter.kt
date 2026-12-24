package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.runner.CommandSpec

class Cve2026143466Adapter(descriptor: BackendDescriptor) : LegacyBackendAdapter(descriptor) {
    override suspend fun buildCommand(request: BackendRequest): CommandSpec =
        buildLegacy(
            request = request,
            extraEnv = mapOf(
                "VMTRIG" to "1",
                "SHARK_BACKEND_ENTRY_ELF" to "libshark_backend_cve_2026_143466.so",
            ),
            includePyb110 = false,
        )
}
