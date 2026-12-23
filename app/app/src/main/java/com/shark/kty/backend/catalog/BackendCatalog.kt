package com.shark.kty.backend.catalog

import android.content.Context
import com.shark.kty.backend.adapter.BackendAdapter
import com.shark.kty.backend.adapter.ManifestBackendAdapter
import com.shark.kty.backend.bundle.BackendBundleLoader
import com.shark.kty.backend.manager.InstalledManagerProbe
import com.shark.kty.backend.manager.KsuManagerAdapter
import com.shark.kty.backend.manager.ManagerCatalog
import com.shark.kty.backend.manager.ManagerFamily
import com.shark.kty.backend.manager.ManagerResolver
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.DeviceContext

object BackendCatalog {
    @Volatile
    private var registry: BackendRegistry? = null

    fun registry(context: Context): BackendRegistry {
        registry?.let { return it }
        return synchronized(this) {
            registry ?: BackendRegistry(BackendBundleLoader(context.applicationContext).load())
                .also { registry = it }
        }
    }

    fun matches(context: Context, device: DeviceContext): List<BackendProfileMatch> =
        registry(context).match(device)

    fun adapterFor(descriptor: BackendDescriptor): BackendAdapter {
        val className = descriptor.adapter
        if (className.isNullOrBlank()) return ManifestBackendAdapter(descriptor)
        return runCatching {
            val clazz = Class.forName(className)
            val byDescriptor = runCatching {
                clazz.getDeclaredConstructor(BackendDescriptor::class.java)
                    .newInstance(descriptor) as BackendAdapter
            }.getOrNull()
            byDescriptor ?: (clazz.getDeclaredConstructor().newInstance() as BackendAdapter)
        }.getOrElse { error("cannot load adapter $className: ${it.message}") }
    }

    fun managerResolver(context: Context): ManagerResolver {
        val appContext = context.applicationContext
        val ksu = KsuManagerAdapter(appContext)
        return ManagerResolver(
            profiles = ManagerCatalog.profiles,
            adapters = mapOf(ManagerFamily.KSU to ksu),
            installedProbe = InstalledManagerProbe { profile ->
                runCatching {
                    appContext.packageManager.getPackageInfo(profile.packageName, 0)
                    true
                }.getOrDefault(false)
            },
        )
    }
}
