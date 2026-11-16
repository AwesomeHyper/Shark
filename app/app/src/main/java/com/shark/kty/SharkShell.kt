package com.shark.kty

import android.content.Context
import java.io.File

/**
 * Writes the activation script that starts the embedded privileged server and
 * builds the one-line ADB command that runs it.
 */
object SharkShell {
    private const val SERVER_CLASS = "com.shark.kty.shell.ShellServer"

    fun filesDir(context: Context): File =
        context.getExternalFilesDir(null) ?: context.filesDir

    fun scriptFile(context: Context): File {
        val dir = filesDir(context)
        val primary = File(dir, "start.sh")
        val file = if (!primary.exists() || primary.canWrite())
            primary else File(dir, "start-app.sh")
        val pkg = context.packageName
        runCatching {
            file.writeText(
                """
                #!/system/bin/sh
                APK=${'$'}(pm path $pkg | head -1 | cut -d: -f2)
                CLASSPATH="${'$'}APK" setsid app_process /system/bin --nice-name=shark_shell $SERVER_CLASS </dev/null >>"${'$'}(dirname "${'$'}0")/shark_shell.log" 2>&1 &
                echo started
                """.trimIndent() + "\n"
            )
            file.setExecutable(true)
        }
        return file
    }

    fun adbCommand(context: Context): String =
        "adb shell sh ${scriptFile(context).absolutePath}"

    /** Ask a running server to re-deliver its binder (app restarted). */
    fun requestBinder(context: Context) {
        val result = runCatching {
            val dir = filesDir(context)
            File(dir, "binder-request").writeText(System.currentTimeMillis().toString())
            dir.absolutePath
        }
        android.util.Log.i("SharkShell", "requestBinder " + result)
    }
}
