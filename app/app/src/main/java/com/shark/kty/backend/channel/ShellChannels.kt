package com.shark.kty.backend.channel

import android.content.Context

object ShellChannels {
    private val channels: List<ShellChannel> = listOf(
        StellarShellChannel(),
        ShizukuShellChannel(),
    )

    fun current(): ShellChannel? = channels.firstOrNull { it.isAvailable() }

    fun all(): List<ShellChannel> = channels

    fun granted(): Boolean = current()?.isGranted() == true

    fun request(code: Int) {
        current()?.requestPermission(code)
    }

    fun openManager(context: Context): Boolean =
        current()?.openManager(context) ?: channels.any { it.openManager(context) }

    fun newProcess(
        argv: List<String>,
        env: Map<String, String>,
        cwd: String? = null,
    ): ChannelProcess {
        val channel = current() ?: error("no external shell channel (Stellar/Shizuku)")
        if (!channel.isGranted()) error("${channel.id} is not authorized")
        return channel.newProcess(argv, env, cwd)
    }
}
