package com.shark.kty.backend.runner

data class ProcessResult(
    val exitCode: Int?,
    val lines: List<String>,
    val timedOut: Boolean = false,
    val cancelled: Boolean = false,
    val durationMs: Long = 0L,
    val error: String? = null,
)
