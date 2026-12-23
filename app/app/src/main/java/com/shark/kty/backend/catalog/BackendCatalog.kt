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
import java.lang.reflect.Constructor
import java.util.concurrent.ConcurrentHashMap

object BackendCatalog {
    @Volatile
    private var registry: BackendRegistry? = null

    @Volatile
    private var cachedResolver: ManagerResolver? = null

    private data class CachedCtor(
        val constructor: Constructor<*>,
        val takesDescriptor: Boolean,
    )

    private val adapterCtors = ConcurrentHashMap<String, CachedCtor>()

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
            val cached = adapterCtors.getOrPut(className) {
                val clazz = Class.forName(className)
                val byDescriptor = runCatching {
                    clazz.getDeclaredConstructor(BackendDescriptor::class.java)
                }.getOrNull()
                if (byDescriptor != null) {
                    CachedCtor(byDescriptor, takesDescriptor = true)
                } else {
                    CachedCtor(clazz.getDeclaredConstructor(), takesDescriptor = false)
                }
            }
            if (cached.takesDescriptor) {
                cached.constructor.newInstance(descriptor) as BackendAdapter
            } else {
                cached.constructor.newInstance() as BackendAdapter
            }
        }.getOrElse { error("cannot load adapter $className: ${it.message}") }
    }

    fun managerResolver(context: Context): ManagerResolver {
        cachedResolver?.let { return it }
        return synchronized(this) {
            cachedResolver ?: run {
                val appContext = context.applicationContext
                val ksu = KsuManagerAdapter(appContext)
                ManagerResolver(
                    profiles = ManagerCatalog.profiles,
                    adapters = mapOf(ManagerFamily.KSU to ksu),
                    installedProbe = InstalledManagerProbe { profile ->
                        runCatching {
                            appContext.packageManager.getPackageInfo(profile.packageName, 0)
                            true
                        }.getOrDefault(false)
                    },
                )
            }.also { cachedResolver = it }
        }
    }
}
