package roro.stellar.manager

import java.io.File

/** Runs the native starter that daemonizes the shell server. */
object Starter {
    private val starterFile = File(StellarSettings.appContext.applicationInfo.nativeLibraryDir, "libstarter.so")

    val userCommand: String = starterFile.absolutePath

    val adbCommand: String = "adb shell $userCommand"

    val internalCommand: String
        get() = "$userCommand --apk=${StellarSettings.appContext.applicationInfo.sourceDir}"
}
