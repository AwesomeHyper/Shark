package com.shark.kty

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.shark.kty.backend.BackendController
import com.shark.kty.backend.BackendOptions
import com.shark.kty.backend.adapter.LegacyPayloadPolicy
import com.shark.kty.backend.catalog.BackendCatalog
import com.shark.kty.backend.channel.ShellChannels
import com.shark.kty.backend.manager.ManagerCatalog
import com.shark.kty.backend.manager.ManagerProfile
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.DeviceContextFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import roro.stellar.Stellar
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

internal enum class AppRoute { MAIN, EXTRAS, MANUAL, LICENSES }

internal enum class AppTab(val label: String) {
    HOME("首页"),
    LOGS("日志"),
    HISTORY("历史"),
    ABOUT("关于"),
}

internal data class LicenseText(
    val name: String,
    val url: String?,
    val content: String? = null,
    val asset: String? = null,
)

internal data class LicenseItem(
    val name: String,
    val version: String? = null,
    val author: String? = null,
    val website: String? = null,
    val licenses: List<LicenseText> = emptyList(),
)

internal data class LocalLicense(
    val title: String,
    val summary: String,
    val licenseName: String,
    val asset: String,
    val url: String?,
)

internal val localLicenses: List<LocalLicense> = buildList {
    add(
        LocalLicense(
            "Shark（本项目）",
            "项目自研代码",
            "GPL-3.0",
            "licenses/GPL-3.0.txt",
            "https://www.gnu.org/licenses/gpl-3.0.html",
        ),
    )
    add(
        LocalLicense(
            "NOTICE",
            "第三方来源、署名与声明",
            "NOTICE",
            "licenses/NOTICE.txt",
            null,
        ),
    )
    add(
        LocalLicense(
            "SUSFS guard / Hybrid Mount",
            "随 App 分发的内核模块",
            "GPL-2.0",
            "licenses/GPL-2.0.txt",
            "https://www.gnu.org/licenses/old-licenses/gpl-2.0.html",
        ),
    )
    add(
        LocalLicense(
            "Stellar API",
            "外部 Shell 通道（shell.stellar）",
            "MPL-2.0",
            "licenses/MPL-2.0.txt",
            "https://github.com/roro2239/Stellar",
        ),
    )
    add(
        LocalLicense(
            "Shizuku（协议与 Provider）",
            "IShizukuService/Provider binder 投递机制",
            "Apache-2.0",
            "licenses/Apache-2.0.txt",
            "https://github.com/RikkaApps/Shizuku",
        ),
    )
    add(
        LocalLicense(
            "AzirX1337 CVE-2026-98260",
            "MIT 许可的参考实现",
            "MIT",
            "licenses/MIT.txt",
            "https://github.com/AzirX1337/CVE-2026-98260-OnePlus16-PYB110-Jailbreak",
        ),
    )
    add(
        LocalLicense(
            "YuKongA CVE-2026-98260",
            "MIT 许可的参考实现",
            "MIT",
            "licenses/MIT.txt",
            "https://github.com/YuKongA/CVE-2026-98260",
        ),
    )
    add(
        LocalLicense(
            "CVE 提权后端",
            "CVE-2026-98260 / 99490 / 99491 / 143204 / 143466 / 97935 工作副本",
            "GPL-2.0 / MPL-2.0 / MIT",
            "licenses/NOTICE.txt",
            null,
        ),
    )
}

private fun Library.toLicenseItem(): LicenseItem = LicenseItem(
    name = name,
    version = artifactVersion,
    author = developers.joinToString(", ") { it.name.orEmpty() }
        .ifBlank { organization?.name.orEmpty() },
    website = website,
    licenses = licenses.map { LicenseText(it.name, it.url, it.licenseContent) },
)

internal sealed interface MainUiEvent {
    data class ShowToast(val message: String, val long: Boolean = false) : MainUiEvent
    data class LaunchManager(val managerId: String) : MainUiEvent
    data class InstallApk(val file: File) : MainUiEvent
    data class ShareFile(val file: File, val subject: String) : MainUiEvent
}

private data class QueuedLog(
    val stamped: String,
    val entry: SharkLogEntry?,
    val isDiag: Boolean,
    val flushDiag: Boolean,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val pybPrefs = app.getSharedPreferences("pyb110", Context.MODE_PRIVATE)
    private val backendPrefs = app.getSharedPreferences("shark_backend", Context.MODE_PRIVATE)
    private val controller by lazy { BackendController(app) }

    private val _events = MutableSharedFlow<MainUiEvent>(extraBufferCapacity = 16)
    internal val events = _events.asSharedFlow()

    val logs = mutableStateListOf<SharkLogLine>()
    private var nextLogId = 0L
    private val diagLines = mutableListOf<String>()
    private val pendingLogs = ConcurrentLinkedQueue<QueuedLog>()
    private val drainScheduled = AtomicBoolean(false)
    private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)

    var busy by mutableStateOf(false)
        private set
    var authorized by mutableStateOf(false)
        private set
    var binderReady by mutableStateOf(false)
        private set
    var channelLabel by mutableStateOf("Stellar")
        private set
    var ksuActive by mutableStateOf(false)
        private set
    var exploit by mutableStateOf<BackendProfileMatch?>(null)
        private set
    var backendChoices by mutableStateOf(listOf<BackendProfileMatch>())
        private set
    var manager by mutableStateOf(ManagerCatalog.byId("ksu")!!)
        private set
    var kernelVersion by mutableStateOf("未知")
        private set
    var deviceModel by mutableStateOf("未知")
        private set
    var selinuxText by mutableStateOf("未知")
        private set
    var antiRootGuard by mutableStateOf(true)
        private set
    var softRebootAfter by mutableStateOf(false)
        private set
    var softRebootDelayMin by mutableIntStateOf(0)
        private set
    var cleanModulesAfter by mutableStateOf(false)
        private set
    val softRebootDelays = listOf(0, 1, 2, 3)
    var unloadGuard by mutableStateOf(true)
        private set
    var susfsSupport by mutableStateOf(false)
        private set
    var vfsSupport by mutableStateOf(false)
        private set
    var chaseRetry by mutableStateOf(true)
        private set

    var selectedTabIndex by mutableIntStateOf(0)
    internal val backStack = mutableStateListOf(AppRoute.MAIN)

    var legalAccepted by mutableStateOf(false)
        private set
    var historyEntries by mutableStateOf(listOf<HistoryEntry>())
        private set
    var historyDetail by mutableStateOf<HistoryEntry?>(null)
        private set
    var historyDetailText by mutableStateOf("")
        private set
    var deleteHistoryTarget by mutableStateOf<HistoryEntry?>(null)
        private set
    var pendingUpdate by mutableStateOf<UpdateInfo?>(null)
        private set
    var updateDialogVisible by mutableStateOf(false)
        private set
    var updateDownloading by mutableStateOf(false)
        private set
    var updateProgress by mutableFloatStateOf(0f)
        private set
    var updateError by mutableStateOf<String?>(null)
        private set
    var pendingApk by mutableStateOf<File?>(null)
        private set
    internal var aboutLicense by mutableStateOf<LicenseItem?>(null)
    var showDonate by mutableStateOf(false)

    internal var libraryItems by mutableStateOf<List<LicenseItem>>(emptyList())
        private set
    var licensesLoaded by mutableStateOf(false)
        private set

    private var softRebootJob: Job? = null
    private var statusRefreshJob: Job? = null
    private val statusRefreshPending = AtomicBoolean(false)
    private var autoUpdateChecked = false

    private val licenseTextCache = ConcurrentHashMap<String, String>()
    private val qrBitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == REQ_SHIZUKU) onPermissionResult(result == PackageManager.PERMISSION_GRANTED)
    }
    private val binderListener = Shizuku.OnBinderReceivedListener {
        onBinderStateChanged(shouldRefreshStatus = true)
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        onBinderStateChanged(shouldRefreshStatus = false)
    }
    private val stellarPermissionListener = Stellar.OnRequestPermissionResultListener { code, allowed, _ ->
        if (code == REQ_SHIZUKU) onPermissionResult(allowed)
    }
    private val stellarBinderListener = Stellar.OnBinderReceivedListener {
        onBinderStateChanged(shouldRefreshStatus = true)
    }
    private val stellarBinderDeadListener = Stellar.OnBinderDeadListener {
        onBinderStateChanged(shouldRefreshStatus = false)
    }

    init {
        antiRootGuard = true
        unloadGuard = true
        softRebootAfter = pybPrefs.getBoolean("soft_reboot_after", false)
        softRebootDelayMin = pybPrefs.getInt("soft_reboot_delay_min", 0)
        cleanModulesAfter = pybPrefs.getBoolean("clean_modules_after", false)
        susfsSupport = pybPrefs.getBoolean("susfs_support", false)
        vfsSupport = pybPrefs.getBoolean("vfs_support", false)
        legalAccepted = pybPrefs.getBoolean("legal_accepted", false)
        chaseRetry = pybPrefs.getBoolean("chase_retry", false)

        val savedManager = backendPrefs.getString("manager_id", null)
        manager = ManagerCatalog.byId(savedManager ?: "") ?: ManagerCatalog.byId("ksu")!!
        kernelVersion = DeviceInfo.kernelRelease()
        deviceModel = DeviceInfo.fastFallbackDeviceName()

        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Stellar.addRequestPermissionResultListener(stellarPermissionListener)
        Stellar.addBinderReceivedListenerSticky(stellarBinderListener)
        Stellar.addBinderDeadListener(stellarBinderDeadListener)

        onBinderStateChanged(shouldRefreshStatus = false)
        loadStartupDataAsync()
        refreshDeviceStatusAsync()
    }

    private fun loadStartupDataAsync() {
        val savedBackend = backendPrefs.getString("backend_id", null)
        val savedProfile = backendPrefs.getString("profile_id", null)
        val managerId = manager.id.value
        val hasSavedChase = pybPrefs.contains("chase_retry")

        viewModelScope.launch {
            val (choices, resolvedName, device) = withContext(Dispatchers.IO) {
                val ctx = DeviceContextFactory.current(managerId)
                val matched = BackendCatalog.matches(app, ctx)
                val name = DeviceInfo.resolveDeviceName()
                Triple(matched, name, ctx)
            }
            kernelVersion = device.kernelRelease
            deviceModel = resolvedName
            backendChoices = choices
            val selected = choices.firstOrNull {
                it.backend.id.value == savedBackend && it.profile.id == savedProfile
            } ?: choices.firstOrNull()
            exploit = selected
            if (!hasSavedChase && selected != null) {
                chaseRetry = LegacyPayloadPolicy.defaultChaseRetry(
                    selected.backend.id,
                    device.kernelRelease,
                    device,
                )
            }
        }
    }

    private fun onBinderStateChanged(shouldRefreshStatus: Boolean) {
        val current = ShellChannels.current()
        binderReady = current != null
        channelLabel = current?.label ?: "Stellar"
        authorized = current?.isGranted() == true
        if (shouldRefreshStatus && binderReady) {
            refreshDeviceStatusAsync()
        }
    }

    fun probeBackend() {
        onBinderStateChanged(shouldRefreshStatus = true)
    }

    private fun onPermissionResult(ok: Boolean) {
        val current = ShellChannels.current()
        binderReady = current != null
        channelLabel = current?.label ?: "Stellar"
        authorized = ok
        addLog(if (ok) "$channelLabel authorized" else "permission denied")
        if (ok) refreshDeviceStatusAsync()
    }

    fun refreshDeviceStatusAsync() {
        if (statusRefreshJob?.isActive == true) {
            statusRefreshPending.set(true)
            return
        }
        statusRefreshJob = viewModelScope.launch {
            do {
                statusRefreshPending.set(false)
                val hasChannel = ShellChannels.current() != null
                val (se, active) = withContext(Dispatchers.IO) {
                    val selinux = DeviceInfo.mapSelinux(DeviceInfo.selinuxRaw())
                    val ksu = if (hasChannel) controller.isManagerLive() else ksuActive
                    selinux to ksu
                }
                selinuxText = se
                if (hasChannel) ksuActive = active
            } while (statusRefreshPending.get())
        }
    }

    fun checkForUpdatesOnStart() {
        if (autoUpdateChecked || updateDialogVisible || updateDownloading) return
        autoUpdateChecked = true
        viewModelScope.launch {
            when (val result = runCatching { UpdateChecker.check(app) }.getOrNull()) {
                is UpdateCheckResult.Available -> {
                    if (!updateDialogVisible) {
                        pendingUpdate = result.info
                        pendingApk = null
                        updateError = null
                        updateDialogVisible = true
                    }
                }
                else -> Unit
            }
        }
    }

    fun checkForUpdatesManually() {
        if (updateDownloading) return
        _events.tryEmit(MainUiEvent.ShowToast("正在检查更新…"))
        viewModelScope.launch {
            when (val result = runCatching { UpdateChecker.check(app) }.getOrNull()) {
                is UpdateCheckResult.Available -> {
                    pendingUpdate = result.info
                    pendingApk = null
                    updateError = null
                    updateDialogVisible = true
                }
                UpdateCheckResult.UpToDate -> {
                    _events.tryEmit(MainUiEvent.ShowToast("已是最新版本"))
                }
                else -> {
                    _events.tryEmit(MainUiEvent.ShowToast("检查更新失败，请稍后重试"))
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        if (!updateDownloading) updateDialogVisible = false
    }

    fun onUpdateConfirmClick(info: UpdateInfo) {
        val ready = pendingApk
        if (ready != null) {
            _events.tryEmit(MainUiEvent.InstallApk(ready))
            return
        }
        if (updateDownloading) return
        updateDownloading = true
        updateError = null
        updateProgress = 0f
        viewModelScope.launch {
            val result = runCatching {
                UpdateChecker.download(app, info) { p -> updateProgress = p }
            }
            updateDownloading = false
            result.onSuccess { file ->
                if (!UpdateChecker.verifySignature(app, file)) {
                    file.delete()
                    updateError = "安装包签名与当前应用不一致"
                } else {
                    pendingApk = file
                    _events.tryEmit(MainUiEvent.InstallApk(file))
                }
            }.onFailure {
                updateError = it.message ?: "下载失败"
            }
        }
    }

    fun onApkInstallerLaunched() {
        updateDialogVisible = false
    }

    fun reportUpdateError(message: String) {
        updateError = message
    }

    internal fun pushRoute(route: AppRoute) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun popRoute() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun acceptLegal() {
        legalAccepted = true
        pybPrefs.edit().putBoolean("legal_accepted", true).apply()
    }

    fun refreshHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val entries = HistoryStore.list(app)
            withContext(Dispatchers.Main) { historyEntries = entries }
        }
    }

    fun openHistoryDetail(entry: HistoryEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            val text = HistoryStore.read(app, entry.fileName)
            withContext(Dispatchers.Main) {
                historyDetailText = text
                historyDetail = entry
            }
        }
    }

    fun dismissHistoryDetail() {
        historyDetail = null
    }

    fun requestDeleteHistory(entry: HistoryEntry) {
        deleteHistoryTarget = entry
    }

    fun dismissDeleteHistoryConfirm() {
        deleteHistoryTarget = null
    }

    fun confirmDeleteHistory() {
        val target = deleteHistoryTarget ?: return
        deleteHistoryTarget = null
        viewModelScope.launch(Dispatchers.IO) {
            HistoryStore.delete(app, target.fileName)
            val entries = HistoryStore.list(app)
            withContext(Dispatchers.Main) {
                if (historyDetail?.fileName == target.fileName) {
                    historyDetail = null
                }
                historyEntries = entries
            }
        }
    }

    fun shareHistory(entry: HistoryEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            val text = HistoryStore.read(app, entry.fileName)
            val dir = File(app.cacheDir, "export").apply { mkdirs() }
            val out = File(dir, entry.fileName)
            runCatching { out.writeText(text) }.onFailure {
                addLog("Failed to prepare log for sharing: $it")
                return@launch
            }
            _events.tryEmit(MainUiEvent.ShareFile(out, "Shark log ${entry.startTime}"))
        }
    }

    fun loadLicensesAsync() {
        if (licensesLoaded) return
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = runCatching {
                val json = app.resources
                    .openRawResource(R.raw.aboutlibraries)
                    .bufferedReader()
                    .use { it.readText() }
                Libs.Builder().withJson(json).build().libraries.map { it.toLicenseItem() }
            }.getOrDefault(emptyList())
            withContext(Dispatchers.Main) {
                libraryItems = parsed
                licensesLoaded = true
            }
        }
    }

    suspend fun readLicenseAsset(assetPath: String): String? {
        licenseTextCache[assetPath]?.let { return it }
        return withContext(Dispatchers.IO) {
            licenseTextCache[assetPath] ?: runCatching {
                app.assets.open(assetPath).bufferedReader().use { it.readText() }
            }.getOrNull()?.also { licenseTextCache[assetPath] = it }
        }
    }

    suspend fun loadQrBitmap(assetPath: String): ImageBitmap? {
        qrBitmapCache[assetPath]?.let { return it }
        return withContext(Dispatchers.IO) {
            qrBitmapCache[assetPath] ?: runCatching {
                app.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            }.getOrNull()?.also { qrBitmapCache[assetPath] = it }
        }
    }

    fun updateSoftRebootAfter(value: Boolean) {
        softRebootAfter = value
        pybPrefs.edit().putBoolean("soft_reboot_after", value).apply()
        if (!value) {
            softRebootJob?.cancel()
            softRebootJob = null
        }
        addLog("Soft reboot after jailbreak: ${if (value) "on" else "off"}")
    }

    fun updateCleanModules(value: Boolean) {
        cleanModulesAfter = value
        pybPrefs.edit().putBoolean("clean_modules_after", value).apply()
        addLog("Clean module dirs after jailbreak: ${if (value) "on" else "off"}")
    }

    fun updateSoftRebootDelay(minutes: Int) {
        softRebootDelayMin = minutes
        pybPrefs.edit().putInt("soft_reboot_delay_min", minutes).apply()
        addLog("Soft reboot time: ${softRebootDelayLabel(minutes)}")
    }

    fun softRebootDelayLabel(minutes: Int): String = when (minutes) {
        0 -> "立即"
        1 -> "1Min后"
        2 -> "2Min后"
        3 -> "3Min后"
        else -> "${minutes}Min后"
    }

    fun updateSusfsSupport(value: Boolean) {
        susfsSupport = value
        pybPrefs.edit().putBoolean("susfs_support", value).apply()
        addLog("SUSFS support: ${if (value) "on (load ko after jailbreak)" else "off"}")
    }

    fun updateVfsSupport(value: Boolean) {
        vfsSupport = value
        pybPrefs.edit().putBoolean("vfs_support", value).apply()
        addLog("VFS support: ${if (value) "on (load hybridmount ko after jailbreak)" else "off"}")
    }

    fun selectExploit(choice: BackendProfileMatch) {
        if (busy) return
        exploit = choice
        backendPrefs.edit()
            .putString("backend_id", choice.backend.id.value)
            .putString("profile_id", choice.profile.id)
            .apply()
        addLog("Backend selected: ${choice.label}")
    }

    fun selectManager(kind: ManagerProfile) {
        if (busy) return
        manager = kind
        backendPrefs.edit()
            .putString("manager_id", kind.id.value)
            .apply()
        addLog("ROOT manager selected: ${kind.displayName}")
    }

    fun supportsSusfs(): Boolean = exploit?.let {
        LegacyPayloadPolicy.supportsSusfs(it.backend.id, kernelVersion)
    } ?: false

    fun supportsVfs(): Boolean = exploit?.let {
        LegacyPayloadPolicy.supportsVfs(it.backend.id, kernelVersion)
    } ?: false

    fun managerChoices(): List<ManagerProfile> = ManagerCatalog.selectable()

    fun addLog(rawLine: String) {
        Log.i("SharkBackend", rawLine)
        val stamp = timeFmt.format(LocalTime.now())
        if (rawLine.startsWith("DG|")) {
            pendingLogs.add(
                QueuedLog(
                    stamped = "$stamp  ${rawLine.removePrefix("DG|")}",
                    entry = null,
                    isDiag = true,
                    flushDiag = false,
                ),
            )
        } else {
            val (shown, failed) = SharkLogEntry.formatIncomingLine(rawLine)
            val stamped = "$stamp  $shown"
            val entry = SharkLogEntry.parse(stamped)
            pendingLogs.add(
                QueuedLog(
                    stamped = stamped,
                    entry = entry,
                    isDiag = false,
                    flushDiag = failed,
                ),
            )
        }
        scheduleLogDrain()
    }

    private fun scheduleLogDrain() {
        if (!drainScheduled.compareAndSet(false, true)) return
        viewModelScope.launch(Dispatchers.Main.immediate) {
            delay(16L)
            drainPendingLogs()
        }
    }

    private fun drainPendingLogs() {
        drainScheduled.set(false)
        val batch = mutableListOf<SharkLogLine>()
        while (true) {
            val item = pendingLogs.poll() ?: break
            if (item.isDiag) {
                diagLines.add(item.stamped)
                if (diagLines.size > 2000) {
                    diagLines.subList(0, diagLines.size - 2000).clear()
                }
            } else {
                val entry = item.entry ?: SharkLogEntry.parse(item.stamped)
                batch.add(SharkLogLine(nextLogId++, item.stamped, entry))
                if (item.flushDiag && diagLines.isNotEmpty()) {
                    diagLines.forEach { diag ->
                        batch.add(SharkLogLine(nextLogId++, diag, SharkLogEntry.parse(diag)))
                    }
                    diagLines.clear()
                }
            }
        }
        if (batch.isNotEmpty()) {
            logs.addAll(batch)
            if (logs.size > MAX_LOG_LINES) {
                logs.removeRange(0, logs.size - MAX_LOG_LINES)
            }
        }
        if (pendingLogs.isNotEmpty()) {
            scheduleLogDrain()
        }
    }

    private suspend fun flushPendingLogs() {
        withContext(Dispatchers.Main.immediate) {
            drainPendingLogs()
        }
    }

    fun runFlow() {
        val choice = exploit
        if (choice == null) {
            _events.tryEmit(
                MainUiEvent.ShowToast("当前机型/内核不受支持：$kernelVersion", long = true),
            )
            return
        }
        if (busy) return
        busy = true
        val device = DeviceContextFactory.current(manager.id.value)
        val options = BackendOptions(
            antiRootGuard = antiRootGuard,
            unloadGuard = unloadGuard,
            susfsSupport = susfsSupport,
            vfsSupport = vfsSupport,
            chaseRetry = chaseRetry,
        )
        val softReboot = softRebootAfter
        val delayMin = softRebootDelayMin
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                controller.run(device, choice, manager.id.value, options) { line ->
                    addLog(line)
                }
            }
            busy = false
            ksuActive = result.success || ksuActive
            if (!result.success) {
                addLog("SharkBackend: ${result.errorCode} ${result.message}")
                flushPendingLogs()
                _events.tryEmit(
                    MainUiEvent.ShowToast("${result.errorCode}: ${result.message}", long = true),
                )
                return@launch
            }
            addLog("SharkBackend: ${result.message}")
            flushPendingLogs()
            val resolvedManagerId = result.managerId ?: manager.id.value
            if (cleanModulesAfter) {
                val ok = withContext(Dispatchers.IO) {
                    controller.cleanModuleDirs(device, resolvedManagerId) { line ->
                        addLog(line)
                    }
                }
                addLog("Module dirs cleanup ${if (ok) "ok" else "failed"}")
                flushPendingLogs()
            }
            if (!softReboot) {
                _events.tryEmit(MainUiEvent.LaunchManager(resolvedManagerId))
            } else {
                softRebootJob?.cancel()
                softRebootJob = viewModelScope.launch(Dispatchers.IO) {
                    if (delayMin > 0) {
                        addLog("Jailbreak complete; restarting zygote in ${softRebootDelayLabel(delayMin)}")
                        delay(delayMin * 60_000L)
                    } else {
                        addLog("Jailbreak complete; restarting zygote")
                    }
                    val ok = controller.softReboot(device, resolvedManagerId) { line ->
                        addLog(line)
                    }
                    if (!ok) addLog("Soft reboot failed")
                }
            }
        }
    }

    override fun onCleared() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Stellar.removeRequestPermissionResultListener(stellarPermissionListener)
        Stellar.removeBinderReceivedListener(stellarBinderListener)
        Stellar.removeBinderDeadListener(stellarBinderDeadListener)
        softRebootJob?.cancel()
        statusRefreshJob?.cancel()
    }

    companion object {
        const val REQ_SHIZUKU = 1001
        private const val MAX_LOG_LINES = 4000
    }
}
