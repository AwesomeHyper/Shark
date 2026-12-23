package com.shark.kty.backend.manager

import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.model.DeviceContext

interface RootManagerAdapter {
    val family: ManagerFamily
    suspend fun resolve(
        profile: ManagerProfile,
        device: DeviceContext,
        channel: ShellChannel?,
    ): ManagerSpec?
}
