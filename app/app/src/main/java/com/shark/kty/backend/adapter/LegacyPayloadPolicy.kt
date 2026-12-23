package com.shark.kty.backend.adapter

import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.DeviceContext

/**
 * Transitional feature policy for the existing native payloads. It only
 * decides old PYB110_* feature flags; kernel/device matching lives in
 * backend.json profiles.
 */
object LegacyPayloadPolicy {
    private val PLANT_CORE_61821 = setOf(
        "6.18.21-android17-5-g284297031c53-abogki555938958-4k",
        "6.18.21-android17-5-g284297031c53-abogki553682993-4k",
        "6.18.21-android17-5-g3977fbeb3462-abogki563184321-4k",
        "6.18.21-android17-5-gcea11336439a-abogki554936751-4k",
        "6.18.21-android17-5-g1d099fcb35e0-abogki540753930-4k",
        "6.18.21-android17-5-g805aa6adea19-abogki576585092-4k",
        "6.18.21-android17-5-g805aa6adea19-abogki565292102-4k",
    )

    fun isGateKernel(release: String): Boolean =
        release == "6.6.127-android15-8-gd489d4ad2a70-abogki567717946-4k" ||
            release == "6.18.21-android17-5-g3977fbeb3462-abogki563184321-4k" ||
            release == "6.18.21-android17-5-gcea11336439a-abogki554936751-4k" ||
            release == "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k" ||
            (release.startsWith("6.12.58-") && listOf(
                "gdd6fd5c98918",
                "g690108013dcc",
                "g7dd0640b94c9",
                "gc3e244f20fca",
            ).any { release.contains(it) })

    fun supportsSusfs(backendId: BackendId, release: String): Boolean =
        backendId.value == "cve_2026_98260" &&
            !isGateKernel(release) &&
            !release.startsWith("6.6.")

    fun supportsVfs(backendId: BackendId, release: String): Boolean =
        release.startsWith("6.18.21") &&
            (backendId.value == "cve_2026_98260" || backendId.value == "cve_2026_99491")

    fun supportsChaseRetry(backendId: BackendId, release: String): Boolean {
        if (backendId.value != "cve_2026_98260") return false
        if (!release.startsWith("6.18.21")) return true
        return release in PLANT_CORE_61821
    }

    fun defaultChaseRetry(backendId: BackendId, release: String, device: DeviceContext): Boolean =
        device.isVivoIqoo ||
            release.startsWith("6.12.23-") ||
            release.startsWith("6.6.127-") ||
            (backendId.value == "cve_2026_98260" && release.startsWith("6.18.21") && release in PLANT_CORE_61821)
}
