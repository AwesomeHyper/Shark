package com.shark.kty.backend.model

import android.os.Build
import com.shark.kty.DeviceInfo

object DeviceContextFactory {
    fun current(selectedManager: String? = null): DeviceContext {
        val release = DeviceInfo.kernelRelease()
        return DeviceContext(
            kernelRelease = release,
            kernelSeries = DeviceContext.seriesOf(release),
            arch = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            sdk = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            fingerprint = Build.FINGERPRINT.orEmpty(),
            selectedManager = selectedManager,
        )
    }
}
