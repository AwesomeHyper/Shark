package com.shark.kty.backend.catalog

import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.BackendStatus
import com.shark.kty.backend.model.DeviceContext

class BackendRegistry(descriptors: List<BackendDescriptor>) {
    private val descriptors: List<BackendDescriptor> =
        descriptors.filter { it.status == BackendStatus.VERIFIED }

    fun all(): List<BackendDescriptor> = descriptors

    fun find(backendId: BackendId, profileId: String): BackendProfileMatch? {
        val descriptor = descriptors.firstOrNull { it.id == backendId } ?: return null
        val profile = descriptor.profiles.firstOrNull { it.id == profileId } ?: return null
        return BackendProfileMatch(descriptor, profile, 0)
    }

    fun match(device: DeviceContext): List<BackendProfileMatch> {
        val matches = mutableListOf<BackendProfileMatch>()
        for (descriptor in descriptors) {
            for (profile in descriptor.profiles) {
                val score = profile.match.score(device) ?: continue
                matches += BackendProfileMatch(descriptor, profile, score)
            }
        }
        return matches.sortedWith(
            compareByDescending<BackendProfileMatch> { it.score }
                .thenBy { it.backend.id.value }
                .thenBy { it.profile.id }
        )
    }
}
