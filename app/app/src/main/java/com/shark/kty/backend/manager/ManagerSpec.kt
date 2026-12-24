package com.shark.kty.backend.manager

data class ManagerSpec(
    val id: ManagerId,
    val family: ManagerFamily,
    val displayName: String,
    val packageName: String,
    val apkPath: String?,
    val nativeLibDir: String?,
    val ksudPath: String?,
    val moduleName: String,
    val legacyToken: String?,
    val kmi: String? = null,
    val capabilities: Set<ManagerCapability> = emptySet(),
) {
    fun has(capability: ManagerCapability): Boolean = capability in capabilities

    fun toJson(): String = buildString {
        append('{')
        append("\"id\":\"").append(jsonEscape(id.value)).append("\",")
        append("\"family\":\"").append(jsonEscape(family.id)).append("\",")
        append("\"displayName\":\"").append(jsonEscape(displayName)).append("\",")
        append("\"packageName\":\"").append(jsonEscape(packageName)).append("\",")
        append("\"apkPath\":").append(jsonNullable(apkPath)).append(',')
        append("\"nativeLibDir\":").append(jsonNullable(nativeLibDir)).append(',')
        append("\"ksudPath\":").append(jsonNullable(ksudPath)).append(',')
        append("\"moduleName\":\"").append(jsonEscape(moduleName)).append("\",")
        append("\"legacyToken\":").append(jsonNullable(legacyToken)).append(',')
        append("\"kmi\":").append(jsonNullable(kmi)).append(',')
        append("\"capabilities\":[")
        append(capabilities.joinToString(",") { "\"${jsonEscape(it.id)}\"" })
        append("]}")
    }

    private fun jsonNullable(value: String?): String =
        if (value == null) "null" else "\"${jsonEscape(value)}\""

    private fun jsonEscape(value: String): String = buildString {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }
}

sealed interface ManagerResolution {
    data class Resolved(val spec: ManagerSpec) : ManagerResolution
    data class Failed(val code: String, val message: String) : ManagerResolution
}
