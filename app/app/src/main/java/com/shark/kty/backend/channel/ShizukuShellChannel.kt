package com.shark.kty.backend.channel

import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.io.OutputStream

class ShizukuShellChannel : ShellChannel {
    override val id: String = "shell.shizuku"
    override val label: String = "Shizuku"

    override fun isAvailable(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    override fun isGranted(): Boolean = runCatching {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    override fun requestPermission(code: Int) {
        runCatching { Shizuku.requestPermission(code) }
    }

    override fun openManager(context: Context): Boolean {
        val intent = context.packageManager
            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override fun newProcess(
        argv: List<String>,
        env: Map<String, String>,
        cwd: String?,
    ): ChannelProcess {
        val binder = Shizuku.getBinder() ?: error("Shizuku binder null")
        val service = IShizukuService.Stub.asInterface(binder) ?: error("Shizuku service null")
        val process = service.newProcess(
            argv.toTypedArray(),
            env.map { (k, v) -> "$k=$v" }.toTypedArray(),
            cwd,
        )
        return object : ChannelProcess {
            override val stdout: InputStream =
                ParcelFileDescriptor.AutoCloseInputStream(process.getInputStream())
            override val stderr: InputStream =
                ParcelFileDescriptor.AutoCloseInputStream(process.getErrorStream())
            override val stdin: OutputStream =
                ParcelFileDescriptor.AutoCloseOutputStream(process.getOutputStream())

            override fun waitFor(): Int = process.waitFor()

            override fun destroy() {
                runCatching { process.javaClass.getMethod("destroy").invoke(process) }
            }
        }
    }
}
