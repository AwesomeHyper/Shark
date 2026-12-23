package com.shark.kty.backend.model

@JvmInline
value class BackendId(val value: String) {
    init {
        require(ID_PATTERN.matches(value)) { "invalid backend id: $value" }
    }

    override fun toString(): String = value

    companion object {
        private val ID_PATTERN = Regex("^(cve_[0-9]{4}_[0-9]+|custom_[a-z0-9_]+)$")
        fun parse(raw: String): BackendId = BackendId(raw.trim())
        fun isValid(raw: String): Boolean = ID_PATTERN.matches(raw)
    }
}
