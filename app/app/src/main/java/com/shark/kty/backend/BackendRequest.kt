package com.shark.kty.backend

import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.manager.ManagerSpec
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendProfile
import com.shark.kty.backend.model.DeviceContext
import java.io.File

data class BackendOptions(
    val antiRootGuard: Boolean = true,
    val unloadGuard: Boolean = true,
    val susfsSupport: Boolean = false,
    val vfsSupport: Boolean = false,
    val chaseRetry: Boolean = true,
)

data class BackendRequest(
    val backend: BackendDescriptor,
    val profile: BackendProfile,
    val device: DeviceContext,
    val manager: ManagerSpec? = null,
    val shellChannel: ShellChannel? = null,
    val dataDir: File,
    val nativeDir: File,
    val appFilesDir: File,
    val options: BackendOptions = BackendOptions(),
)
