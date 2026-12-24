package com.shark.kty.backend.model

enum class BackendStatus {
    RESEARCH,
    CANDIDATE,
    VERIFIED,
    DEPRECATED;

    companion object {
        fun parse(raw: String): BackendStatus? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}
