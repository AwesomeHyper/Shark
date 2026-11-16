package com.shark.kty

import android.content.Context
import java.io.File

/** Tiny on-disk trace for the boot path (logcat is often filtered on OEMs). */
object Diag {
    private const val FILE = "shark_boot.log"

    @Synchronized
    fun log(context: Context, msg: String) {
        runCatching {
            val file = File(SharkShell.filesDir(context), FILE)
            if (file.length() > 256 * 1024) file.writeText("")
            file.appendText(
                "${System.currentTimeMillis()} " +
                    "up=${android.os.SystemClock.elapsedRealtime() / 1000}s " +
                    "${Thread.currentThread().name} $msg\n"
            )
        }
    }
}
