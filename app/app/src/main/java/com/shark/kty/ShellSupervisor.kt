package com.shark.kty

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Boot-time keeper for the embedded shell server: re-enables wireless
 * debugging itself (the grant persists), then connects and starts the server
 * with bounded retries so a slow mDNS/adbd bring-up does not lose the boot.
 */
object ShellSupervisor {
    private val lock = Mutex()

    const val AUTO_CHANNEL = "auto_jailbreak"
    private const val NOTIF_ID = 98260
    private var lastUpdated = 0L

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(AUTO_CHANNEL, "开机自动越狱", NotificationManager.IMPORTANCE_LOW)
                .apply {
                    description = "开机后自动连接特权服务并执行越狱，显示实时进度"
                    setShowBadge(false)
                }
        )
        manager.deleteNotificationChannel("shark_shell")
    }

    fun updateNotification(context: Context, text: String) {
        val now = System.currentTimeMillis()
        if (now - lastUpdated < 1200) return
        lastUpdated = now
        createChannel(context)
        val auto = context.getSharedPreferences("pyb110", Context.MODE_PRIVATE)
            .getBoolean("auto_jailbreak", false)
        val intent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, AUTO_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (auto) "Shark 自动越狱" else "Shark Shell")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(intent)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(NOTIF_ID, notification)
    }

    fun clearNotification(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }

    /**
     * Ensure the app talks to its own server.  Returns true when a binder is
     * available (either it was already running or we just started it).
     */
    suspend fun ensureServer(
        context: Context,
        progress: suspend (String) -> Unit = {}
    ): Boolean = lock.withLock {
        ensureServerLocked(context, progress, quick = false)
    }

    /**
     * One bounded attempt for user-triggered activation: never queue behind a
     * boot-flow attempt, and give up fast so the pairing UI can take over.
     */
    suspend fun ensureServerQuick(
        context: Context,
        progress: suspend (String) -> Unit = {}
    ): Boolean {
        if (!lock.tryLock()) return false
        try {
            return ensureServerLocked(context, progress, quick = true)
        } finally {
            lock.unlock()
        }
    }

    private suspend fun ensureServerLocked(
        context: Context,
        progress: suspend (String) -> Unit,
        quick: Boolean
    ): Boolean {
        Diag.log(context, "ensureServer pick=${PrivService.pick()}")
        if (PrivService.pick() != null) return true

        val localNet = SharkShellActivator.hasLocalNetwork(context)
        val paired = SharkShellActivator.hasPairedKey()
        val wifi = SharkShellActivator.wirelessDebuggingEnabled(context)
        val writeSecure = SharkShellActivator.hasWriteSecure(context)
        Diag.log(context, "preflight localNet=$localNet paired=$paired wifi=$wifi writeSecure=$writeSecure")
        if (!localNet) {
            progress("缺少本地网络权限")
            return false
        }
        if (!paired) {
            progress("尚未完成无线配对")
            return false
        }
        if (!wifi && !writeSecure) {
            progress("无线调试未开启且无 WRITE_SECURE_SETTINGS")
            return false
        }

        val delays = if (quick) longArrayOf(0)
        else longArrayOf(0, 3_000, 6_000, 10_000, 20_000, 40_000)
        for ((index, wait) in delays.withIndex()) {
            if (PrivService.pick() != null) {
                progress("Shark Shell 已连接")
                return true
            }
            if (wait > 0) delay(wait)
            progress("连接无线调试（第 ${index + 1} 次）…")
            SharkShellActivator.enableWirelessDebugging(context)

            val port = SharkShellActivator.discoverConnectPort(
                context, if (quick) 6_000 else 30_000
            )
            Diag.log(context, "attempt=$index port=$port")
            if (port <= 0) continue

            val connected = SharkShellActivator.connectAndStart(context, port)
            Diag.log(context, "attempt=$index connect=$connected pick=${PrivService.pick()}")
            if (connected) {
                /* The server needs a moment to start and deliver its binder;
                 * keep asking it to re-deliver while we wait. */
                repeat(if (quick) 20 else 40) {
                    delay(500)
                    if (PrivService.pick() != null) {
                        context.getSharedPreferences("pyb110", Context.MODE_PRIVATE)
                            .edit().putBoolean("shell_enabled", true).apply()
                        progress("Shark Shell 已连接")
                        return true
                    }
                    SharkShell.requestBinder(context)
                }
            }
        }

        Diag.log(context, "ensureServer failed")
        return false
    }

}
