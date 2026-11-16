package com.shark.kty

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import roro.stellar.manager.adb.AdbClient
import roro.stellar.manager.adb.AdbKey
import roro.stellar.manager.adb.AdbMdns
import roro.stellar.manager.adb.AdbPairingClient
import java.io.File
import kotlin.coroutines.resume

/**
 * Drives the whole activation: enable wireless debugging, pair once, connect
 * over the loopback adb port and start the embedded shell server.
 */
object SharkShellActivator {
    private const val PREFS = "shark_shell"
    private const val KEY_NAME = "shark"

    fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasWriteSecure(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

    fun hasPairedKey(): Boolean =
        roro.stellar.manager.StellarSettings.getPreferences().contains("adbkey")

    fun wirelessDebuggingEnabled(context: Context): Boolean =
        runCatching {
            Settings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0) == 1
        }.getOrDefault(false)

    fun hasLocalNetwork(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, roro.stellar.manager.compat.LocalNetwork.PERMISSION
        ) == PackageManager.PERMISSION_GRANTED

    /** The toggle is just Settings.Global; needs WRITE_SECURE_SETTINGS. */
    fun enableWirelessDebugging(context: Context): Boolean {
        if (!hasWriteSecure(context)) return false
        return runCatching {
            Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", 1)
            true
        }.getOrDefault(false)
    }

    fun disableWirelessDebugging(context: Context) {
        if (!hasWriteSecure(context)) return
        runCatching {
            Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", 0)
        }
    }

    /** Discover the pairing (or connect) port through mDNS on the main thread. */
    suspend fun discoverPort(
        context: Context,
        serviceType: String,
        timeoutMs: Long = 30_000
    ): Int = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            var mdns: AdbMdns? = null
            val resumed = java.util.concurrent.atomic.AtomicBoolean(false)

            fun finish(port: Int) {
                if (!resumed.compareAndSet(false, true)) return
                mdns?.stop()
                mdns?.destroy()
                if (cont.isActive) cont.resume(port)
            }

            mdns = AdbMdns(context.applicationContext, serviceType,
                Observer { port ->
                    if (port > 0) finish(port)
                }).apply { start() }

            cont.invokeOnCancellation {
                mdns?.stop()
                mdns?.destroy()
            }
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                { finish(-1) }, timeoutMs
            )
        }
    }

    /** One-time pairing with the code from the system dialog. */
    suspend fun pair(context: Context, port: Int, code: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val key = adbKey(context)
                AdbPairingClient("127.0.0.1", port, code, key).use { it.start() }
            } catch (t: Throwable) {
                android.util.Log.e("SharkShell", "pair failed: $port", t)
                false
            }
        }

    /** Same store the ported pairing service wrote the paired key into. */
    fun adbKey(context: Context): AdbKey = AdbKey(
        roro.stellar.manager.adb.PreferenceAdbKeyStore(
            roro.stellar.manager.StellarSettings.getPreferences()
        ),
        KEY_NAME
    )

    /**
     * Connect with the stored key, grant the secure-settings permission (so
     * boot can re-enable wireless debugging) and start the server script.
     */
    suspend fun connectAndStart(context: Context, port: Int): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val key = adbKey(context)
                AdbClient("127.0.0.1", port, key).use { client ->
                    client.connect()
                    android.util.Log.i("SharkShell", "adb connected on $port")
                    Diag.log(context, "adb connected on $port")
                    /* Stellar's own start path: the native starter resolves
                     * the APK, replaces a stale server and daemonizes. */
                    client.shellCommand(roro.stellar.manager.Starter.userCommand) { out ->
                        android.util.Log.i("SharkShell", "starter: " + String(out).trim())
                    }
                    Diag.log(context, "starter command returned")
                }
                context.getSharedPreferences("pyb110", Context.MODE_PRIVATE)
                    .edit().putBoolean("shell_enabled", true).apply()
                true
            } catch (t: Throwable) {
                android.util.Log.e("SharkShell", "connectAndStart failed: $port", t)
                false
            }
        }

    suspend fun discoverPairingPort(context: Context): Int =
        discoverPort(context, AdbMdns.TLS_PAIRING)

    suspend fun discoverConnectPort(context: Context, timeoutMs: Long = 30_000): Int =
        discoverPort(context, AdbMdns.TLS_CONNECT, timeoutMs)
}
