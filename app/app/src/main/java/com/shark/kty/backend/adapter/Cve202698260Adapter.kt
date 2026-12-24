package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.runner.CommandSpec

class Cve202698260Adapter(descriptor: BackendDescriptor) : LegacyBackendAdapter(descriptor) {
    override suspend fun buildCommand(request: BackendRequest): CommandSpec =
        buildLegacy(request)
}
