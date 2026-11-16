package com.shark.kty

import android.app.Application
import android.os.Build

class SharkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        /* The ADB pairing client needs the platform Conscrypt exporter, which
         * is a hidden API for apps; exempt the process like Stellar does. */
        roro.stellar.manager.StellarSettings.appContext = this
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                org.lsposed.hiddenapibypass.HiddenApiBypass.setHiddenApiExemptions("")
            }
        }
    }
}
