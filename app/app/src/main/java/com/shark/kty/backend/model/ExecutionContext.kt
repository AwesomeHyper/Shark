package com.shark.kty.backend.model

enum class ExecutionContext(val id: String) {
    APP("app"),
    SHELL("shell");

    companion object {
        fun parse(raw: String): ExecutionContext? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
    }
}
