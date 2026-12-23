package com.shark.kty.backend.legacy

import com.shark.kty.backend.manager.ManagerSpec

/**
 * Transitional compatibility layer for old payloads. New code must consume
 * SHARK_MANAGER_* / ManagerSpec instead. Remove per-backend entries once the
 * payload is rebuilt against the new contract.
 */
object LegacyManagerEnv {
    fun map(backendId: String, manager: ManagerSpec): Map<String, String> {
        val env = mutableMapOf<String, String>()
        when (backendId) {
            "cve_2026_98260" -> {
                env["PYB110_MANAGER"] = manager.legacyToken ?: manager.packageName
                manager.ksudPath?.let { env["PYB110_KSUD"] = it }
                manager.kmi?.let { env["PYB110_KMI"] = it }
            }
            "cve_2026_99491" -> {
                env["PYB110_MANAGER"] = manager.legacyToken ?: manager.packageName
                env["CVE99491_KSU_MANAGER"] = manager.packageName
                env["PYB110_MANAGER_PKG"] = manager.packageName
                manager.ksudPath?.let {
                    env["CVE99491_KSU_LIB"] = it
                    env["PYB110_KSUD"] = it
                }
                manager.kmi?.let { env["PYB110_KMI"] = it }
            }
            "cve_2026_99490" -> {
                env["CHAIN_MANAGER"] = manager.packageName
                manager.ksudPath?.let { env["CHAIN_KSUD"] = it }
                manager.kmi?.let { env["CHAIN_KMI"] = it }
            }
            "cve_2026_143204" -> {
                env["KSU_PACKAGE"] = manager.packageName
            }
            "cve_2026_143466", "cve_2026_97935" -> {
                env["UAR_MANAGER"] = manager.packageName
            }
        }
        return env
    }
}
