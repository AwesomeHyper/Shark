package com.shark.kty

import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import roro.stellar.Stellar
import roro.stellar.StellarHelper
import java.io.InputStream
import java.io.OutputStream

enum class PrivBackend(val label: String) {
    SELF("Shark Shell"),
    STELLAR("Stellar"),
    SHIZUKU("Shizuku")
}

class PrivProcess(
    private val inS: InputStream,
    private val outS: OutputStream,
    private val errS: InputStream,
    private val waiter: () -> Int
) {
    fun getInputStream(): InputStream = inS
    fun getOutputStream(): OutputStream = outS
    fun getErrorStream(): InputStream = errS
    fun waitFor(): Int = waiter()
}

object PrivService {
    /* ShellBinder answers this transaction with a magic value so the app can
     * tell our embedded server apart from a real Shizuku instance. */
    private const val TRANSACTION_PROBE = 0x5348
    private const val PROBE_MAGIC = 0x53484B

    private fun isSelfBinder(binder: android.os.IBinder?): Boolean {
        if (binder == null) return false
        return runCatching {
            val data = android.os.Parcel.obtain()
            val reply = android.os.Parcel.obtain()
            try {
                binder.transact(TRANSACTION_PROBE, data, reply, 0)
                reply.readInt() == PROBE_MAGIC
            } finally {
                data.recycle()
                reply.recycle()
            }
        }.getOrDefault(false)
    }

    fun pick(): PrivBackend? {
        if (BuildConfig.LITE) {
            if (runCatching { Stellar.pingBinder() }.getOrDefault(false)) {
                return PrivBackend.STELLAR
            }
            if (runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
                return PrivBackend.SHIZUKU
            }
            return null
        }
        val binder = runCatching { Shizuku.getBinder() }.getOrNull() ?: return null
        if (isSelfBinder(binder)) return PrivBackend.SELF
        /* Another Shizuku-compatible server (e.g. Stellar) broadcasts its binder
         * into every provider-holding app; while it is alive our own provider
         * ignores re-delivery, so evict it and let our server send again. */
        runCatching { Shizuku.onBinderReceived(null, null) }
        return null
    }

    fun granted(): Boolean = when (pick()) {
        PrivBackend.STELLAR -> runCatching {
            Stellar.checkSelfPermission("stellar")
        }.getOrDefault(false)
        PrivBackend.SHIZUKU -> runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        PrivBackend.SELF -> true
        null -> false
    }

    fun request(code: Int) {
        when (pick()) {
            PrivBackend.STELLAR -> runCatching { Stellar.requestPermission("stellar", code) }
            PrivBackend.SHIZUKU -> runCatching { Shizuku.requestPermission(code) }
            else -> Unit
        }
    }

    fun openManager(context: Context) {
        if (runCatching { StellarHelper.openManager(context) }.getOrDefault(false)) return
        val intent = context.packageManager
            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) {
            runCatching { context.startActivity(intent) }
        }
    }

    fun newProcess(cmd: Array<String>, env: Array<String>?, dir: String?): PrivProcess =
        when (pick()) {
            PrivBackend.STELLAR -> {
                @Suppress("UNCHECKED_CAST")
                val p = Stellar.newProcess(cmd as Array<String?>, env as Array<String?>?, dir)
                PrivProcess(p.getInputStream(), p.getOutputStream(), p.getErrorStream()) { p.waitFor() }
            }
            PrivBackend.SHIZUKU, PrivBackend.SELF -> {
                val binder = Shizuku.getBinder() ?: error("Shizuku binder null")
                val svc = IShizukuService.Stub.asInterface(binder)
                    ?: error("Shizuku service null")
                val p = svc.newProcess(cmd, env, dir)
                PrivProcess(
                    ParcelFileDescriptor.AutoCloseInputStream(p.getInputStream()),
                    ParcelFileDescriptor.AutoCloseOutputStream(p.getOutputStream()),
                    ParcelFileDescriptor.AutoCloseInputStream(p.getErrorStream())
                ) { p.waitFor() }
            }
            null -> error("no privileged backend (Stellar/Shizuku)")
        }
}
