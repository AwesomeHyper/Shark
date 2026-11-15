package com.shark.kty

enum class SharkLogStatus { SUCCESS, FAIL, WARN, INFO }

/** One card in the log tab: a stage/command plus its status and tags. */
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

        /** Builds a card from a stamped log line ("HH:mm:ss  body"). */
        fun parse(stamped: String): SharkLogEntry {
            val time = stamped.take(8)
            val body = stamped.drop(10)
            var title = body
            var status = SharkLogStatus.INFO
            var detail = if (body.length > 60) body else ""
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
                process = commRe.find(body)?.groupValues?.get(1),
                uid = uidRe.find(body)?.groupValues?.get(1),
                pid = pidRe.find(body)?.groupValues?.get(1),
                detail = detail,
            )
        }
    }
}
