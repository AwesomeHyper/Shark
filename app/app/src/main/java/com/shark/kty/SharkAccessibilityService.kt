package com.shark.kty

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * The OEM restarts accessibility services on its own after boot; use that to
 * wake the boot flow even when the boot broadcast is filtered.
 */
class SharkAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        android.util.Log.i("SharkShell", "accessibility connected")
        Diag.log(this, "accessibility connected")
        BootFlow.trigger(this, "a11y")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}
}
