package com.shark.kty.backend.bundle

import android.content.Context
import com.shark.kty.BuildConfig
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendStatus
import org.json.JSONObject
import java.io.File

class BackendBundleLoader(
    private val context: Context,
    private val stampProvider: () -> String = {
        val lastUpdate = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        "${BuildConfig.VERSION_CODE}:$lastUpdate"
    },
) {
    fun load(): List<BackendDescriptor> {
        val index = readAsset("backends/backend_index.json") ?: return emptyList()
        val array = JSONObject(index).optJSONArray("backends") ?: return emptyList()
        val result = mutableListOf<BackendDescriptor>()
        for (i in 0 until array.length()) {
            val id = array.getJSONObject(i).optString("id")
            if (id.isBlank()) continue
            val raw = readAsset("backends/$id/backend.json") ?: continue
            val descriptor = BackendManifest.parse(JSONObject(raw))
            if (descriptor.id.value != id) continue
            if (descriptor.status != BackendStatus.VERIFIED) continue
            result += descriptor
        }
        return result
    }

    fun extract(id: String): File = extract(id, requiredFiles = null)

    fun extract(id: String, requiredFiles: Set<String>?): File {
        val target = File(context.filesDir, "backends/$id")
        val stampFile = File(target, STAMP_FILE_NAME)
        val currentStamp = stampProvider()
        val stampMatched = stampFile.isFile &&
            runCatching { stampFile.readText().trim() == currentStamp }.getOrDefault(false)
        if (!stampMatched) {
            if (target.exists()) target.deleteRecursively()
            target.mkdirs()
        } else {
            target.mkdirs()
        }
        copyAssetDir(
            assetPath = "backends/$id",
            target = target,
            relativePath = "",
            stampMatched = stampMatched,
            requiredFiles = requiredFiles,
        )
        runCatching { stampFile.writeText(currentStamp) }
        return target
    }

    private fun copyAssetDir(
        assetPath: String,
        target: File,
        relativePath: String,
        stampMatched: Boolean,
        requiredFiles: Set<String>?,
    ) {
        if (!shouldExtractPath(relativePath, requiredFiles)) return
        val children: Array<String> = runCatching { context.assets.list(assetPath) }
            .getOrNull() ?: emptyArray()
        if (children.isEmpty()) {
            val alwaysOverwrite = relativePath == "backend.json"
            if (stampMatched && !alwaysOverwrite && target.isFile && target.length() > 0L) {
                return
            }
            runCatching {
                target.parentFile?.mkdirs()
                context.assets.open(assetPath).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
            return
        }
        target.mkdirs()
        for (child in children) {
            val childRel = if (relativePath.isEmpty()) child else "$relativePath/$child"
            copyAssetDir(
                assetPath = "$assetPath/$child",
                target = File(target, child),
                relativePath = childRel,
                stampMatched = stampMatched,
                requiredFiles = requiredFiles,
            )
        }
    }

    private fun readAsset(path: String): String? = runCatching {
        context.assets.open(path).bufferedReader().use { it.readText() }
    }.getOrNull()

    companion object {
        internal const val STAMP_FILE_NAME = ".shark_stamp"

        internal fun shouldExtractPath(relativePath: String, requiredFiles: Set<String>?): Boolean {
            if (requiredFiles == null || relativePath.isEmpty()) return true
            if (relativePath == "files/ksyms" || relativePath.startsWith("files/ksyms/")) {
                val relFromFiles = relativePath.removePrefix("files/")
                return requiredFiles.any { it == relFromFiles || it.startsWith("$relFromFiles/") }
            }
            return true
        }
    }
}
