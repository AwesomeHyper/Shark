package com.shark.kty

import android.content.ComponentName
import android.content.Context
import android.provider.Settings

/** Enables our accessibility service with WRITE_SECURE_SETTINGS. */
object AccessibilityEnabler {
    fun enable(context: Context): Boolean {
        if (!SharkShellActivator.hasWriteSecure(context)) return false
        return runCatching {
            val component = ComponentName(context, SharkAccessibilityService::class.java)
                .flattenToString()
            val resolver = context.contentResolver
            val current = Settings.Secure.getString(
                resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            val services = current.split(':').filter { it.isNotBlank() }.toMutableSet()
            if (services.add(component)) {
                Settings.Secure.putString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    services.joinToString(":")
                )
            }
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            android.util.Log.i("SharkShell", "accessibility enabled: $services")
            true
        }.getOrDefault(false)
    }
}
