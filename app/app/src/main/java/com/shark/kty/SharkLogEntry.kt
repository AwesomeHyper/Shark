package com.shark.kty

import androidx.compose.runtime.Immutable

enum class SharkLogStatus { SUCCESS, FAIL, WARN, INFO }

@Immutable
data class SharkLogLine(
    val id: Long,
    val text: String,
    val entry: SharkLogEntry,
)

/** One card in the log tab: a stage/command plus its status and tags. */
@Immutable
data class SharkLogEntry(
    val time: String,
    val title: String,
    val status: SharkLogStatus,
    val process: String?,
    val uid: String?,
    val pid: String?,
    val detail: String,
) {
    val statusText: String
        get() = when (status) {
            SharkLogStatus.SUCCESS -> "Success"
            SharkLogStatus.FAIL -> "Failed"
            SharkLogStatus.WARN -> "Warning"
            SharkLogStatus.INFO -> "Info"
        }

    companion object {
        private val tagRe = Regex("^\\[([+*!-])\\]\\s*(\\S+)\\s*(.*)$")
        private val uidRe = Regex("uid=(\\d+)")
        private val pidRe = Regex("pid=(\\d+)")
        private val commRe = Regex("comm=([^ ]+)")

        /** Formats an incoming raw log line (collapsing EV| events) and reports whether it triggers diagnostic dump flush. */
        fun formatIncomingLine(raw: String): Pair<String, Boolean> {
            if (!raw.startsWith("EV|")) return raw to false
            val kv = raw.removePrefix("EV|").split('|').mapNotNull {
                val i = it.indexOf('=')
                if (i > 0) it.substring(0, i) to it.substring(i + 1) else null
            }.toMap()
            val failed = kv["status"] == "fail" || kv["step"] == "dump"
            val tag = when (kv["status"]) {
                "ok" -> "[+]"
                "fail", "warn" -> "[-]"
                else -> "[*]"
            }
            val formatted = buildString {
                append(tag).append(' ').append(kv["phase"]).append('/').append(kv["step"])
                kv["ms"]?.let { append(" ").append(it).append("ms") }
                kv["detail"]?.takeIf { it.isNotBlank() }?.let { append(" ").append(it) }
            }
            return formatted to failed
        }

        /** Builds a card from a stamped log line ("HH:mm:ss  body"). */
        fun parse(stamped: String): SharkLogEntry {
            val hasStamp = stamped.length >= 10 &&
                stamped[2] == ':' &&
                stamped[5] == ':' &&
                stamped[8] == ' '
            val time = if (hasStamp) stamped.substring(0, 8) else ""
            val body = if (hasStamp) stamped.substring(10) else stamped
            var title = body
            var status = SharkLogStatus.INFO
            var detail = if (body.length > 60) body else ""
            if (body.startsWith("[")) {
                tagRe.find(body)?.let { m ->
                    status = when (m.groupValues[1]) {
                        "+" -> SharkLogStatus.SUCCESS
                        "-" -> SharkLogStatus.FAIL
                        "!" -> SharkLogStatus.WARN
                        else -> SharkLogStatus.INFO
                    }
                    title = m.groupValues[2]
                    detail = m.groupValues[3]
                }
            }
            if (body.startsWith("EV|")) {
                val kv = body.removePrefix("EV|").split('|').mapNotNull {
                    val i = it.indexOf('=')
                    if (i > 0) it.substring(0, i) to it.substring(i + 1) else null
                }.toMap()
                title = listOfNotNull(kv["phase"], kv["step"]).joinToString("/")
                status = when (kv["status"]) {
                    "ok", "skip" -> SharkLogStatus.SUCCESS
                    "fail" -> SharkLogStatus.FAIL
                    "warn" -> SharkLogStatus.WARN
                    else -> SharkLogStatus.INFO
                }
                detail = buildString {
                    kv["ms"]?.let { append(it).append("ms") }
                    kv["detail"]?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) append(' ')
                        append(it)
                    }
                }
            }
            return SharkLogEntry(
                time = time,
                title = title,
                status = status,
                process = if (body.contains("comm=")) commRe.find(body)?.groupValues?.get(1) else null,
                uid = if (body.contains("uid=")) uidRe.find(body)?.groupValues?.get(1) else null,
                pid = if (body.contains("pid=")) pidRe.find(body)?.groupValues?.get(1) else null,
                detail = detail,
            )
        }
    }
}
