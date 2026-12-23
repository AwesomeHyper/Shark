package com.shark.kty.backend.runner

import com.shark.kty.backend.channel.ChannelProcess
import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.model.ExecutionContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

open class BackendRunner {
    open suspend fun run(
        spec: CommandSpec,
        channel: ShellChannel?,
        onLine: (String) -> Unit,
    ): ProcessResult = withContext(Dispatchers.IO) {
        val startedAt = System.nanoTime()
        val process = try {
            start(spec, channel)
        } catch (t: Throwable) {
            return@withContext ProcessResult(
                exitCode = null,
                lines = emptyList(),
                error = t.message ?: t.javaClass.simpleName,
                durationMs = elapsedMs(startedAt),
            )
        }
        val lines = Collections.synchronizedList(mutableListOf<String>())
        val readers = listOf(
            startReader(process.stdout, lines, onLine),
            startReader(process.stderr, lines, onLine),
        )
        val exit = AtomicInteger(EXIT_RUNNING)
        val waiter = Thread {
            runCatching { exit.set(process.waitFor()) }
        }.apply {
            isDaemon = true
            name = "shark-backend-wait"
            start()
        }

        var timedOut = false
        try {
            val deadline = startedAt + spec.timeoutMs * 1_000_000L
            while (exit.get() == EXIT_RUNNING) {
                if (System.nanoTime() >= deadline) {
                    timedOut = true
                    process.destroy()
                    break
                }
                delay(50)
            }
            if (timedOut) {
                runCatching { waiter.join(2_000) }
            } else {
                waiter.join(2_000)
            }
        } catch (e: CancellationException) {
            process.destroy()
            throw e
        } finally {
            if (timedOut || exit.get() == EXIT_RUNNING) {
                process.destroy()
            }
            readers.forEach { runCatching { it.join(1_500) } }
        }
        ProcessResult(
            exitCode = exit.get().takeIf { it != EXIT_RUNNING },
            lines = lines.toList(),
            timedOut = timedOut,
            durationMs = elapsedMs(startedAt),
        )
    }

    private fun start(spec: CommandSpec, channel: ShellChannel?): RunningProcess {
        require(spec.argv.isNotEmpty()) { "empty argv" }
        return when (spec.context) {
            ExecutionContext.APP -> {
                val builder = ProcessBuilder(spec.argv)
                builder.environment().clear()
                builder.environment().putAll(spec.env)
                spec.cwd?.let { builder.directory(File(it)) }
                val p = builder.start()
                RunningProcess(p.inputStream, p.errorStream, { p.waitFor() }, { p.destroy() })
            }
            ExecutionContext.SHELL -> {
                val ch = channel ?: error("shell channel unavailable")
                val p = ch.newProcess(spec.argv, spec.env, spec.cwd)
                RunningProcess(p.stdout, p.stderr, { p.waitFor() }, { p.destroy() })
            }
        }
    }

    private fun startReader(
        stream: InputStream,
        lines: MutableList<String>,
        onLine: (String) -> Unit,
    ): Thread = Thread {
        runCatching {
            stream.bufferedReader().useLines { sequence ->
                sequence.forEach { line ->
                    lines += line
                    runCatching { onLine(line) }
                }
            }
        }
    }.apply {
        isDaemon = true
        name = "shark-backend-log"
        start()
    }

    private fun elapsedMs(startedAt: Long): Long =
        (System.nanoTime() - startedAt) / 1_000_000L

    private class RunningProcess(
        val stdout: InputStream,
        val stderr: InputStream,
        val waitFor: () -> Int,
        val destroy: () -> Unit,
    )

    companion object {
        private const val EXIT_RUNNING = Int.MIN_VALUE
    }
}
