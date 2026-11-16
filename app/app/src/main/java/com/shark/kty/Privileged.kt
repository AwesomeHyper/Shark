package com.shark.kty

import android.os.ParcelFileDescriptor
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.io.OutputStream

enum class PrivBackend(val label: String) {
    SELF("Shark Shell")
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
        val binder = runCatching { Shizuku.getBinder() }.getOrNull() ?: return null
        if (isSelfBinder(binder)) return PrivBackend.SELF
        /* Another Shizuku-compatible server (e.g. Stellar) broadcasts its binder
         * into every provider-holding app; while it is alive our own provider
         * ignores re-delivery, so evict it and let our server send again. */
        runCatching { Shizuku.onBinderReceived(null, null) }
        return null
    }

    fun granted(): Boolean = pick() != null

    fun request(code: Int) = Unit

    fun newProcess(cmd: Array<String>, env: Array<String>?, dir: String?): PrivProcess {
        val binder = Shizuku.getBinder() ?: error("Shark shell binder null")
        val svc = IShizukuService.Stub.asInterface(binder) ?: error("Shark shell service null")
        val p = svc.newProcess(cmd, env, dir)
        return PrivProcess(
            ParcelFileDescriptor.AutoCloseInputStream(p.getInputStream()),
            ParcelFileDescriptor.AutoCloseOutputStream(p.getOutputStream()),
            ParcelFileDescriptor.AutoCloseInputStream(p.getErrorStream())
        ) { p.waitFor() }
    }
}
