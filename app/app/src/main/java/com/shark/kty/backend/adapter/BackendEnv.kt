package com.shark.kty.backend.adapter

import com.shark.kty.backend.BackendRequest
import com.shark.kty.backend.model.ExecutionContext
import java.io.File

object BackendEnv {
    fun writeManagerSpec(request: BackendRequest) {
        val manager = request.manager ?: return
        runCatching {
            request.dataDir.mkdirs()
            File(request.dataDir, "manager.json").writeText(manager.toJson() + "\n")
        }
    }

    fun base(request: BackendRequest): MutableMap<String, String> {
        val manager = request.manager
        val tmp = if (request.profile.context == ExecutionContext.SHELL) {
            "/data/local/tmp"
        } else {
            File(request.appFilesDir, "tmp").apply { mkdirs() }.absolutePath
        }
        val resultFile = if (request.profile.context == ExecutionContext.SHELL) {
            "/data/local/tmp/shark_result_${request.backend.id.value}_${request.profile.id}.json"
        } else {
            File(request.dataDir, "result.json").absolutePath
        }
        val env = linkedMapOf(
            "PATH" to "/system/bin:/system/xbin:/data/adb/ksu/bin",
            "HOME" to "/",
            "TMPDIR" to tmp,
            "SHARK_BACKEND_PROTOCOL" to "1",
            "SHARK_BACKEND_ID" to request.backend.id.value,
            "SHARK_BACKEND_PROFILE" to request.profile.id,
            "SHARK_BACKEND_CONTEXT" to request.profile.context.id,
            "SHARK_BACKEND_DATA_DIR" to request.dataDir.absolutePath,
            "SHARK_BACKEND_NATIVE_DIR" to request.nativeDir.absolutePath,
            "SHARK_BACKEND_FILES_DIR" to request.appFilesDir.absolutePath,
            "SHARK_BACKEND_RESULT" to resultFile,
        )
        if (manager != null) {
            env["SHARK_MANAGER_SPEC"] = File(request.dataDir, "manager.json").absolutePath
            env["SHARK_MANAGER_ID"] = manager.id.value
            env["SHARK_MANAGER_PACKAGE"] = manager.packageName
            manager.apkPath?.let { env["SHARK_MANAGER_APK"] = it }
            manager.nativeLibDir?.let { env["SHARK_MANAGER_NATIVE_DIR"] = it }
            manager.ksudPath?.let { env["SHARK_MANAGER_KSUD"] = it }
            env["SHARK_MANAGER_MODULE"] = manager.moduleName
            manager.kmi?.let { env["SHARK_MANAGER_KMI"] = it }
            manager.legacyToken?.let { env["SHARK_MANAGER_LEGACY_TOKEN"] = it }
        }
        for ((key, value) in request.profile.env) {
            env[key] = expand(value, request)
        }
        return env
    }

    fun expand(template: String, request: BackendRequest): String {
        val manager = request.manager
        return template
            .replace("\${nativeDir}", request.nativeDir.absolutePath)
            .replace("\${dataDir}", request.dataDir.absolutePath)
            .replace("\${filesDir}", request.appFilesDir.absolutePath)
            .replace("\${backendId}", request.backend.id.value)
            .replace("\${profileId}", request.profile.id)
            .replace("\${managerId}", manager?.id?.value.orEmpty())
            .replace("\${managerPackage}", manager?.packageName.orEmpty())
            .replace("\${managerKsud}", manager?.ksudPath.orEmpty())
            .replace("\${managerKmi}", manager?.kmi.orEmpty())
            .replace("\${managerModule}", manager?.moduleName.orEmpty())
    }

    fun nativeEntry(request: BackendRequest, entry: String): String =
        File(request.nativeDir, entry).absolutePath

    fun scriptEntry(request: BackendRequest, entry: String): String =
        File(File(request.dataDir, "files"), entry).absolutePath
}
