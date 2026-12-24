package com.shark.kty.backend.model

import com.shark.kty.backend.manager.ManagerPolicy
import com.shark.kty.backend.verify.VerifySpec

sealed interface FieldMatcher {
    fun matches(value: String): Boolean

    data class Exact(val values: Set<String>, val ignoreCase: Boolean = false) : FieldMatcher {
        override fun matches(value: String): Boolean = if (ignoreCase) {
            values.any { it.equals(value, ignoreCase = true) }
        } else {
            value in values
        }
    }

    data class RegexMatcher(val regex: Regex) : FieldMatcher {
        override fun matches(value: String): Boolean = regex.containsMatchIn(value)
    }
}

data class MatchSpec(val fields: Map<String, FieldMatcher>) {
    fun score(device: DeviceContext): Int? {
        if (fields.isEmpty()) return null
        var score = 0
        for ((key, matcher) in fields) {
            val value = when (key) {
                "kernelRelease" -> device.kernelRelease
                "kernelSeries" -> device.kernelSeries
                "arch" -> device.arch
                "sdk" -> device.sdk.toString()
                "manufacturer" -> device.manufacturer
                "brand" -> device.brand
                "model" -> device.model
                "fingerprint" -> device.fingerprint
                else -> return null
            }
            if (!matcher.matches(value)) return null
            score += when (key) {
                "kernelRelease" -> if (matcher is FieldMatcher.RegexMatcher) 150 else 300
                "kernelSeries" -> if (matcher is FieldMatcher.RegexMatcher) 80 else 100
                "manufacturer", "brand", "model" -> 20
                else -> 10
            }
        }
        return score
    }
}

data class BackendProfile(
    val id: String,
    val context: ExecutionContext,
    val match: MatchSpec,
    val args: List<String> = emptyList(),
    val env: Map<String, String> = emptyMap(),
    val managerPolicy: ManagerPolicy? = null,
    val loadPolicy: String? = null,
    val verify: VerifySpec,
    val timeoutMs: Long = 180_000L,
    val entry: String? = null,
    val notes: String? = null,
    val capabilities: Set<String> = emptySet(),
)

data class BackendDescriptor(
    val schema: Int,
    val id: BackendId,
    val displayName: String,
    val status: BackendStatus,
    val entry: String,
    val adapter: String?,
    val profiles: List<BackendProfile>,
    val source: String? = null,
    val license: String? = null,
)

data class BackendProfileMatch(
    val backend: BackendDescriptor,
    val profile: BackendProfile,
    val score: Int,
) {
    /** Full label for logs and history. */
    val label: String get() = "${backend.displayName} · ${profile.id}"

    /** Compact label for the home dropdown; keeps the backend and the build tag. */
    val displayLabel: String get() = "${backend.displayName.removePrefix("CVE-")} · ${shortProfileName(profile.id)}"

    private fun shortProfileName(id: String): String {
        val parts = id.split('_')
        if (parts.size >= 3 && parts[0] == "k6") {
            /* Keep the build tag and, only for duplicate numeric build IDs,
             * the second numeric suffix.  Chain suffixes such as _p3 /
             * _real_cred stay in the full label for logs. */
            val tag = parts.getOrNull(3) ?: return "6.${parts[1]}.${parts[2]}"
            val extra = parts.getOrNull(4)
            if (extra != null && extra.all { it.isDigit() }) return "$tag $extra"
            return tag
        }
        return id
    }
}
