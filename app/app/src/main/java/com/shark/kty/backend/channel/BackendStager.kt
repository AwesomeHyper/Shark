package com.shark.kty.backend.channel

import java.io.File

/**
 * Copies the extracted backend data to a shell-accessible directory before a
 * SHELL-context payload runs.  The app's private filesDir is not readable by
 * the external Stellar/Shizuku shell user on modern Android; /data/local/tmp
 * is.  Native entry ELFs stay in nativeLibraryDir and are not staged.
 */
object BackendStager {
    private const val ROOT = "/data/local/tmp/shark_backend"

    fun stage(
        channel: ShellChannel,
        localDataDir: File,
        backendId: String,
        requiredFiles: Set<String> = emptySet(),
    ): File {
        val remoteRoot = File(ROOT, backendId)
        val remoteFiles = File(remoteRoot, "files")
        val dirs = linkedSetOf(remoteRoot.absolutePath, remoteFiles.absolutePath)
        val filesToCopy = mutableListOf<Pair<File, File>>()
        val localFiles = File(localDataDir, "files")
        if (localFiles.isDirectory) {
            localFiles.walkTopDown().forEach { local ->
                val relative = local.relativeTo(localFiles).path
                if (relative.isEmpty()) return@forEach
                /* Kallsyms dumps are multi-megabyte and each profile needs at
                 * most one.  Stage only the dump referenced by the profile env;
                 * scripts use the separate top-level ksyms_raw.txt. */
                if (relative == "ksyms" || relative.startsWith("ksyms/")) {
                    val needed = requiredFiles.any { it == relative || it.startsWith("$relative/") }
                    if (!needed) return@forEach
                }
                val remote = File(remoteFiles, relative)
                if (local.isDirectory) {
                    dirs += remote.absolutePath
                } else {
                    remote.parentFile?.absolutePath?.let { dirs += it }
                    filesToCopy += local to remote
                }
            }
        }
        val quotedDirs = dirs.joinToString(" ") { shellQuote(it) }
        shell(
            channel,
            "rm -rf ${shellQuote(remoteRoot.absolutePath)} && mkdir -p $quotedDirs && chmod 755 $quotedDirs",
        )
        for ((local, remote) in filesToCopy) {
            copyFile(channel, local, remote)
        }
        return remoteRoot
    }

    private fun shellQuote(path: String): String =
        "'${path.replace("'", "'\\''")}'"

    private fun copyFile(channel: ShellChannel, local: File, remote: File) {
        val proc = channel.newProcess(
            listOf(
                "/system/bin/sh",
                "-c",
                "cat > ${shellQuote(remote.absolutePath)} && chmod 644 ${shellQuote(remote.absolutePath)}",
            ),
            mapOf("PATH" to "/system/bin:/system/xbin:/data/adb/ksu/bin"),
            "/",
        )
        try {
            local.inputStream().use { input ->
                proc.stdin.use { output -> input.copyTo(output) }
            }
            drain(proc)
            val rc = proc.waitFor()
            if (rc != 0) error("stage ${local.name} failed rc=$rc")
        } finally {
            proc.destroy()
        }
    }

    private fun shell(channel: ShellChannel, command: String) {
        val proc = channel.newProcess(
            listOf("/system/bin/sh", "-c", command),
            mapOf("PATH" to "/system/bin:/system/xbin:/data/adb/ksu/bin"),
            "/",
        )
        try {
            proc.stdin.close()
            drain(proc)
            val rc = proc.waitFor()
            if (rc != 0) error("shell command failed rc=$rc: $command")
        } finally {
            proc.destroy()
        }
    }

    private fun drain(proc: ChannelProcess) {
        val stderrThread = Thread {
            runCatching { proc.stderr.readBytes() }
        }.apply {
            isDaemon = true
            name = "shark-stage-stderr"
            start()
        }
        runCatching { proc.stdout.readBytes() }
        runCatching { stderrThread.join(2_000) }
    }
}
