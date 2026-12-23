package com.shark.kty.backend.manager

import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.model.DeviceContext

fun interface InstalledManagerProbe {
    suspend fun isInstalled(profile: ManagerProfile): Boolean
}

class ManagerResolver(
    private val profiles: List<ManagerProfile>,
    private val adapters: Map<ManagerFamily, RootManagerAdapter>,
    private val installedProbe: InstalledManagerProbe,
) {
    suspend fun resolve(
        policy: ManagerPolicy?,
        preferred: String?,
        device: DeviceContext,
        loadPolicy: String?,
        channel: ShellChannel?,
    ): ManagerResolution {
        if (policy == null) {
            return if (loadPolicy == null) {
                ManagerResolution.Failed("MANAGER_MISSING", "backend profile has no managerPolicy")
            } else {
                ManagerResolution.Failed(
                    "MANAGER_LATE_LOAD_UNAVAILABLE",
                    "loadPolicy=$loadPolicy requires an explicit managerPolicy",
                )
            }
        }
        if (!policy.required && loadPolicy == null) {
            return ManagerResolution.Failed("MANAGER_MISSING", "manager policy is optional")
        }
        val supportedIds = policy.supported.ifEmpty { profiles.map { it.id.value } }
        val supported = supportedIds.mapNotNull { id -> profiles.firstOrNull { it.id.value == id } }
        val installedSupported = supported.filter { installedProbe.isInstalled(it) }
        if (installedSupported.isEmpty()) {
            val anyInstalled = profiles.any { installedProbe.isInstalled(it) }
            return ManagerResolution.Failed(
                if (anyInstalled) "MANAGER_MISMATCH" else "MANAGER_MISSING",
                if (anyInstalled) {
                    "installed managers do not satisfy ${policy.supported.joinToString()}"
                } else {
                    "no supported manager is installed"
                },
            )
        }
        val chosen = preferred?.let { id -> installedSupported.firstOrNull { it.id.value == id } }
            ?: policy.default?.let { id -> installedSupported.firstOrNull { it.id.value == id } }
            ?: installedSupported.first()
        val adapter = adapters[chosen.family]
            ?: return ManagerResolution.Failed("MANAGER_MISSING", "no adapter for ${chosen.family.id}")
        val spec = adapter.resolve(chosen, device, channel)
            ?: return ManagerResolution.Failed("MANAGER_MISSING", "manager ${chosen.id.value} is not resolvable")

        val lateLoadDeclared = loadPolicy == "ksu_late_load"
        val legacyPreboundDeclared = loadPolicy == "legacy_prebound"
        if (device.isVivoIqoo && !lateLoadDeclared && !legacyPreboundDeclared) {
            return ManagerResolution.Failed(
                "MANAGER_LATE_LOAD_UNAVAILABLE",
                "vivo/iQOO profile must declare loadPolicy=ksu_late_load or legacy_prebound",
            )
        }
        if (lateLoadDeclared && !spec.has(ManagerCapability.KSU_LATE_LOAD)) {
            return ManagerResolution.Failed(
                "MANAGER_LATE_LOAD_UNAVAILABLE",
                "manager ${spec.id.value} does not expose ksu.late_load",
            )
        }
        return ManagerResolution.Resolved(spec)
    }
}
