package com.shark.kty.backend.manager

import com.shark.kty.backend.legacy.LegacyManagerEnv
import com.shark.kty.backend.model.BackendId

/**
 * Public manager-side seam. The only place allowed to spell legacy manager
 * variable names is [LegacyManagerEnv] under backend/legacy.
 */
object ManagerLegacyEnvMapper {
    fun map(backendId: BackendId, manager: ManagerSpec?): Map<String, String> =
        if (manager == null) emptyMap() else LegacyManagerEnv.map(backendId.value, manager)
}
