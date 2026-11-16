package com.shark.kty

import android.content.Context

/**
 * One-time root bootstrap on the first successful jailbreak: grant
 * WRITE_SECURE_SETTINGS (persists across reboots) and enable the accessibility
 * boot trigger once. Later boots leave the toggle alone, so a manual choice by
 * the user is respected.
 */
object Bootstrap {
    fun ensurePrivileges(context: Context, log: (String) -> Unit): Boolean {
        if (BootFlow.bootstrapDone(context)) return true
        if (!SharkShellActivator.hasWriteSecure(context)) {
            if (PrivService.pick() == null) return false

            val candidates = listOf(
                "/data/adb/ksu/bin/su",
                "/data/adb/ksud/bin/su",
                "/system/xbin/su",
                "/system/bin/su",
                "su"
            )
            for (su in candidates) {
                val p = runCatching {
                    PrivService.newProcess(
                        arrayOf(
                            "sh", "-c",
                            "$su -c 'pm grant ${context.packageName} " +
                                "android.permission.WRITE_SECURE_SETTINGS' 2>&1"
                        ),
                        arrayOf(
                            "PATH=/system/bin:/system/xbin:/data/adb/ksu/bin",
                            "HOME=/"
                        ),
                        "/"
                    )
                }.getOrNull() ?: continue
                val out = runCatching {
                    p.getInputStream().bufferedReader().readText()
                }.getOrDefault("")
                p.waitFor()
                if (out.isNotBlank()) {
                    log("bootstrap($su): ${out.trim().take(160)}")
                }
                if (SharkShellActivator.hasWriteSecure(context)) {
                    log("bootstrap: WRITE_SECURE_SETTINGS granted")
                    break
                }
            }
            if (!SharkShellActivator.hasWriteSecure(context)) {
                log("bootstrap: root grant failed")
                return false
            }
        }
        val enabled = AccessibilityEnabler.enable(context)
        log("bootstrap: accessibility=$enabled")
        if (enabled) BootFlow.markBootstrapDone(context)
        return true
    }
}
