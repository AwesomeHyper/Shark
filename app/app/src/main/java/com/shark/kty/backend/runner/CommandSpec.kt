package com.shark.kty.backend.runner

import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.ExecutionContext

data class CommandSpec(
    val backendId: BackendId,
    val profileId: String,
    val context: ExecutionContext,
    val argv: List<String>,
    val env: Map<String, String>,
    val cwd: String? = null,
    val timeoutMs: Long = 180_000L,
    val resultFile: String? = null,
    val expectedExitCodes: Set<Int> = setOf(0),
)
