package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.BackendResult
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.DeviceContext
import com.shark.kty.backend.runner.CommandSpec
import com.shark.kty.backend.runner.ProcessResult

interface BackendAdapter {
    val id: BackendId
    fun match(context: DeviceContext): List<BackendProfileMatch>
    suspend fun buildCommand(request: BackendRequest): CommandSpec
    suspend fun verifyResult(result: ProcessResult, request: BackendRequest): BackendResult?
}
