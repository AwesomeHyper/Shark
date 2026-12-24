package com.shark.kty.backend.manager

import android.content.Context
import android.content.pm.PackageManager
import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.model.DeviceContext
import java.io.File

class KsuManagerAdapter(private val context: Context) : RootManagerAdapter {
    override val family: ManagerFamily = ManagerFamily.KSU

    override suspend fun resolve(
        profile: ManagerProfile,
        device: DeviceContext,
        channel: ShellChannel?,
    ): ManagerSpec? {
        val appInfo = runCatching {
            context.packageManager.getPackageInfo(profile.packageName, 0).applicationInfo
        }.getOrNull() ?: return null
        val apkPath = appInfo.sourceDir
        val nativeLibDir = appInfo.nativeLibraryDir?.takeIf { it.isNotBlank() }
        val ksudPath = findKsud(nativeLibDir, apkPath)
            ?: probeKsudViaChannel(profile, channel)
        val kmi = kmiFor(device.kernelRelease)
        val capabilities = buildSet {
            // A compressed manager APK still exposes late-load: the payload can
            // extract libksud.so from apkPath.  packageName + KMI + apk/ksud is
            // the executable capability contract.
            if (kmi != null && (ksudPath != null || apkContainsKsud(apkPath))) {
                add(ManagerCapability.KSU_LATE_LOAD)
            }
        }
        return ManagerSpec(
            id = profile.id,
            family = profile.family,
            displayName = profile.displayName,
            packageName = profile.packageName,
            apkPath = apkPath,
            nativeLibDir = nativeLibDir,
            ksudPath = ksudPath,
            moduleName = profile.moduleName,
            legacyToken = profile.legacyToken,
            kmi = kmi,
            capabilities = capabilities,
        )
    }

    private fun findKsud(nativeLibDir: String?, apkPath: String?): String? {
        val dirs = buildList {
            nativeLibDir?.let { add(File(it)) }
            apkPath?.let { File(it).parentFile?.resolve("lib/arm64") }?.let { add(it) }
            apkPath?.let { File(it).parentFile?.resolve("lib/arm64-v8a") }?.let { add(it) }
        }
        for (dir in dirs) {
            for (name in CANDIDATE_NAMES) {
                val f = File(dir, name)
                if (f.isFile && f.length() > MIN_KSUD_SIZE) return f.absolutePath
            }
        }
        for (dir in dirs) {
            val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".so") } ?: continue
            for (file in files) {
                if (file.length() > MIN_KSUD_SIZE && containsMarker(file, "extract-binary")) {
                    return file.absolutePath
                }
            }
        }
        return null
    }

    private fun probeKsudViaChannel(
        profile: ManagerProfile,
        channel: ShellChannel?,
    ): String? {
        if (channel == null || !channel.isGranted()) return null
        val script = buildString {
            append("p=$(pm path '").append(profile.packageName).append("' 2>/dev/null | head -1 | cut -d: -f2); ")
            append("[ -n \"\$p\" ] || exit 1; ")
            append("d=\"\$(dirname \"\$p\")/lib/arm64\"; ")
            append("for n in ").append(CANDIDATE_NAMES.joinToString(" ")).append("; do ")
            append("[ -f \"\$d/\$n\" ] && echo \"\$d/\$n\" && exit 0; done; ")
            append("for f in \"\$d\"/*.so; do [ -f \"\$f\" ] && [ \"\$(stat -c %s \"\$f\" 2>/dev/null)\" -gt 1048576 ] && ")
            append("grep -q extract-binary \"\$f\" 2>/dev/null && echo \"\$f\" && exit 0; done; exit 1")
        }
        return runCatching {
            val process = channel.newProcess(
                listOf("/system/bin/sh", "-c", script),
                mapOf("PATH" to "/system/bin:/system/xbin", "HOME" to "/"),
                "/",
            )
            val out = process.stdout.bufferedReader().use { it.readText() }.trim()
            process.waitFor()
            out.lineSequence().firstOrNull { it.startsWith("/") }
        }.getOrNull()
    }

    private fun apkContainsKsud(apkPath: String?): Boolean = runCatching {
        if (apkPath.isNullOrBlank()) return@runCatching false
        java.util.zip.ZipFile(apkPath).use { zip ->
            zip.entries().asSequence().any { entry ->
                val name = entry.name
                (name.startsWith("lib/arm64/") || name.startsWith("lib/arm64-v8a/")) &&
                    name.endsWith(".so") &&
                    (name.substringAfterLast('/').startsWith("libksud") ||
                        name.substringAfterLast('/') == "libksu.so" ||
                        name.substringAfterLast('/') == "librgslxhhgys.so")
            }
        }
    }.getOrDefault(false)

    private fun containsMarker(file: File, marker: String): Boolean = runCatching {
        val buffer = ByteArray(1 shl 20)
        file.inputStream().use { input ->
            var total = 0
            while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                total += n
                if (String(buffer, 0, n, Charsets.ISO_8859_1).contains(marker)) {
                    return@use true
                }
                if (total > 16 shl 20) break
            }
        }
        false
    }.getOrDefault(false)

    private fun kmiFor(release: String): String? = when {
        release.startsWith("6.18.") -> "android17-6.18-kg5"
        release.startsWith("6.12.") -> "android16-6.12"
        release.startsWith("6.6.") -> "android15-6.6"
        release.startsWith("6.1.") -> "android14-6.1"
        else -> null
    }

    companion object {
        private const val MIN_KSUD_SIZE = 1L shl 20
        private val CANDIDATE_NAMES = listOf(
            "libksud.so",
            "libksud_lib.so",
            "libksud64.so",
            "libksu.so",
            "librgslxhhgys.so",
        )
    }
}
