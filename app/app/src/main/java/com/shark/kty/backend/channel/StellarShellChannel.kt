package com.shark.kty.backend.channel

import android.content.Context
import roro.stellar.Stellar
import roro.stellar.StellarHelper

class StellarShellChannel : ShellChannel {
    override val id: String = "shell.stellar"
    override val label: String = "Stellar"

    override fun isAvailable(): Boolean =
        runCatching { Stellar.pingBinder() }.getOrDefault(false)

    override fun isGranted(): Boolean =
        runCatching { Stellar.checkSelfPermission("stellar") }.getOrDefault(false)

    override fun requestPermission(code: Int) {
        runCatching { Stellar.requestPermission("stellar", code) }
    }

    override fun openManager(context: Context): Boolean =
        runCatching { StellarHelper.openManager(context) }.getOrDefault(false)

    override fun newProcess(
        argv: List<String>,
        env: Map<String, String>,
        cwd: String?,
    ): ChannelProcess {
        val process = Stellar.newProcess(
            argv.toTypedArray(),
            env.map { (k, v) -> "$k=$v" }.toTypedArray(),
            cwd,
        )
        return ProcessChannelProcess(process)
    }
}
