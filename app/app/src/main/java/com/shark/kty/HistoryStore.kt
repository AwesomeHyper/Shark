package com.shark.kty

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

data class HistoryEntry(
    val fileName: String,
    val startTime: String,
    val manager: String,
    val exploit: String,
    val result: String,
    val durationMs: Long?,
    val kernel: String,
    val model: String,
    val backendId: String = "",
    val profileId: String = "",
    val managerId: String = "",
)

object HistoryStore {
    private const val LARGE_FILE_THRESHOLD = 8192L
    private const val METADATA_CHUNK_BYTES = 4096
    private const val SYNC_INTERVAL_MS = 50L

    private val fileFmt: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)
    private val displayFmt: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM-dd HH:mm:ss", Locale.US)
    private val metaKeys = setOf(
        "BACKEND", "PROFILE", "MANAGER", "MANAGER_ID", "EXPLOIT", "KERNEL", "MODEL",
        "START", "RESULT", "EXIT", "DURATION", "ERROR",
    )
    private val lock = Any()
    private val syncDirty = AtomicBoolean(false)
    private val syncLock = ReentrantLock()
    private val syncCondition = syncLock.newCondition()
    private var syncScheduled = false

    @Volatile
    private var current: File? = null
    private var currentStream: FileOutputStream? = null

    @Volatile
    private var syncThreadStarted = false

    private fun ensureSyncThread() {
        if (syncThreadStarted) return
        syncLock.withLock {
            if (syncThreadStarted) return
            syncThreadStarted = true
            Thread {
                while (true) {
                    syncLock.withLock {
                        while (!syncScheduled) {
                            runCatching { syncCondition.await() }
                        }
                    }
                    runCatching { Thread.sleep(SYNC_INTERVAL_MS) }
                    syncLock.withLock {
                        syncScheduled = false
                    }
                    if (syncDirty.compareAndSet(true, false)) {
                        synchronized(lock) {
                            runCatching { currentStream?.fd?.sync() }
                        }
                    }
                }
            }.apply {
                isDaemon = true
                name = "shark-history-sync"
                start()
            }
        }
    }

    private fun scheduleBackgroundSync() {
        ensureSyncThread()
        syncDirty.set(true)
        syncLock.withLock {
            if (!syncScheduled) {
                syncScheduled = true
                syncCondition.signalAll()
            }
        }
    }

    private fun dir(context: Context): File =
        File(context.filesDir, "history").apply { mkdirs() }

    private fun safeFile(context: Context, fileName: String): File? {
        if (fileName.isBlank() || fileName.contains("..") || File(fileName).name != fileName) {
            return null
        }
        return File(dir(context), fileName)
    }

    private fun closeCurrentLocked() {
        runCatching { currentStream?.close() }
        currentStream = null
        current = null
        syncDirty.set(false)
    }

    /* Explicit fsync on start/finish and coalesced <=50ms background fsync on
     * append: runs can end in a kernel panic where page-cache data is lost,
     * while avoiding a blocking fsync per line during burst output. */
    private fun writeAndSyncLocked(os: FileOutputStream, text: String) {
        runCatching {
            os.write(text.toByteArray(Charsets.UTF_8))
            os.flush()
            os.fd.sync()
        }
    }

    fun start(
        context: Context,
        backendId: String,
        profileId: String,
        managerId: String,
        manager: String,
        displayName: String,
        kernel: String,
        model: String,
    ): File {
        val now = LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault())
        val base = fileFmt.format(now)
        val historyDir = dir(context)
        val header = "BACKEND=$backendId\nPROFILE=$profileId\nMANAGER_ID=$managerId\nMANAGER=$manager\n" +
            "EXPLOIT=$displayName\n" +
            "KERNEL=$kernel\nMODEL=$model\nSTART=${displayFmt.format(now)}\n"
        synchronized(lock) {
            closeCurrentLocked()
            var candidate = File(historyDir, "$base.log")
            var suffix = 2
            while (candidate.exists()) {
                candidate = File(historyDir, "$base-$suffix.log")
                suffix++
            }
            val os = runCatching { FileOutputStream(candidate, false) }.getOrNull()
            if (os != null) {
                writeAndSyncLocked(os, header)
                currentStream = os
                current = candidate
            }
            return candidate
        }
    }

    fun append(line: String) {
        var shouldSchedule = false
        synchronized(lock) {
            val os = currentStream ?: return
            runCatching {
                os.write((line + "\n").toByteArray(Charsets.UTF_8))
                os.flush()
                shouldSchedule = true
            }
        }
        if (shouldSchedule) scheduleBackgroundSync()
    }

    fun finish(
        success: Boolean,
        exit: Int?,
        durationMs: Long,
        error: String? = null,
    ) {
        synchronized(lock) {
            val os = currentStream
            if (os == null) {
                closeCurrentLocked()
                return
            }
            val tail = buildString {
                append("RESULT=").append(if (success) "SUCCESS" else "FAIL").append('\n')
                append("EXIT=").append(exit ?: -1).append('\n')
                append("DURATION=").append(durationMs).append("ms\n")
                if (!error.isNullOrBlank()) append("ERROR=").append(error).append('\n')
            }
            writeAndSyncLocked(os, tail)
            closeCurrentLocked()
        }
    }

    internal fun flushAndSyncForTest() {
        synchronized(lock) {
            runCatching {
                currentStream?.flush()
                currentStream?.fd?.sync()
            }
            syncDirty.set(false)
        }
    }

    fun list(context: Context): List<HistoryEntry> {
        val files = dir(context).listFiles { f -> f.isFile && f.name.endsWith(".log") }
            ?: return emptyList()
        return files.sortedByDescending { it.name }.mapNotNull { parse(it) }
    }

    fun read(context: Context, fileName: String): String {
        val file = safeFile(context, fileName) ?: return ""
        return runCatching { file.readText() }.getOrDefault("")
    }

    fun delete(context: Context, fileName: String): Boolean {
        val file = safeFile(context, fileName) ?: return false
        return file.delete()
    }

    private fun parseMetaLines(chunk: String, meta: MutableMap<String, String>) {
        for (line in chunk.lineSequence()) {
            val i = line.indexOf('=')
            if (i <= 0) continue
            val key = line.substring(0, i)
            if (key in metaKeys) meta[key] = line.substring(i + 1)
        }
    }

    private fun readHeaderAndTail(f: File): Pair<String, String>? = runCatching {
        val length = f.length()
        if (length <= LARGE_FILE_THRESHOLD) {
            return@runCatching f.readText() to ""
        }
        RandomAccessFile(f, "r").use { raf ->
            val headBytes = ByteArray(METADATA_CHUNK_BYTES)
            val headRead = raf.read(headBytes).coerceAtLeast(0)
            val head = String(headBytes, 0, headRead, Charsets.UTF_8)

            val tailOffset = (length - METADATA_CHUNK_BYTES).coerceAtLeast(0L)
            raf.seek(tailOffset)
            val tailBytes = ByteArray((length - tailOffset).toInt())
            raf.readFully(tailBytes)
            val rawTail = String(tailBytes, Charsets.UTF_8)
            val tail = if (tailOffset > 0L) rawTail.substringAfter('\n', "") else rawTail
            head to tail
        }
    }.getOrNull()

    private fun parse(f: File): HistoryEntry? {
        val (head, tail) = readHeaderAndTail(f) ?: return null
        val meta = mutableMapOf<String, String>()
        parseMetaLines(head, meta)
        if (tail.isNotEmpty()) parseMetaLines(tail, meta)
        val ts = f.name.removeSuffix(".log")
        val tsBase = if (ts.length >= 15) ts.substring(0, 15) else ts
        val start = runCatching {
            displayFmt.format(LocalDateTime.parse(tsBase, fileFmt))
        }.getOrDefault(ts)
        return HistoryEntry(
            fileName = f.name,
            startTime = meta["START"] ?: start,
            manager = meta["MANAGER"] ?: "?",
            exploit = meta["EXPLOIT"] ?: meta["BACKEND"] ?: "?",
            result = meta["RESULT"] ?: "RUNNING",
            durationMs = meta["DURATION"]?.removeSuffix("ms")?.toLongOrNull(),
            kernel = meta["KERNEL"] ?: "",
            model = meta["MODEL"] ?: "",
            backendId = meta["BACKEND"] ?: "",
            profileId = meta["PROFILE"] ?: "",
            managerId = meta["MANAGER_ID"] ?: "",
        )
    }
}
