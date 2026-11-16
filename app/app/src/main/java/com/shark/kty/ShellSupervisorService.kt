package com.shark.kty

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Boot keeper: connect the embedded shell, then run the jailbreak if due. */
class ShellSupervisorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var notified = false
    private var wake: android.os.PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Diag.log(this, "keeper start")
        ShellSupervisor.createChannel(this)
        wake = getSystemService(android.os.PowerManager::class.java)
            .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "shark:shell-keeper")
            .apply { acquire(10 * 60 * 1000L) }
        val auto = getSharedPreferences("pyb110", MODE_PRIVATE)
            .getBoolean("auto_jailbreak", false)
        val notification = NotificationCompat.Builder(this, ShellSupervisor.AUTO_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (auto) "Shark 自动越狱" else "Shark Shell")
            .setContentText(if (auto) "准备自动越狱…" else "正在连接特权服务…")
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notification)
            }
            notified = true
        } catch (t: Throwable) {
            android.util.Log.e("SharkShell", "supervisor foreground failed", t)
        }

        scope.launch {
            try {
                val ok = ShellSupervisor.ensureServer(this@ShellSupervisorService) { text ->
                    ShellSupervisor.updateNotification(this@ShellSupervisorService, text)
                }
                Diag.log(this@ShellSupervisorService, "keeper ensure=$ok")
                if (!ok) {
                    postResult("未能自动连接特权服务，请打开 Shark 手动激活")
                    BootFlow.finish(this@ShellSupervisorService, false)
                    return@launch
                }
                val result = AutoJailbreaker.run(this@ShellSupervisorService) { text ->
                    ShellSupervisor.updateNotification(this@ShellSupervisorService, text)
                }
                android.util.Log.i("SharkShell", "jailbreak: ${result.message}")
                when (result.kind) {
                    AutoKind.SUCCESS -> {
                        postResult(result.message)
                        BootFlow.finish(this@ShellSupervisorService, true)
                    }
                    AutoKind.FAILURE -> {
                        postResult(result.message)
                        BootFlow.finish(this@ShellSupervisorService, false)
                    }
                    /* Skipped: nothing to retry and nothing worth a notification. */
                    AutoKind.SKIP -> BootFlow.finish(this@ShellSupervisorService, true)
                }
            } catch (t: Throwable) {
                postResult("连接失败：${t.message}")
                BootFlow.finish(this@ShellSupervisorService, false)
            } finally {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    /** Keep the outcome visible after the keeper service goes away. */
    private fun postResult(text: String) {
        val pending = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val auto = getSharedPreferences("pyb110", MODE_PRIVATE)
            .getBoolean("auto_jailbreak", false)
        val done = NotificationCompat.Builder(this, ShellSupervisor.AUTO_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (auto) "Shark 自动越狱" else "Shark Shell")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setOngoing(false)
            .setAutoCancel(true)
            .build()
        stopForeground(STOP_FOREGROUND_DETACH)
        notified = false
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, done)
    }

    override fun onDestroy() {
        runCatching { wake?.release() }
        wake = null
        if (notified) ShellSupervisor.clearNotification(this)
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 98260
    }
}
