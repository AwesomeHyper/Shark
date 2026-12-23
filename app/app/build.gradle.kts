import java.io.FileInputStream
import java.util.Properties

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}

/* vivo/iQOO support is build-time switchable: the sources and the kernel
 * table stay in the tree, but the shipped APK can drop those devices and
 * the vivo-only native payloads.  Build the full package with
 * -PsharkVivo=true. */
val vivoIqoo = (findProperty("sharkVivo") ?: "false").toString().toBoolean()
/* vivo's 6.18.21 (PD2606) chain can also be dropped on its own; build the
 * "full minus PD2606" package with -PsharkVivo=true -PsharkVivo61821=false. */
val vivo61821 = (findProperty("sharkVivo61821") ?: "false").toString().toBoolean()
/* The 99491 wacom chains are local-only: public packages keep them out.
 * -PsharkWacom=true ships the 6.18 chains, and the iQOO 15 6.12 chain
 * follows unless -PsharkWacom61258=false; -PsharkWacom61258=true alone
 * ships only that one. */
val wacom = (findProperty("sharkWacom") ?: "false").toString().toBoolean()
/* Trim the support surface to vivo 6.18.21 only (kernels g3977/gcea):
 * everything else answers "unsupported" and its payloads are dropped. */
val only61821 = (findProperty("sharkOnly61821") ?: "false").toString().toBoolean()
val wacom61258 = vivoIqoo ||
    (findProperty("sharkWacom61258")?.toString()?.toBoolean() ?: wacom)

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
        externalNativeBuild {
            cmake {
                arguments += "-DANDROID_STL=none"
            }
        }
        buildConfigField("boolean", "VIVO_IQOO_SUPPORT", vivoIqoo.toString())
        buildConfigField("boolean", "VIVO_61821_SUPPORT", vivo61821.toString())
        buildConfigField("boolean", "WACOM61821_SUPPORT", wacom.toString())
        buildConfigField("boolean", "WACOM61258_SUPPORT", (vivoIqoo || wacom61258).toString())
        buildConfigField("boolean", "ONLY_61821", only61821.toString())
    }
    buildFeatures {
        compose = true
        buildConfig = true
        prefab = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1+"
        }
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
    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
            buildConfigField("boolean", "LITE", "false")
            manifestPlaceholders["appLabel"] = "Shark"
        }
        create("lite") {
            dimension = "edition"
            buildConfigField("boolean", "LITE", "true")
            manifestPlaceholders["appLabel"] = "Shark Lite"
            versionNameSuffix = "-lite"
            externalNativeBuild {
                cmake {
                    arguments += "-DSHARK_LITE=ON"
                }
            }
        }
    }
    sourceSets {
        /* The self-shell natives and the heavy optional payloads are
         * declared per edition so the lite APK only carries libk*.so. */
        getByName("main").jniLibs.setSrcDirs(emptyList<String>())
        getByName("full").jniLibs.srcDir("src/main/jniLibs")
        getByName("lite").jniLibs.srcDir(layout.buildDirectory.dir("generated/liteJniLibs").get().asFile)
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
            if (!vivoIqoo) {
                excludes += setOf(
                    "lib/arm64-v8a/libk61223.so",
                    "lib/arm64-v8a/libk66127.so",
                    "lib/arm64-v8a/libk61258.so",
                    "lib/arm64-v8a/libk61821p.so"
                )
                if (!wacom61258) {
                    excludes += "lib/arm64-v8a/libk61258w.so"
                    excludes += "lib/arm64-v8a/libk61258WX.so"
                }
            } else {
                excludes += "lib/arm64-v8a/libk61258x.so"
                if (vivo61821)
                    excludes += "lib/arm64-v8a/libk61821x.so"
                else
                    excludes += "lib/arm64-v8a/libk61821p.so"
            }
            if (!wacom) {
                excludes += "lib/arm64-v8a/libk61821w.so"
                excludes += "lib/arm64-v8a/libk61821r.so"
            }
            if (only61821) {
                excludes += setOf(
                    "lib/arm64-v8a/libk61223.so",
                    "lib/arm64-v8a/libk66127.so",
                    "lib/arm64-v8a/libk61258.so",
                    "lib/arm64-v8a/libk61258x.so",
                    "lib/arm64-v8a/libk61258w.so",
                    "lib/arm64-v8a/libk61258WX.so",
                    "lib/arm64-v8a/libk61269.so",
                    "lib/arm64-v8a/libk61238.so",
                    "lib/arm64-v8a/libk66118.so",
                    "lib/arm64-v8a/libk61157.so",
                    "lib/arm64-v8a/libk61821.so",
                    "lib/arm64-v8a/libk61821x.so",
                    "lib/arm64-v8a/libk61821w.so",
                    "lib/arm64-v8a/libk61821r.so"
                )
            }
            keepDebugSymbols.add("**/libk61821.so")
            keepDebugSymbols.add("**/libksud_universal.so")
            keepDebugSymbols.add("**/libk61269.so")
            keepDebugSymbols.add("**/libk61223.so")
            keepDebugSymbols.add("**/libk61258.so")
            keepDebugSymbols.add("**/libk61238.so")
            keepDebugSymbols.add("**/libk66118.so")
            keepDebugSymbols.add("**/libk66127.so")
            keepDebugSymbols.add("**/libk61157.so")
            keepDebugSymbols.add("**/libk61821w.so")
            keepDebugSymbols.add("**/libk61821r.so")
            keepDebugSymbols.add("**/libk61258w.so")
            keepDebugSymbols.add("**/libk61258WX.so")
            keepDebugSymbols.add("**/libsusfs_guard_lkm.so")
            keepDebugSymbols.add("**/libsusfs_guard_lkm_612.so")
            keepDebugSymbols.add("**/libhybridmount.so")
        }
    }
}


/* Lite keeps only the per-kernel runners; the manager ksud comes from the
 * installed manager APK and self-shell/pairing natives are not built. */
val prepareLiteJniLibs = tasks.register<Sync>("prepareLiteJniLibs") {
    from(layout.projectDirectory.dir("src/main/jniLibs"))
    include(
        "arm64-v8a/libk6*.so",
        "arm64-v8a/libsusfs_guard_lkm.so",
        "arm64-v8a/libsusfs_guard_lkm_612.so",
        "arm64-v8a/libhybridmount.so"
    )
    into(layout.buildDirectory.dir("generated/liteJniLibs"))
}
tasks.configureEach {
    if (name.startsWith("mergeLite") && name.endsWith("JniLibFolders")) {
        dependsOn(prepareLiteJniLibs)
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
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("io.github.itoseo:coui:17.0.2")
    implementation("io.github.itoseo:coui-icons:17.0.2")
    implementation("com.mikepenz:aboutlibraries-core:15.2.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:aidl:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("com.github.roro2239:Stellar-API:1.0.3")
    implementation("org.lsposed.libcxx:libcxx:27.0.12077973")
    implementation("io.github.vvb2060.ndk:boringssl:20250114")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.80")
    compileOnly("dev.rikka.hidden:stub:4.4.0")
    implementation("dev.rikka.hidden:compat:4.4.0")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.1")
}
