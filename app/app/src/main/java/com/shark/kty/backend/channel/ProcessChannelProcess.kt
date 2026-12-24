package com.shark.kty.backend.channel

import java.io.InputStream
import java.io.OutputStream

class ProcessChannelProcess(private val process: Process) : ChannelProcess {
    override val stdout: InputStream get() = process.inputStream
    override val stderr: InputStream get() = process.errorStream
    override val stdin: OutputStream get() = process.outputStream
    override fun waitFor(): Int = process.waitFor()
    override fun destroy() {
        runCatching { process.destroy() }
    }
}
