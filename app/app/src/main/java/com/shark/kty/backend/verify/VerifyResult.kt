package com.shark.kty.backend.verify

data class VerifyResult(
    val ok: Boolean,
    val code: String,
    val detail: String,
)
