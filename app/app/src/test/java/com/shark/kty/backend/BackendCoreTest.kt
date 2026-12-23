package com.shark.kty.backend

import com.shark.kty.HistoryStore
import com.shark.kty.backend.adapter.BackendEnv
import com.shark.kty.backend.adapter.ManifestBackendAdapter
import com.shark.kty.backend.bundle.BackendManifest
import com.shark.kty.backend.catalog.BackendRegistry
import com.shark.kty.backend.channel.ShellChannel
import com.shark.kty.backend.manager.InstalledManagerProbe
import com.shark.kty.backend.manager.ManagerCapability
import com.shark.kty.backend.manager.ManagerCatalog
import com.shark.kty.backend.manager.ManagerFamily
import com.shark.kty.backend.manager.ManagerId
import com.shark.kty.backend.manager.ManagerPolicy
import com.shark.kty.backend.manager.ManagerProfile
import com.shark.kty.backend.manager.ManagerResolution
import com.shark.kty.backend.manager.ManagerResolver
import com.shark.kty.backend.manager.ManagerSpec
import com.shark.kty.backend.manager.RootManagerAdapter
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfile
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.BackendStatus
import com.shark.kty.backend.model.DeviceContext
import com.shark.kty.backend.model.ExecutionContext
import com.shark.kty.backend.model.FieldMatcher
import com.shark.kty.backend.model.MatchSpec
import com.shark.kty.backend.runner.BackendRunner
import com.shark.kty.backend.runner.CommandSpec
import com.shark.kty.backend.runner.ProcessResult
import com.shark.kty.backend.verify.RootVerifier
import com.shark.kty.backend.verify.VerifySpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class BackendCoreTest {
    private fun profile(
        id: String,
        release: String,
        context: ExecutionContext = ExecutionContext.SHELL,
        entry: String? = null,
        verify: VerifySpec = VerifySpec(type = "managerLive", requireUid0 = true),
    ) = BackendProfile(
        id = id,
        context = context,
        match = MatchSpec(mapOf("kernelRelease" to FieldMatcher.Exact(setOf(release)))),
        verify = verify,
        entry = entry,
    )

    private fun descriptor(
        id: String,
        profiles: List<BackendProfile>,
        status: BackendStatus = BackendStatus.VERIFIED,
        entry: String = "libshark_backend_$id.so",
    ) = BackendDescriptor(
        schema = 1,
        id = BackendId(id),
        displayName = id,
        status = status,
        entry = entry,
        adapter = null,
        profiles = profiles,
    )

    private fun device(release: String, manufacturer: String = "oneplus") = DeviceContext(
        kernelRelease = release,
        arch = "arm64-v8a",
        sdk = 37,
        manufacturer = manufacturer,
        model = "TEST",
        fingerprint = "test",
    )

    @Test
    fun backendId_validation() {
        assertEquals("cve_2026_143204", BackendId.parse("cve_2026_143204").value)
        assertEquals("custom_demo", BackendId.parse("custom_demo").value)
        assertFalse(BackendId.isValid("cve-2026-143204"))
        assertFalse(BackendId.isValid("custom-Bad"))
        assertFalse(BackendId.isValid("cve_2026"))
    }

    @Test
    fun registry_matches_multiple_and_sorts() {
        val release = "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k"
        val exact = descriptor("cve_2026_143466", listOf(profile("exact", release)))
        val series = descriptor(
            "cve_2026_99490",
            listOf(
                BackendProfile(
                    id = "series",
                    context = ExecutionContext.SHELL,
                    match = MatchSpec(mapOf("kernelSeries" to FieldMatcher.Exact(setOf("6.12.58")))),
                    verify = VerifySpec(type = "managerLive"),
                )
            ),
        )
        val broad = descriptor(
            "custom_broad",
            listOf(
                BackendProfile(
                    id = "broad",
                    context = ExecutionContext.SHELL,
                    match = MatchSpec(mapOf("manufacturer" to FieldMatcher.Exact(setOf("vivo"), ignoreCase = true))),
                    verify = VerifySpec(type = "managerLive"),
                )
            ),
        )
        val registry = BackendRegistry(listOf(series, broad, exact))
        val matches = registry.match(device(release, "vivo"))
        assertEquals(listOf("exact", "series", "broad"), matches.map { it.profile.id })
        assertEquals(2, registry.match(device("6.12.58-other", "vivo")).size)
        assertEquals(0, registry.match(device("6.12.69-other", "oneplus")).size)
    }

    @Test
    fun registry_excludes_research_and_candidate() {
        val research = descriptor("cve_2026_145930", emptyList(), status = BackendStatus.RESEARCH)
        val candidate = descriptor("cve_2026_99233", emptyList(), status = BackendStatus.CANDIDATE)
        val registry = BackendRegistry(listOf(research, candidate))
        assertTrue(registry.all().isEmpty())
    }

    private fun managerAdapter(
        supportLateLoad: Boolean = true,
    ): RootManagerAdapter = object : RootManagerAdapter {
        override val family: ManagerFamily = ManagerFamily.KSU
        override suspend fun resolve(
            profile: ManagerProfile,
            device: DeviceContext,
            channel: ShellChannel?,
        ): ManagerSpec = ManagerSpec(
            id = profile.id,
            family = profile.family,
            displayName = profile.displayName,
            packageName = profile.packageName,
            apkPath = "/tmp/${profile.packageName}/base.apk",
            nativeLibDir = "/tmp/${profile.packageName}/lib/arm64",
            ksudPath = "/tmp/${profile.packageName}/lib/arm64/libksud.so",
            moduleName = "kernelsu",
            legacyToken = profile.legacyToken,
            kmi = "android16-6.12",
            capabilities = if (supportLateLoad) setOf(ManagerCapability.KSU_LATE_LOAD) else emptySet(),
        )
    }

    private fun resolver(installed: Set<String>, supportLateLoad: Boolean = true): ManagerResolver {
        val profiles = listOf(
            ManagerCatalog.byId("ksu")!!,
            ManagerCatalog.byId("ksu.fina")!!,
            ManagerCatalog.byId("ksu.next")!!,
            ManagerCatalog.byId("ksu.yuki")!!,
        )
        return ManagerResolver(
            profiles = profiles,
            adapters = mapOf(ManagerFamily.KSU to managerAdapter(supportLateLoad)),
            installedProbe = InstalledManagerProbe { it.id.value in installed },
        )
    }

    private val policy = ManagerPolicy(
        required = true,
        supported = listOf("ksu", "ksu.fina", "ksu.next"),
        default = "ksu.fina",
    )

    @Test
    fun managerResolver_selection_order() = runBlocking {
        val device = device("6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k")
        val preferred = resolver(setOf("ksu.fina", "ksu.next")).resolve(
            policy, "ksu.next", device, null, null,
        )
        assertEquals("ksu.next", (preferred as ManagerResolution.Resolved).spec.id.value)

        val fallbackDefault = resolver(setOf("ksu.fina", "ksu.next")).resolve(
            policy, "ksu", device, null, null,
        )
        assertEquals("ksu.fina", (fallbackDefault as ManagerResolution.Resolved).spec.id.value)

        val firstSupported = resolver(setOf("ksu.next")).resolve(
            policy, null, device, null, null,
        )
        assertEquals("ksu.next", (firstSupported as ManagerResolution.Resolved).spec.id.value)

        val missing = resolver(emptySet()).resolve(policy, null, device, null, null)
        assertEquals("MANAGER_MISSING", (missing as ManagerResolution.Failed).code)

        val mismatch = resolver(setOf("ksu.yuki")).resolve(policy, null, device, null, null)
        assertEquals("MANAGER_MISMATCH", (mismatch as ManagerResolution.Failed).code)
    }

    @Test
    fun managerResolver_vivo_requires_late_load_capability() = runBlocking {
        val vivo = device(
            "6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k",
            manufacturer = "vivo",
        )
        val noCapability = resolver(setOf("ksu.fina"), supportLateLoad = false).resolve(
            policy, "ksu.fina", vivo, "ksu_late_load", null,
        )
        assertEquals(
            "MANAGER_LATE_LOAD_UNAVAILABLE",
            (noCapability as ManagerResolution.Failed).code,
        )
        val noPolicy = resolver(setOf("ksu.fina")).resolve(
            policy, "ksu.fina", vivo, null, null,
        )
        assertEquals(
            "MANAGER_LATE_LOAD_UNAVAILABLE",
            (noPolicy as ManagerResolution.Failed).code,
        )
        val ok = resolver(setOf("ksu.fina")).resolve(
            policy, "ksu.fina", vivo, "ksu_late_load", null,
        )
        assertTrue(ok is ManagerResolution.Resolved)
    }

    @Test
    fun managerResolver_vivo_allows_legacy_prebound() = runBlocking {
        val vivo = device(
            "6.12.81-android16-6-gc3e244f20fca-abogki576505657-4k",
            manufacturer = "vivo",
        )
        val ok = resolver(setOf("ksu.fina"), supportLateLoad = false).resolve(
            policy, "ksu.fina", vivo, "legacy_prebound", null,
        )
        assertTrue(ok is ManagerResolution.Resolved)
    }

    @Test
    fun legacyEnvMapper_maps_per_backend() {
        val manager = ManagerSpec(
            id = ManagerId("ksu.fina"),
            family = ManagerFamily.KSU,
            displayName = "FinaSU",
            packageName = "me.yuki.fina",
            apkPath = "/apk",
            nativeLibDir = "/lib",
            ksudPath = "/lib/libksud.so",
            moduleName = "kernelsu",
            legacyToken = "finasu",
            kmi = "android17-6.18-kg5",
            capabilities = setOf(ManagerCapability.KSU_LATE_LOAD),
        )
        val mapper = com.shark.kty.backend.manager.ManagerLegacyEnvMapper
        assertEquals("finasu", mapper.map(BackendId("cve_2026_98260"), manager)["PYB110_MANAGER"])
        assertEquals("me.yuki.fina", mapper.map(BackendId("cve_2026_99490"), manager)["CHAIN_MANAGER"])
        assertEquals("me.yuki.fina", mapper.map(BackendId("cve_2026_143204"), manager)["KSU_PACKAGE"])
        assertEquals("me.yuki.fina", mapper.map(BackendId("cve_2026_143466"), manager)["UAR_MANAGER"])
        assertEquals("me.yuki.fina", mapper.map(BackendId("cve_2026_97935"), manager)["UAR_MANAGER"])
        assertEquals("me.yuki.fina", mapper.map(BackendId("cve_2026_99491"), manager)["CVE99491_KSU_MANAGER"])
    }

    @Test
    fun manifestAdapter_buildsCommandSpec_forNativeEntry() = runBlocking {
        val tmp = Files.createTempDirectory("shark-backend-test").toFile()
        val native = File(tmp, "native").apply { mkdirs() }
        val data = File(tmp, "data").apply { mkdirs() }
        val files = File(tmp, "files").apply { mkdirs() }
        val release = "6.12.58-test"
        val descriptor = descriptor(
            "cve_2026_98260",
            listOf(profile("k6_12_58", release, entry = "libshark_backend_cve_2026_98260.so")),
        )
        val adapter = ManifestBackendAdapter(descriptor)
        val request = BackendRequest(
            backend = descriptor,
            profile = descriptor.profiles.first(),
            device = device(release),
            manager = null,
            shellChannel = null,
            dataDir = data,
            nativeDir = native,
            appFilesDir = files,
        )
        val spec = adapter.buildCommand(request)
        assertEquals(
            File(native, "libshark_backend_cve_2026_98260.so").absolutePath,
            spec.argv.first(),
        )
        assertEquals("cve_2026_98260", spec.env["SHARK_BACKEND_ID"])
        assertEquals("shell", spec.env["SHARK_BACKEND_CONTEXT"])
        assertEquals(ExecutionContext.SHELL, spec.context)
    }

    private class FakeRunner(
        private val reply: (CommandSpec) -> ProcessResult,
    ) : BackendRunner() {
        override suspend fun run(
            spec: CommandSpec,
            channel: ShellChannel?,
            onLine: (String) -> Unit,
        ): ProcessResult {
            val result = reply(spec)
            result.lines.forEach(onLine)
            return result
        }
    }

    private fun verifyRequest(release: String = "6.12.58-test"): BackendRequest {
        val tmp = Files.createTempDirectory("shark-verify-test").toFile()
        val descriptor = descriptor(
            "cve_2026_98260",
            listOf(profile("p", release)),
        )
        return BackendRequest(
            backend = descriptor,
            profile = descriptor.profiles.first(),
            device = device(release),
            manager = ManagerSpec(
                id = ManagerId("ksu"),
                family = ManagerFamily.KSU,
                displayName = "KernelSU",
                packageName = "me.weishu.kernelsu",
                apkPath = "/apk",
                nativeLibDir = "/lib",
                ksudPath = "/lib/libksud.so",
                moduleName = "kernelsu",
                legacyToken = "kernelsu",
                kmi = "android17-6.18-kg5",
                capabilities = setOf(ManagerCapability.KSU_LATE_LOAD),
            ),
            shellChannel = null,
            dataDir = File(tmp, "data"),
            nativeDir = File(tmp, "native"),
            appFilesDir = File(tmp, "files"),
        )
    }

    @Test
    fun rootVerifier_manager_live_and_uid0() = runBlocking {
        val runner = FakeRunner { spec ->
            when {
                spec.argv.joinToString(" ").contains("/proc/modules") ->
                    ProcessResult(0, listOf("kernelsu 1234 0 - Live 0x0 (O)"))
                spec.argv.joinToString(" ").contains("debug su") ->
                    ProcessResult(0, listOf("0"))
                else -> ProcessResult(1, listOf("no"))
            }
        }
        val verifier = RootVerifier(runner)
        val ok = verifier.verify(
            VerifySpec(type = "managerLive", requireUid0 = true),
            verifyRequest(),
        )
        assertTrue(ok.ok)
        assertEquals("OK", ok.code)
    }

    @Test
    fun rootVerifier_rejects_exit_zero_without_root() = runBlocking {
        val runner = FakeRunner { ProcessResult(0, listOf("finished")) }
        val verifier = RootVerifier(runner)
        val result = verifier.verify(
            VerifySpec(type = "managerLive", requireUid0 = true),
            verifyRequest(),
        )
        assertFalse(result.ok)
        assertEquals("ROOT_UNVERIFIED", result.code)
    }

    @Test
    fun rootVerifier_uid0_failure() = runBlocking {
        val runner = FakeRunner { spec ->
            if (spec.argv.joinToString(" ").contains("debug su")) {
                ProcessResult(0, listOf("2000"))
            } else {
                ProcessResult(0, emptyList())
            }
        }
        val verifier = RootVerifier(runner)
        val result = verifier.verify(VerifySpec(type = "uid0"), verifyRequest())
        assertFalse(result.ok)
        assertEquals("ROOT_UNVERIFIED", result.code)
    }

    @Test
    fun research_145930_is_isolated_from_release() {
        val repo = File("../../")
        assertFalse(File(repo, "backends/cve_2026_145930").exists())
        val researchDir = File(repo, "research")
        if (researchDir.isDirectory) {
            assertTrue(File(researchDir, "backends/cve_2026_145930/backend.json").isFile)
        }
        assertFalse(File(repo, "backends/cve_2026_99233").exists())
        val index = File("build/generated/sharkAssets/backends/backend_index.json")
        if (index.isFile) {
            assertFalse(index.readText().contains("145930"))
            assertFalse(index.readText().contains("99233"))
        }
    }

    @Test
    fun bundleLoader_filters_unreferenced_ksyms() {
        val loader = com.shark.kty.backend.bundle.BackendBundleLoader
        assertTrue(loader.shouldExtractPath("", emptySet()))
        assertTrue(loader.shouldExtractPath("backend.json", emptySet()))
        assertTrue(loader.shouldExtractPath("files/ksyms_raw.txt", emptySet()))
        assertTrue(loader.shouldExtractPath("files/profiles/foo.json", emptySet()))
        assertFalse(loader.shouldExtractPath("files/ksyms", emptySet()))
        assertFalse(loader.shouldExtractPath("files/ksyms/g3977.txt", emptySet()))
        val needed = setOf("ksyms/gdf8d34.txt")
        assertTrue(loader.shouldExtractPath("files/ksyms", needed))
        assertTrue(loader.shouldExtractPath("files/ksyms/gdf8d34.txt", needed))
        assertFalse(loader.shouldExtractPath("files/ksyms/g3977.txt", needed))
        assertTrue(loader.shouldExtractPath("files/ksyms/g3977.txt", null))
    }

    @Test
    fun release_manifests_parse_and_keep_vivo_late_load() {
        val root = File("../../backends")
        val dirs = root.listFiles { f -> f.isDirectory && f.name != "_template" }!!.sortedBy { it.name }
        val descriptors = dirs.map { dir ->
            BackendManifest.parse(org.json.JSONObject(File(dir, "backend.json").readText()))
        }
        assertEquals(
            listOf(
                "cve_2026_143204",
                "cve_2026_143466",
                "cve_2026_97935",
                "cve_2026_98260",
                "cve_2026_99490",
                "cve_2026_99491",
            ),
            descriptors.map { it.id.value },
        )
        assertTrue(descriptors.all { it.status == BackendStatus.VERIFIED })
        assertEquals(28, descriptors.first { it.id.value == "cve_2026_98260" }.profiles.size)
        for (descriptor in descriptors) {
            for (profile in descriptor.profiles) {
                val vivo = (profile.match.fields["manufacturer"] as? FieldMatcher.Exact)
                    ?.values?.any { it.equals("vivo", ignoreCase = true) } == true
                if (vivo) {
                    val legacyAllowed =
                        descriptor.id.value == "cve_2026_98260" &&
                            profile.id == "k6_12_81_gc3e244"
                    assertEquals(
                        "${descriptor.id}/${profile.id}",
                        if (legacyAllowed) "legacy_prebound" else "ksu_late_load",
                        profile.loadPolicy,
                    )
                }
            }
        }
    }

    @Test
    fun profileMatch_displayLabel_isCompact() {
        fun descriptor(id: String) = BackendManifest.parse(
            org.json.JSONObject(File("../../backends/$id/backend.json").readText()),
        )
        fun match(backend: String, profile: String): BackendProfileMatch {
            val d = descriptor(backend)
            return BackendProfileMatch(d, d.profiles.first { it.id == profile }, 1)
        }
        assertEquals(
            "2026-98260 · g3977f",
            match("cve_2026_98260", "k6_18_21_g3977f").displayLabel,
        )
        assertEquals(
            "2026-98260 · 6.6.127",
            match("cve_2026_98260", "k6_6_127").displayLabel,
        )
        assertEquals(
            "2026-99491 · gdf8d34",
            match("cve_2026_99491", "k6_12_58_gdf8d34_w61258").displayLabel,
        )
        assertEquals(
            "2026-98260 · g284297 555938958",
            match("cve_2026_98260", "k6_18_21_g284297_555938958").displayLabel,
        )
        assertEquals(
            "CVE-2026-98260 · k6_18_21_g3977f",
            match("cve_2026_98260", "k6_18_21_g3977f").label,
        )
    }

    @Test
    fun release_manifests_match_expected_devices() {
        val root = File("../../backends")
        val descriptors = root.listFiles { f -> f.isDirectory && f.name != "_template" }!!
            .sortedBy { it.name }
            .map { BackendManifest.parse(org.json.JSONObject(File(it, "backend.json").readText())) }
        val registry = BackendRegistry(descriptors)
        fun ids(release: String, manufacturer: String) = registry.match(device(release, manufacturer))
            .map { it.backend.id.value }
            .distinct()
            .sorted()

        assertEquals(
            listOf(
                "cve_2026_143204", "cve_2026_143466", "cve_2026_97935",
                "cve_2026_99490", "cve_2026_99491",
            ),
            ids("6.12.58-android16-6-gdf8d34cadbf7-abogki584560711-4k", "vivo"),
        )
        assertEquals(
            listOf("cve_2026_143204", "cve_2026_99491"),
            ids("6.18.21-android17-5-g5489049a8442-ab16881216-4k", "oneplus"),
        )
        assertEquals(
            listOf("cve_2026_98260", "cve_2026_99490", "cve_2026_99491"),
            ids("6.18.21-android17-5-g7fcbffcad3e1-ab16353812-4k", "oneplus"),
        )
        assertEquals(
            listOf("cve_2026_99491"),
            ids("6.12.69-android16-6-gb1d12d482d76-ab16966461-4k", "oneplus"),
        )
        assertEquals(
            listOf("cve_2026_98260"),
            ids("6.12.23-android16-5-g41f4cb1fa7c7-abogki465038634-4k", "vivo"),
        )
        assertEquals(
            listOf("cve_2026_98260"),
            ids("6.18.21-android17-5-g3977fbeb3462-abogki563184321-4k", "vivo"),
        )
    }

    @Test
    fun release_profiles_reference_existing_kallsyms_assets() {
        val root = File("../../backends")
        val descriptors = root.listFiles { f -> f.isDirectory && f.name != "_template" }!!
            .sortedBy { it.name }
            .map { BackendManifest.parse(org.json.JSONObject(File(it, "backend.json").readText())) }
        for (descriptor in descriptors) {
            for (profile in descriptor.profiles) {
                val ksyms = profile.env["PYB110_KSYMS_RAW"] ?: continue
                val relative = ksyms.removePrefix("\${dataDir}/files/ksyms/")
                assertTrue(
                    "${descriptor.id.value}/${profile.id}: $ksyms",
                    File(root, "${descriptor.id.value}/files/ksyms/$relative").isFile,
                )
            }
        }
        val gateBackend = descriptors.first { it.id.value == "cve_2026_98260" }
        assertTrue(gateBackend.profiles.all { it.args == listOf("run") })
        assertEquals(
            listOf("cve_2026_98260/k6_12_81_gc3e244"),
            descriptors.flatMap { descriptor ->
                descriptor.profiles
                    .filter { it.loadPolicy == "legacy_prebound" }
                    .map { "${descriptor.id.value}/${it.id}" }
            },
        )
        assertEquals(
            "legacy_prebound",
            gateBackend.profiles.first { it.id == "k6_12_81_gc3e244" }.loadPolicy,
        )
        assertTrue(
            descriptors.first { it.id.value == "cve_2026_99491" }
                .profiles.any { it.id == "k6_12_58_gdf8d34_w61258" },
        )
        assertTrue(
            descriptors.first { it.id.value == "cve_2026_99490" }
                .profiles.any { it.id == "k6_18_21_g7fcbff_p3" },
        )
    }

    @Test
    fun backendEnv_shellContextUsesShellWritablePaths() {
        val descriptor = BackendManifest.parse(
            org.json.JSONObject(File("../../backends/cve_2026_98260/backend.json").readText()),
        )
        val profile = descriptor.profiles.first { it.context == ExecutionContext.SHELL }
        val staged = File("/data/local/tmp/shark_backend/test")
        val env = BackendEnv.base(
            BackendRequest(
                backend = descriptor,
                profile = profile,
                device = device((profile.match.fields["kernelRelease"] as FieldMatcher.Exact).values.first()),
                dataDir = staged,
                nativeDir = File("/native"),
                appFilesDir = staged,
            ),
        )
        assertEquals("/data/local/tmp", env["TMPDIR"])
        assertEquals(staged.absolutePath, env["SHARK_BACKEND_DATA_DIR"])
        assertTrue(env["SHARK_BACKEND_RESULT"]!!.startsWith("/data/local/tmp/shark_result_"))
    }

    @Test
    fun release_adapters_build_commands() = runBlocking {
        val root = File("../../backends")
        val descriptors = root.listFiles { f -> f.isDirectory && f.name != "_template" }!!
            .sortedBy { it.name }
            .map { BackendManifest.parse(org.json.JSONObject(File(it, "backend.json").readText())) }
        val manager = ManagerSpec(
            id = ManagerId("ksu.fina"),
            family = ManagerFamily.KSU,
            displayName = "FinaSU",
            packageName = "me.yuki.fina",
            apkPath = "/apk",
            nativeLibDir = "/lib",
            ksudPath = "/lib/libksud.so",
            moduleName = "kernelsu",
            legacyToken = "finasu",
            kmi = "android16-6.12",
            capabilities = setOf(ManagerCapability.KSU_LATE_LOAD),
        )
        for (descriptor in descriptors) {
            val tmp = Files.createTempDirectory("shark-adapter-${descriptor.id.value}").toFile()
            val adapter = Class.forName(descriptor.adapter!!)
                .getDeclaredConstructor(BackendDescriptor::class.java)
                .newInstance(descriptor) as com.shark.kty.backend.adapter.BackendAdapter
            for (profile in descriptor.profiles) {
                val release = (profile.match.fields["kernelRelease"] as FieldMatcher.Exact)
                    .values.first()
                val request = BackendRequest(
                    backend = descriptor,
                    profile = profile,
                    device = device(release),
                    manager = manager,
                    shellChannel = null,
                    dataDir = File(tmp, "data").apply { mkdirs() },
                    nativeDir = File(tmp, "native").apply { mkdirs() },
                    appFilesDir = File(tmp, "files").apply { mkdirs() },
                )
                val spec = adapter.buildCommand(request)
                assertTrue("${descriptor.id.value}/${profile.id}", spec.argv.isNotEmpty())
                assertEquals(descriptor.id.value, spec.env["SHARK_BACKEND_ID"])
                assertEquals(profile.id, spec.env["SHARK_BACKEND_PROFILE"])
                if (descriptor.id.value in setOf(
                        "cve_2026_98260", "cve_2026_99490", "cve_2026_99491",
                    )) {
                    assertEquals(profile.loadPolicy, spec.env["PYB110_LOAD_POLICY"])
                }
                assertTrue(spec.timeoutMs > 0)
                if ((profile.entry ?: descriptor.entry).endsWith(".sh")) {
                    assertEquals(descriptor.id.value, "/system/bin/sh", spec.argv.first())
                } else {
                    assertTrue(
                        "${descriptor.id.value}/${profile.id}: ${spec.argv.first()}",
                        spec.argv.first().startsWith(request.nativeDir.absolutePath),
                    )
                }
            }
        }
    }

    @Test
    fun legacy_architecture_tokens_absent_from_business_sources() {
        val sources = File("src/main/java/com/shark/kty")
        val banned = listOf(
            "BuildConfig." + "LITE",
            "SHARK_" + "LITE",
            "Shark " + "Lite",
            "ManagerKind." + "DYNAMIC",
            "Shark" + "Shell",
            "PrivBackend." + "SELF",
        )
        sources.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java") }.forEach { file ->
            val text = file.readText()
            for (token in banned) {
                assertFalse("$token found in ${file.path}", text.contains(token))
            }
        }
    }
}
