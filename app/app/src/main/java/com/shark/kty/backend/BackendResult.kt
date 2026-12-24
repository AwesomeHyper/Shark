package com.shark.kty.backend

import com.shark.kty.backend.verify.VerifyResult

data class BackendResult(
    val success: Boolean,
    val errorCode: String,
    val message: String,
    val exitCode: Int? = null,
    val verify: VerifyResult? = null,
    val backendId: String,
    val profileId: String,
    val managerId: String? = null,
    val durationMs: Long = 0L,
)

object BackendError {
    const val BACKEND_NOT_VERIFIED = "BACKEND_NOT_VERIFIED"
    const val BACKEND_NOT_FOUND = "BACKEND_NOT_FOUND"
    const val PROFILE_NOT_FOUND = "PROFILE_NOT_FOUND"
    const val CONTEXT_UNAVAILABLE = "CONTEXT_UNAVAILABLE"
    const val SHELL_CHANNEL_UNAVAILABLE = "SHELL_CHANNEL_UNAVAILABLE"
    const val SHELL_PERMISSION_REQUIRED = "SHELL_PERMISSION_REQUIRED"
    const val SHELL_PERMISSION_DENIED = "SHELL_PERMISSION_DENIED"
    const val MANAGER_MISSING = "MANAGER_MISSING"
    const val MANAGER_MISMATCH = "MANAGER_MISMATCH"
    const val MANAGER_LATE_LOAD_UNAVAILABLE = "MANAGER_LATE_LOAD_UNAVAILABLE"
    const val KERNEL_UNSUPPORTED = "KERNEL_UNSUPPORTED"
    const val ENTRY_MISSING = "ENTRY_MISSING"
    const val TIMEOUT = "TIMEOUT"
    const val CANCELLED = "CANCELLED"
    const val ROOT_UNVERIFIED = "ROOT_UNVERIFIED"
    const val RUNNING = "RUNNING"
    const val UNKNOWN = "UNKNOWN"
}
