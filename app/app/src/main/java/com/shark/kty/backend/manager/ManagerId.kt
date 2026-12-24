package com.shark.kty.backend.manager

@JvmInline
value class ManagerId(val value: String) {
    init {
        require(ID_PATTERN.matches(value)) { "invalid manager id: $value" }
    }

    override fun toString(): String = value

    companion object {
        private val ID_PATTERN = Regex("^[a-z0-9_]+(\\.[a-z0-9_]+)*$")
        fun parse(raw: String): ManagerId = ManagerId(raw.trim())
        fun isValid(raw: String): Boolean = ID_PATTERN.matches(raw)
    }
}

enum class ManagerFamily(val id: String) {
    KSU("ksu"),
    APATCH("apatch"),
    MAGISK("magisk"),
    SU("su");

    companion object {
        fun parse(raw: String): ManagerFamily? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class ManagerCapability(val id: String) {
    KSU_LATE_LOAD("ksu.late_load"),
    KSU_LIVE("ksu.live");

    companion object {
        fun parse(raw: String): ManagerCapability? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
    }
}
