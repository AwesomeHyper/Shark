package com.shark.kty.backend.verify

data class VerifySpec(
    val type: String,
    val manager: String? = null,
    val marker: String? = null,
    val command: List<String>? = null,
    val requireUid0: Boolean = false,
    val timeoutMs: Long = 20_000L,
)
