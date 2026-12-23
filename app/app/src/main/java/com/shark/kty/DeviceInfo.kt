package com.shark.kty

import android.os.Build
import android.system.Os
import java.util.concurrent.TimeUnit

object DeviceInfo {
    private val cachedKernelRelease: String by lazy {
        runCatching { Os.uname().release }.getOrDefault("未知")
    }

    @Volatile
    private var cachedDeviceName: String? = null

    fun kernelRelease(): String = cachedKernelRelease

    fun isVivoIqoo(): Boolean =
        Build.MANUFACTURER.equals("vivo", ignoreCase = true) ||
            Build.MANUFACTURER.equals("iQOO", ignoreCase = true) ||
            Build.BRAND.equals("vivo", ignoreCase = true) ||
            Build.BRAND.equals("iQOO", ignoreCase = true)

    fun isOplusDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return manufacturer in OPLUS_FAMILY || brand in OPLUS_FAMILY
    }

    fun fastFallbackDeviceName(): String = buildString {
        append(Build.MANUFACTURER)
        if (!Build.BRAND.equals(Build.MANUFACTURER, ignoreCase = true)) {
            append(" ").append(Build.BRAND)
        }
        append(" ").append(Build.MODEL)
    }

    fun resolveDeviceName(): String {
        cachedDeviceName?.let { return it }
        val marketName = when (Build.MANUFACTURER.orEmpty().lowercase()) {
            "xiaomi" -> getSystemProperty("ro.product.marketname")
            "oppo", "oneplus", "realme", "oplus" -> getSystemProperty("ro.vendor.oplus.market.name")
            "vivo", "iqoo" -> getSystemProperty("ro.vivo.market.name")
            "honor", "huawei" -> getSystemProperty("ro.config.marketing_name")
            "zte", "nubia" -> getSystemProperty("ro.vendor.product.ztename")
            else -> ""
        }.trim().takeIf {
            it.isNotEmpty() && !it.equals(Build.UNKNOWN, ignoreCase = true) &&
                !it.equals("null", ignoreCase = true)
        }
        val resolved = marketName ?: fastFallbackDeviceName()
        cachedDeviceName = resolved
        return resolved
    }

    fun selinuxRaw(): String = runCatching {
        val process = ProcessBuilder("getenforce").redirectErrorStream(true).start()
        val output = StringBuilder()
        val reader = Thread {
            runCatching {
                process.inputStream.bufferedReader().use { output.append(it.readText()) }
            }
        }.apply {
            isDaemon = true
            name = "shark-selinux-read"
            start()
        }
        val finished = process.waitFor(2, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            reader.join(500)
            return@runCatching "Unknown"
        }
        reader.join(500)
        val text = output.toString().trim()
        if (process.exitValue() == 0) {
            when (text) {
                "Enforcing", "Permissive", "Disabled" -> text
                else -> "Unknown"
            }
        } else if (text.contains("Permission denied", ignoreCase = true)) {
            "Enforcing"
        } else {
            "Unknown"
        }
    }.getOrDefault("Unknown")

    fun mapSelinux(raw: String): String = when (raw) {
        "Enforcing" -> "强制执行 (Enforcing)"
        "Permissive" -> "宽容模式 (Permissive)"
        "Disabled" -> "已禁用"
        else -> "未知"
    }

    private fun getSystemProperty(key: String): String {
        val fromReflection = runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            method.invoke(null, key, "") as? String
        }.getOrNull()
        if (!fromReflection.isNullOrBlank()) return fromReflection
        return runCatching {
            val process = ProcessBuilder("/system/bin/getprop", key)
                .redirectErrorStream(true)
                .start()
            val output = StringBuilder()
            val reader = Thread {
                runCatching {
                    process.inputStream.bufferedReader().use { output.append(it.readText()) }
                }
            }.apply {
                isDaemon = true
                name = "shark-getprop-read"
                start()
            }
            val finished = process.waitFor(2, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                reader.join(500)
                return@runCatching ""
            }
            reader.join(500)
            if (process.exitValue() == 0) output.toString().trim() else ""
        }.getOrDefault("")
    }

    private val OPLUS_FAMILY = setOf("oppo", "oneplus", "realme", "oplus")
}
