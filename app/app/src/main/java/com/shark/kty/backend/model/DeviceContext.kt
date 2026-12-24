package com.shark.kty.backend.model

data class DeviceContext(
    val kernelRelease: String,
    val kernelSeries: String = seriesOf(kernelRelease),
    val arch: String,
    val sdk: Int,
    val manufacturer: String,
    val brand: String = "",
    val model: String,
    val fingerprint: String,
    val selectedManager: String? = null,
) {
    val isVivoIqoo: Boolean
        get() = listOf(manufacturer, brand).any {
            it.equals("vivo", ignoreCase = true) || it.equals("iqoo", ignoreCase = true)
        }

    companion object {
        private val SERIES = Regex("^(\\d+\\.\\d+\\.\\d+)")
        fun seriesOf(release: String): String = SERIES.find(release)?.groupValues?.get(1).orEmpty()
    }
}
