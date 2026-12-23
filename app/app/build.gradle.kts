import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.FileInputStream
import java.util.Properties

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}

val repoRoot = rootProject.projectDir.parentFile
val backendsDir = repoRoot.resolve("backends")
val generatedBackendAssets = layout.buildDirectory.dir("generated/sharkAssets")
val generatedBackendJniLibs = layout.buildDirectory.dir("generated/sharkJniLibs")
val generatedBackendAssetsDir = generatedBackendAssets.get().asFile
val generatedBackendJniLibsDir = generatedBackendJniLibs.get().asFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.mikepenz.aboutlibraries.plugin")
}

android {
    namespace = "com.shark.kty"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    buildToolsVersion = "37.0.0"
    defaultConfig {
        applicationId = "com.shark.kty"
        minSdk = 33
        targetSdk = 37
        versionCode = 138
        versionName = "2.6.35"
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    signingConfigs {
        create("release") {
            if (keystorePropsFile.exists()) {
                storeFile = rootProject.file(keystoreProps["storeFile"] as String)
                storePassword = keystoreProps["storePassword"] as String
                keyAlias = keystoreProps["keyAlias"] as String
                keyPassword = keystoreProps["keyPassword"] as String
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }
    sourceSets {
        getByName("main") {
            assets.directories.add(generatedBackendAssetsDir.absolutePath)
            jniLibs.directories.add("src/main/jniLibs")
            jniLibs.directories.add(generatedBackendJniLibsDir.absolutePath)
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols.add("**/libshark_backend_*.so")
            keepDebugSymbols.add("**/libsusfs_guard_lkm.so")
            keepDebugSymbols.add("**/libsusfs_guard_lkm_612.so")
            keepDebugSymbols.add("**/libhybridmount.so")
        }
    }
}

/*
 * Single source of truth for shipped privilege backends:
 *   backends/<id>/backend.json + files/native/libshark_backend_<id>*.so
 * Only VERIFIED bundles are copied into assets/jniLibs and the generated index.
 * research/backends is never read here.
 */
val prepareSharkBackends = tasks.register("prepareSharkBackends") {
    group = "shark"
    description = "Validate VERIFIED backend bundles and stage assets/native entries."
    inputs.dir(backendsDir)
    outputs.dir(generatedBackendAssets)
    outputs.dir(generatedBackendJniLibs)
    doLast {
        val assetsOut = generatedBackendAssets.get().asFile
        val jniOut = generatedBackendJniLibs.get().asFile
        assetsOut.deleteRecursively()
        jniOut.deleteRecursively()
        assetsOut.mkdirs()
        jniOut.resolve("arm64-v8a").mkdirs()

        val slurper = JsonSlurper()
        val index = mutableListOf<Map<String, Any?>>()
        val allowedStatuses = setOf("VERIFIED")
        val backendIdRegex = Regex("^(cve_[0-9]{4}_[0-9]+|custom_[a-z0-9_]+)$")
        val entryRegex = Regex("^libshark_backend_[a-z0-9_]+\\.so$")

        val bundles = backendsDir.listFiles()
            ?.filter { it.isDirectory && it.name != "_template" }
            ?.sortedBy { it.name }
            ?: emptyList()

        for (bundleDir in bundles) {
            val manifestFile = bundleDir.resolve("backend.json")
            if (!manifestFile.isFile) {
                throw GradleException("Missing backend.json in ${bundleDir.absolutePath}")
            }
            @Suppress("UNCHECKED_CAST")
            val manifest = slurper.parse(manifestFile) as Map<String, Any?>
            val id = manifest["id"]?.toString().orEmpty()
            if (!backendIdRegex.matches(id)) {
                throw GradleException("Invalid backend id '$id' in ${manifestFile.absolutePath}")
            }
            if (id != bundleDir.name) {
                throw GradleException("Backend id '$id' does not match directory '${bundleDir.name}'")
            }
            val status = manifest["status"]?.toString().orEmpty()
            if (status !in allowedStatuses) {
                throw GradleException("Refusing non-VERIFIED backend '$id' (status=$status) in backends/")
            }
            val entry = manifest["entry"]?.toString().orEmpty()
            val profiles = (manifest["profiles"] as? List<*>)?.filterIsInstance<Map<*, *>>()
                ?: throw GradleException("Backend '$id' has no profiles")
            if (profiles.isEmpty()) {
                throw GradleException("Backend '$id' has no profiles")
            }

            val nativeDir = bundleDir.resolve("files/native")
            val entries = linkedSetOf<String>()
            fun addEntry(name: String, owner: String) {
                if (name.isBlank()) return
                if (entryRegex.matches(name)) {
                    entries += name
                } else if (name.endsWith(".sh")) {
                    val script = bundleDir.resolve("files").resolve(name)
                    if (!script.isFile) {
                        throw GradleException("Missing script entry '$name' for $owner at ${script.absolutePath}")
                    }
                } else {
                    throw GradleException("Invalid entry '$name' for $owner")
                }
            }
            addEntry(entry, "backend '$id'")
            for (profile in profiles) {
                val profileEntry = profile["entry"]?.toString().orEmpty()
                if (profileEntry.isNotEmpty()) addEntry(profileEntry, "profile '${profile["id"]}' of backend '$id'")
                val profileId = profile["id"]?.toString().orEmpty()
                if (!Regex("^[a-z0-9_]+$").matches(profileId)) {
                    throw GradleException("Invalid profile id '$profileId' for backend '$id'")
                }
            }
            (manifest["nativeFiles"] as? List<*>)?.forEach { raw ->
                val name = raw?.toString().orEmpty()
                if (!entryRegex.matches(name)) {
                    throw GradleException("Invalid nativeFiles entry '$name' for backend '$id'")
                }
                entries += name
            }

            val stagedAssets = assetsOut.resolve("backends/$id")
            manifestFile.copyTo(stagedAssets.resolve("backend.json"), overwrite = true)
            val filesDir = bundleDir.resolve("files")
            if (filesDir.isDirectory) {
                filesDir.copyRecursively(stagedAssets.resolve("files"), overwrite = true)
                stagedAssets.resolve("files/native").deleteRecursively()
            }
            bundleDir.resolve("LICENSE").takeIf { it.isFile }?.copyTo(stagedAssets.resolve("LICENSE"), overwrite = true)
            bundleDir.resolve("NOTICE").takeIf { it.isFile }?.copyTo(stagedAssets.resolve("NOTICE"), overwrite = true)

            for (name in entries) {
                val src = nativeDir.resolve(name)
                if (!src.isFile) {
                    throw GradleException("Missing native entry '$name' for backend '$id' at ${src.absolutePath}")
                }
                val header = src.inputStream().use { it.readNBytes(20) }
                if (header.size < 20 ||
                    header[0] != 0x7f.toByte() || header[1] != 'E'.code.toByte() ||
                    header[2] != 'L'.code.toByte() || header[3] != 'F'.code.toByte() ||
                    header[18] != 0xb7.toByte() || header[19] != 0x00.toByte()
                ) {
                    throw GradleException("Entry '$name' for backend '$id' is not an aarch64 ELF")
                }
                src.copyTo(jniOut.resolve("arm64-v8a/$name"), overwrite = true)
            }

            index += mapOf(
                "id" to id,
                "displayName" to manifest["displayName"],
                "status" to status,
                "entry" to entry,
                "profiles" to profiles.map {
                    mapOf(
                        "id" to it["id"],
                        "context" to it["context"],
                        "loadPolicy" to it["loadPolicy"],
                        "timeoutMs" to it["timeoutMs"]
                    )
                }
            )
        }

        assetsOut.resolve("backends").mkdirs()
        assetsOut.resolve("backends/backend_index.json").writeText(
            JsonOutput.prettyPrint(JsonOutput.toJson(mapOf("schema" to 1, "backends" to index))) + "\n"
        )
    }
}

tasks.named("preBuild") {
    dependsOn(prepareSharkBackends)
}
tasks.configureEach {
    if (name.startsWith("merge") &&
        (name.endsWith("Assets") || name.endsWith("JniLibFolders"))
    ) {
        dependsOn(prepareSharkBackends)
    }
}

aboutLibraries {
    library {
        duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
        duplicationRule = com.mikepenz.aboutlibraries.plugin.DuplicateRule.SIMPLE
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("io.github.itoseo:coui:17.0.2")
    implementation("io.github.itoseo:coui-icons:17.0.2")
    implementation("com.mikepenz:aboutlibraries-core:15.2.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:aidl:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("com.github.roro2239:Stellar-API:1.0.3")
    compileOnly("dev.rikka.hidden:stub:4.4.0")
    implementation("dev.rikka.hidden:compat:4.4.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
