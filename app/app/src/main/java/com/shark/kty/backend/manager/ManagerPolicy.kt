package com.shark.kty.backend.manager

data class ManagerPolicy(
    val required: Boolean = true,
    val supported: List<String> = emptyList(),
    val default: String? = null,
)
