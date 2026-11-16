package com.shark.kty

import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Single entry point for the boot flow. Triggers race each other (accessibility
 * rebind, boot broadcast, ...), so claiming an attempt is atomic and remembered
 * per boot: at most two attempts, and nothing happens once the boot is done.
 */
object BootFlow {
    private const val PREFS = "boot_flow"
    private const val KEY_BOOT = "boot_key"
    private const val KEY_STATE = "state"
    private const val KEY_ATTEMPTS = "attempts"
    private const val KEY_STARTED = "started_at"
    private const val KEY_BOOTSTRAP = "bootstrap_done"

    private const val IDLE = 0
    private const val RUNNING = 1
    private const val DONE = 2
    private const val FAILED = 3
    private const val MAX_ATTEMPTS = 2
    private const val STALE_RUNNING_MS = 5 * 60 * 1000L

    private val lock = Any()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Stable within one boot, different after a reboot. */
    private fun bootKey(): String {
        runCatching {
            val id = java.io.File("/proc/sys/kernel/random/boot_id").readText().trim()
            if (id.isNotEmpty()) return "id:$id"
        }
        /* Clock drift makes this approximate; round to the minute so repeated
         * triggers within one boot still map to the same key. */
        val approx = System.currentTimeMillis() - SystemClock.elapsedRealtime()
        return "t:${(approx + 30_000L) / 60_000L}"
    }

    private fun normalizeLocked(context: Context) {
        val p = prefs(context)
        val key = bootKey()
        if (p.getString(KEY_BOOT, null) != key) {
            p.edit()
                .putString(KEY_BOOT, key)
                .putInt(KEY_STATE, IDLE)
                .putInt(KEY_ATTEMPTS, 0)
                .apply()
        }
    }

    fun trigger(context: Context, source: String) {
        val auto = context.getSharedPreferences("pyb110", Context.MODE_PRIVATE)
            .getBoolean("auto_jailbreak", false)
        /* The keeper exists for the boot jailbreak; with the switch off a boot
         * trigger must stay completely silent. Shell connects on app launch. */
        if (!auto) return

        val claimed = synchronized(lock) {
            normalizeLocked(context)
            val p = prefs(context)
            var state = p.getInt(KEY_STATE, IDLE)
            val attempts = p.getInt(KEY_ATTEMPTS, 0)
            if (state == RUNNING &&
                SystemClock.elapsedRealtime() - p.getLong(KEY_STARTED, 0L) > STALE_RUNNING_MS
            ) {
                /* The process died mid-flow; let this trigger retry. */
                state = FAILED
            }
            /* Accessibility rebinds also happen whenever the app process is
             * killed; only let it start the first attempt of a boot. */
            if (source == "a11y" && attempts >= 1) {
                Diag.log(context, "bootflow skip source=$source attempts=$attempts")
                return@synchronized false
            }
            if (state == DONE || state == RUNNING || attempts >= MAX_ATTEMPTS) {
                Diag.log(context, "bootflow skip source=$source state=$state attempts=$attempts")
                false
            } else {
                p.edit()
                    .putInt(KEY_STATE, RUNNING)
                    .putInt(KEY_ATTEMPTS, attempts + 1)
                    .putLong(KEY_STARTED, SystemClock.elapsedRealtime())
                    .apply()
                Diag.log(context, "bootflow claim source=$source attempt=${attempts + 1}")
                true
            }
        }
        if (!claimed) return

        runCatching {
            context.startForegroundService(Intent(context, ShellSupervisorService::class.java))
        }.onFailure {
            Diag.log(context, "bootflow start failed: $it")
            finish(context, false)
        }
    }

    /** [success] also covers "skipped, nothing worth retrying". */
    fun finish(context: Context, success: Boolean) {
        synchronized(lock) {
            prefs(context).edit()
                .putInt(KEY_STATE, if (success) DONE else FAILED)
                .apply()
        }
    }

    fun bootstrapDone(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BOOTSTRAP, false)

    fun markBootstrapDone(context: Context) {
        prefs(context).edit().putBoolean(KEY_BOOTSTRAP, true).apply()
    }
}
