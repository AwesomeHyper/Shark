package com.shark.kty.backend.channel

import android.content.Context
import java.io.InputStream
import java.io.OutputStream

interface ChannelProcess {
    val stdout: InputStream
    val stderr: InputStream
    val stdin: OutputStream
    fun waitFor(): Int
    fun destroy()
}

interface ShellChannel {
    val id: String
    val label: String
    fun isAvailable(): Boolean
    fun isGranted(): Boolean
    fun requestPermission(code: Int)
    fun openManager(context: Context): Boolean
    fun newProcess(argv: List<String>, env: Map<String, String>, cwd: String?): ChannelProcess
}
