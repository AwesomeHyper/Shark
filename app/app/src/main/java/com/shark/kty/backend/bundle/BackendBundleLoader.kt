package com.shark.kty.backend.bundle

import android.content.Context
import com.shark.kty.backend.model.BackendDescriptor
import java.io.File
import com.shark.kty.backend.model.BackendStatus
import org.json.JSONObject

class BackendBundleLoader(private val context: Context) {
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

    fun extract(id: String): File {
        val target = File(context.filesDir, "backends/$id")
        target.mkdirs()
        copyAssetDir("backends/$id", target)
        return target
    }

    private fun copyAssetDir(assetPath: String, target: File) {
        val children: Array<String> = runCatching { context.assets.list(assetPath) }
            .getOrNull() ?: emptyArray()
        if (children.isEmpty()) {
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
            copyAssetDir("$assetPath/$child", File(target, child))
        }
    }

    private fun readAsset(path: String): String? = runCatching {
        context.assets.open(path).bufferedReader().use { it.readText() }
    }.getOrNull()
}
