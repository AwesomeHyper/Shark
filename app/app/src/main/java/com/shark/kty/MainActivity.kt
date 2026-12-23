package com.shark.kty

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveModerator
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.withContext
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import rikka.shizuku.Shizuku
import roro.stellar.Stellar
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forum
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogMaterial
import com.itos.coui.dialog.CouiDialogPlacement
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiNavigationFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.navigation3.CouiBackPreset
import com.itos.coui.navigation3.PredictiveBackNavDisplay
import com.itos.coui.progressbar.ProgressBar as CouiProgressBarWidget
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.swipereveal.CouiSwipeRevealDefaults
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarScrollBehavior
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.ProvideCouiTopAppBarBlur
import com.itos.coui.topappbar.TopAppBar
import com.itos.coui.topappbar.TopAppBarButton

private const val PROJECT_URL = "https://github.com/Yunnijian/Shark"

private data class SharkLogLine(val id: Long, val text: String)

private fun readBundledLibraries(context: Context): Libs =
    runCatching {
        val json = context.resources
            .openRawResource(R.raw.aboutlibraries)
            .bufferedReader()
            .use { it.readText() }
        Libs.Builder().withJson(json).build()
    }.getOrElse { Libs(emptyList(), emptySet()) }

private data class LicenseText(
    val name: String,
    val url: String?,
    val content: String? = null,
    val asset: String? = null,
)

private data class LicenseItem(
    val name: String,
    val version: String? = null,
    val author: String? = null,
    val website: String? = null,
    val licenses: List<LicenseText> = emptyList(),
)

private data class LocalLicense(
    val title: String,
    val summary: String,
    val licenseName: String,
    val asset: String,
    val url: String?,
)

private val localLicenses: List<LocalLicense> = buildList {
    add(LocalLicense(
        "Shark（本项目）",
        "项目自研代码",
        "GPL-3.0",
        "licenses/GPL-3.0.txt",
        "https://www.gnu.org/licenses/gpl-3.0.html"
    ))
    add(LocalLicense(
        "NOTICE",
        "第三方来源、署名与声明",
        "NOTICE",
        "licenses/NOTICE.txt",
        null
    ))
    add(LocalLicense(
        "SUSFS guard / Hybrid Mount",
        "随 App 分发的内核模块",
        "GPL-2.0",
        "licenses/GPL-2.0.txt",
        "https://www.gnu.org/licenses/old-licenses/gpl-2.0.html"
    ))
    add(LocalLicense(
        "Stellar（部分代码）",
        "无线 ADB 配对/激活与原生 starter 的移植来源",
        "MPL-2.0",
        "licenses/MPL-2.0.txt",
        "https://github.com/roro2239/Stellar"
    ))
    add(LocalLicense(
        "Shizuku（协议与 Provider）",
        "IShizukuService/Provider binder 投递机制",
        "Apache-2.0",
        "licenses/Apache-2.0.txt",
        "https://github.com/RikkaApps/Shizuku"
    ))
    add(LocalLicense(
        "AzirX1337 CVE-2026-98260",
        "MIT 许可的参考实现",
        "MIT",
        "licenses/MIT.txt",
        "https://github.com/AzirX1337/CVE-2026-98260-OnePlus16-PYB110-Jailbreak"
    ))
    add(LocalLicense(
        "YuKongA CVE-2026-98260",
        "MIT 许可的参考实现",
        "MIT",
        "licenses/MIT.txt",
        "https://github.com/YuKongA/CVE-2026-98260"
    ))
}

private fun Library.toLicenseItem(): LicenseItem = LicenseItem(
    name = name,
    version = artifactVersion,
    author = developers.joinToString(", ") { it.name.orEmpty() }
        .ifBlank { organization?.name.orEmpty() },
    website = website,
    licenses = licenses.map { LicenseText(it.name, it.url, it.licenseContent) },
)

private enum class AppRoute { MAIN, EXTRAS, MANUAL, LICENSES }

private enum class GroupItemPosition { SINGLE, FIRST, MIDDLE, LAST }

private fun groupPosition(index: Int, size: Int): GroupItemPosition = when {
    size <= 1 -> GroupItemPosition.SINGLE
    index == 0 -> GroupItemPosition.FIRST
    index == size - 1 -> GroupItemPosition.LAST
    else -> GroupItemPosition.MIDDLE
}

private fun groupItemContentPadding(position: GroupItemPosition): PaddingValues {
    val edge = 2.dp
    return PaddingValues(
        start = CouiPageDefaults.rowPadding,
        top = CouiPageDefaults.contentPadding + if (position == GroupItemPosition.FIRST) edge else 0.dp,
        end = CouiPageDefaults.rowPadding,
        bottom = CouiPageDefaults.contentPadding + if (position == GroupItemPosition.LAST) edge else 0.dp,
    )
}

private fun groupItemMinHeight(position: GroupItemPosition): Dp =
    if (position == GroupItemPosition.FIRST || position == GroupItemPosition.LAST) {
        CouiPageDefaults.rowMinHeight + 2.dp
    } else {
        CouiPageDefaults.rowMinHeight
    }

private fun PaddingValues.plus(
    start: Dp = 0.dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
    bottom: Dp = 0.dp,
): PaddingValues = object : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        this@plus.calculateLeftPadding(layoutDirection) +
            if (layoutDirection == LayoutDirection.Ltr) start else end

    override fun calculateTopPadding(): Dp = this@plus.calculateTopPadding() + top

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        this@plus.calculateRightPadding(layoutDirection) +
            if (layoutDirection == LayoutDirection.Ltr) end else start

    override fun calculateBottomPadding(): Dp = this@plus.calculateBottomPadding() + bottom
}

class MainActivity : ComponentActivity() {
    private val logs = mutableStateListOf<SharkLogLine>()
    private var nextLogId = 0L
    private val diagLines = mutableListOf<String>()
    private val timeFmt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
    private var busy by mutableStateOf(false)
    private var activating by mutableStateOf(false)
    private var authorized by mutableStateOf(false)
    private var binderReady by mutableStateOf(false)
    private var ksuActive by mutableStateOf(false)
    private var exploit by mutableStateOf(ExploitKind.UNSUPPORTED)
    private var manager by mutableStateOf(ManagerKind.KERNELSU)
    private var kernelVersion by mutableStateOf("未知")
    private var deviceModel by mutableStateOf("未知")
    private var selinuxText by mutableStateOf("未知")
    private var antiRootGuard by mutableStateOf(true)
    private var softRebootAfter by mutableStateOf(false)
    private var softRebootDelayMin by mutableStateOf(0)
    private var cleanModulesAfter by mutableStateOf(false)
    private var softRebootJob: Job? = null
    private val softRebootDelays = listOf(0, 1, 2, 3)
    private var unloadGuard by mutableStateOf(true)
    private var susfsSupport by mutableStateOf(false)
    private var vfsSupport by mutableStateOf(false)
    private var chaseRetry by mutableStateOf(true)
    private var autoJailbreak by mutableStateOf(false)
    private var dynamicSwitching by mutableStateOf(false)
    private var universalLoaded by mutableStateOf(false)
    private var hotManager by mutableStateOf(ManagerKind.KERNELSU)
    private var hotSwitchBusy by mutableStateOf(false)
    private var hotSwitchError by mutableStateOf<String?>(null)
    private val backStack = mutableStateListOf(AppRoute.MAIN)
    private var legalAccepted by mutableStateOf(false)
    private var historyEntries by mutableStateOf(listOf<HistoryEntry>())
    private var historyDetail by mutableStateOf<HistoryEntry?>(null)
    private var historyDetailText by mutableStateOf("")
    private var pendingUpdate by mutableStateOf<UpdateInfo?>(null)
    private var updateDialogVisible by mutableStateOf(false)
    private var updateDownloading by mutableStateOf(false)
    private var updateProgress by mutableStateOf(0f)
    private var updateError by mutableStateOf<String?>(null)
    private var pendingApk by mutableStateOf<File?>(null)
    private var updateCheckedThisForeground = false
    private var droidspacesDialogVisible by mutableStateOf(false)
    private var droidspacesLoading by mutableStateOf(false)
    private var droidspacesRelease by mutableStateOf<DroidspacesRelease?>(null)
    private var droidspacesDownloading by mutableStateOf(false)
    private var droidspacesProgress by mutableStateOf(0f)
    private var droidspacesError by mutableStateOf<String?>(null)
    private var droidspacesSavedPath by mutableStateOf<String?>(null)

    /* UI-only state hoisted for the COUI dialogs. */
    private var aboutLicense by mutableStateOf<LicenseItem?>(null)
    private var showDonate by mutableStateOf(false)
    private var showWiredAdb by mutableStateOf(false)
    private var showAutoStart by mutableStateOf(false)

    private fun pushRoute(route: AppRoute) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    private fun popRoute() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == REQ_SHIZUKU) onPermissionResult(result == PackageManager.PERMISSION_GRANTED)
    }
    private val binderListener = Shizuku.OnBinderReceivedListener {
        binderReady = PrivService.pick() != null
        refreshAuth()
        refreshKsuAsync()
    }
    private val stellarPermissionListener = Stellar.OnRequestPermissionResultListener { code, allowed, _ ->
        if (code == REQ_SHIZUKU) onPermissionResult(allowed)
    }
    private val stellarBinderListener = Stellar.OnBinderReceivedListener {
        binderReady = PrivService.pick() != null
        refreshAuth()
        refreshKsuAsync()
    }

    private var autoConnectTried = false

    private fun probeBackend() {
        android.util.Log.i("SharkShell", "probe pick=" + PrivService.pick())
        if (BuildConfig.LITE) {
            binderReady = PrivService.pick() != null
            refreshAuth()
            if (binderReady) refreshKsuAsync()
            return
        }
        if (PrivService.pick() != null) {
            binderReady = true
            refreshAuth()
            if (PrivService.pick() == PrivBackend.SELF) {
                getSharedPreferences("pyb110", MODE_PRIVATE)
                    .edit().putBoolean("shell_enabled", true).apply()
            }
            return
        }
        runCatching { SharkShell.requestBinder(this) }
        lifecycleScope.launch {
            repeat(10) {
                if (PrivService.pick() != null) {
                    binderReady = true
                    refreshAuth()
                    return@launch
                }
                delay(300)
            }
            binderReady = PrivService.pick() != null
            refreshAuth()
            if (!binderReady && !autoConnectTried &&
                SharkShellActivator.hasPairedKey()
            ) {
                autoConnectTried = true
                lifecycleScope.launch {
                    val ok = ShellSupervisor.ensureServer(this@MainActivity) { msg ->
                        addLog(msg)
                    }
                    binderReady = ok && PrivService.pick() != null
                    refreshAuth()
                    if (ok) autoConnectTried = false
                }
            }
        }
    }

    private fun startShellActivation() {
        if (PrivService.pick() != null) {
            binderReady = true
            refreshAuth()
            addLog("特权服务已连接，无需重新激活")
            return
        }
        if (activating) return
        if (SharkShellActivator.hasPairedKey()) {
            /* Already paired: reconnect silently before bothering the user
             * with the pairing notification and the settings jump. */
            activating = true
            addLog("尝试自动连接特权服务…")
            Toast.makeText(this, "正在自动连接…", Toast.LENGTH_SHORT).show()
            lifecycleScope.launch {
                val ok = runCatching {
                    ShellSupervisor.ensureServerQuick(this@MainActivity) { addLog(it) }
                }.getOrDefault(false)
                activating = false
                if (ok && PrivService.pick() != null) {
                    binderReady = true
                    getSharedPreferences("pyb110", MODE_PRIVATE)
                        .edit().putBoolean("shell_enabled", true).apply()
                    refreshAuth()
                    addLog("特权服务已连接")
                    return@launch
                }
                addLog("自动连接失败，开始配对流程")
                beginPairingFlow()
            }
            return
        }
        beginPairingFlow()
    }

    private fun beginPairingFlow() {
        openWirelessDebuggingSettings()

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            addLog("请授予通知权限（配对码在通知栏输入）")
            Toast.makeText(this, "配对码在通知栏输入，请授予通知权限", Toast.LENGTH_LONG).show()
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFICATIONS_ACT
            )
            return
        }
        if (!SharkShellActivator.hasLocalNetwork(this)) {
            addLog("请先授予“附近设备/本地网络”权限")
            requestPermissions(
                arrayOf(roro.stellar.manager.compat.LocalNetwork.PERMISSION),
                REQ_LOCAL_NET
            )
            return
        }
        if (activating) return
        activating = true
        /* Show the notification first; the service probes and bails out fast
         * when the backend is already reachable. */
        runCatching {
            startForegroundService(roro.stellar.manager.adb.AdbPairingService.startIntent(this@MainActivity))
        }.onFailure { addLog("启动配对流程失败：$it") }
        runCatching { SharkShell.requestBinder(this) }
        lifecycleScope.launch {
            for (i in 0 until 4) {
                if (PrivService.pick() != null) {
                    binderReady = true
                    refreshAuth()
                    break
                }
                delay(300)
            }
            activating = false
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.isNotEmpty() &&
            grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        when (requestCode) {
            REQ_NOTIFICATIONS_ACT -> {
                if (granted) {
                    startShellActivation()
                } else {
                    addLog("未授予通知权限，配对通知无法显示")
                    openAppNotificationSettings()
                }
            }
            REQ_LOCAL_NET -> {
                if (granted) startShellActivation()
                else addLog("未授予本地网络权限，无法连接无线调试")
            }
        }
    }

    private fun openWirelessDebuggingSettings() {
        val attempts = listOf(
            Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS"),
            Intent().setComponent(
                ComponentName(
                    "com.android.settings",
                    "com.android.settings.Settings\$WirelessDebuggingActivity"
                )
            ),
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        )
        for ((index, intent) in attempts.withIndex()) {
            val ok = runCatching {
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
            if (ok) {
                addLog(if (index < 2) "已跳转无线调试" else "本机无无线调试页，已跳转开发者选项")
                return
            }
        }
        addLog("跳转无线调试失败")
    }

    @Composable
    private fun AutoStartDialog() {
        val scheme = CouiTheme.colorScheme
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        val go = CouiDialogAction(
            text = "去设置",
            onClick = {
                showAutoStart = false
                if (!openAutoStartSettings()) {
                    Toast.makeText(
                        this, "未找到自启动设置，请手动在系统设置中允许", Toast.LENGTH_LONG
                    ).show()
                }
            },
            style = CouiDialogActionStyle.Primary,
        )
        val dismiss = CouiDialogAction(text = "稍后", onClick = { showAutoStart = false })
        Dialog(
            onDismissRequest = { showAutoStart = false },
            title = "自启动权限",
            placement = placement,
            confirmAction = go,
            dismissAction = dismiss,
            material = material,
            backdrop = backdrop,
            visible = showAutoStart
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                BasicText(
                    text = "请在 MIUI/HyperOS 的自启动管理中允许 Shark 自启动，否则重启后无法自动越狱。",
                    style = CouiTheme.typography.body.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                )
            }
        }
    }

    private fun openAppNotificationSettings() {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            addLog("请在系统设置中允许通知后再点激活")
        }.onFailure { addLog("打开通知设置失败：${it.message}") }
    }

    private fun onPermissionResult(ok: Boolean) {
        authorized = ok
        addLog(if (ok) "${PrivService.pick()?.label ?: "Backend"} authorized" else "permission denied")
        if (ok) refreshKsuAsync()
    }

    override fun onStart() {
        super.onStart()
        probeBackend()
        if (updateCheckedThisForeground) return
        updateCheckedThisForeground = true
        if (updateDialogVisible || updateDownloading) return
        lifecycleScope.launch {
            when (val result = runCatching {
                UpdateChecker.check(applicationContext)
            }.getOrNull()) {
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

    private fun checkForUpdatesManually() {
        if (updateDownloading) return
        Toast.makeText(this, "正在检查更新…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            when (val result = runCatching {
                UpdateChecker.check(applicationContext)
            }.getOrNull()) {
                is UpdateCheckResult.Available -> {
                    pendingUpdate = result.info
                    pendingApk = null
                    updateError = null
                    updateDialogVisible = true
                }
                UpdateCheckResult.UpToDate -> {
                    Toast.makeText(this@MainActivity, "已是最新版本", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    Toast.makeText(this@MainActivity, "检查更新失败，请稍后重试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openDroidspacesDialog() {
        if (droidspacesDownloading) return
        droidspacesDialogVisible = true
        droidspacesRelease = null
        droidspacesSavedPath = null
        droidspacesError = null
        loadDroidspacesRelease()
    }

    private fun loadDroidspacesRelease() {
        droidspacesLoading = true
        droidspacesError = null
        lifecycleScope.launch {
            runCatching { DroidspacesModule.latest() }
                .onSuccess { droidspacesRelease = it }
                .onFailure {
                    droidspacesError = it.message ?: "获取最新 release 失败"
                }
            droidspacesLoading = false
        }
    }

    private fun downloadDroidspacesModule() {
        val release = droidspacesRelease ?: return
        if (droidspacesDownloading) return
        droidspacesDownloading = true
        droidspacesProgress = 0f
        droidspacesError = null
        lifecycleScope.launch {
            runCatching {
                DroidspacesModule.download(applicationContext, release) { progress ->
                    droidspacesProgress = progress
                }
            }.onSuccess {
                droidspacesSavedPath = it
            }.onFailure {
                droidspacesError = it.message ?: "下载失败"
            }
            droidspacesDownloading = false
        }
    }

    private fun formatSize(bytes: Long): String = when {
        bytes <= 0 -> "未知大小"
        bytes >= 1024 * 1024 -> "%.2f MB".format(bytes / 1024.0 / 1024.0)
        else -> "%.0f KB".format(bytes / 1024.0)
    }

    override fun onStop() {
        updateCheckedThisForeground = false
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        window.isNavigationBarContrastEnforced = false
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        if (BuildConfig.LITE) {
            Stellar.addRequestPermissionResultListener(stellarPermissionListener)
            Stellar.addBinderReceivedListenerSticky(stellarBinderListener)
        }
        binderReady = PrivService.pick() != null
        refreshAuth()
        antiRootGuard = getSharedPreferences("pyb110", MODE_PRIVATE).getBoolean("antiroot_guard", true)
        softRebootAfter = getSharedPreferences("pyb110", MODE_PRIVATE).getBoolean("soft_reboot_after", false)
        softRebootDelayMin = getSharedPreferences("pyb110", MODE_PRIVATE).getInt("soft_reboot_delay_min", 0)
        cleanModulesAfter = getSharedPreferences("pyb110", MODE_PRIVATE).getBoolean("clean_modules_after", false)
        unloadGuard = getSharedPreferences("pyb110", MODE_PRIVATE).getBoolean("unload_guard", true)
        susfsSupport = getSharedPreferences("pyb110", MODE_PRIVATE).getBoolean("susfs_support", false)
        vfsSupport = getSharedPreferences("pyb110", MODE_PRIVATE).getBoolean("vfs_support", false)
        legalAccepted = getSharedPreferences("pyb110", MODE_PRIVATE)
            .getBoolean("legal_accepted", false)
        val savedManager = getSharedPreferences("pyb110", MODE_PRIVATE).getString("manager", null)
        manager = runCatching { ManagerKind.valueOf(savedManager ?: "") }.getOrDefault(ManagerKind.KERNELSU)
        kernelVersion = runCatching { android.system.Os.uname().release }.getOrDefault("未知")
        val defaultExploit = JailbreakCore.kindFor(kernelVersion)?.let {
            runCatching { ExploitKind.valueOf(it) }.getOrNull()
        } ?: ExploitKind.UNSUPPORTED
        val savedExploit = getSharedPreferences("pyb110", MODE_PRIVATE).getString("exploit_method", null)
        exploit = runCatching { ExploitKind.valueOf(savedExploit ?: "") }.getOrNull()
            ?.takeIf { it in exploitChoices() } ?: defaultExploit
        chaseRetry = getSharedPreferences("pyb110", MODE_PRIVATE)
            .getBoolean("chase_retry", defaultChaseRetry())
        autoJailbreak = getSharedPreferences("pyb110", MODE_PRIVATE)
            .getBoolean("auto_jailbreak", false)
        if (manager == ManagerKind.DYNAMIC && (!supportsUniversal() || BuildConfig.LITE)) {
            manager = ManagerKind.KERNELSU
        }
        dynamicSwitching = manager == ManagerKind.DYNAMIC
        hotManager = if (dynamicSwitching) ManagerKind.KERNELSU else manager
        if (BuildConfig.LITE) {
            /* ColorOS actions stay default-on; the lite edition drops the
             * auto-jailbreak and universal-manager features entirely. */
            autoJailbreak = false
            if (JailbreakCore.isOplusDevice()) {
                antiRootGuard = true
                unloadGuard = true
            }
        }
        deviceModel = resolveDeviceName()
        refreshStaticStateAsync()
        refreshKsuAsync()
        setContent {
            val dark = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            CouiTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalCouiContourGlowEnabled provides true) {
                    ProvideCouiTopAppBarBlur(useComposeBlur = false) {
                        AppRoot()
                    }
                }
            }
        }
    }

    /* ===== Root chrome ===== */

    private val legalPhrase =
        "我已确认能接受使用该工具可能造成的相关后果并承诺遵守开源协议"

    @Composable
    private fun LegalSection(title: String, lines: List<String>) {
        val scheme = CouiTheme.colorScheme
        Text(text = title, kind = CouiTextKind.TopBar, color = scheme.accent, textAlign = TextAlign.Start)
        Spacer(Modifier.height(8.dp))
        for (line in lines) {
            Text(text = line, kind = CouiTextKind.ItemSummary, color = scheme.onSurface, textAlign = TextAlign.Start)
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(16.dp))
    }

    @Composable
    private fun LegalGate(onAccept: () -> Unit) {
        val scheme = CouiTheme.colorScheme
        val colors = CouiPageDefaults.themeColors()
        val errorColor = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
        val scroll = rememberScrollState()
        var input by remember { mutableStateOf("") }
        var laidOut by remember { mutableStateOf(false) }
        var readDone by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            laidOut = true
        }
        val atBottom by remember {
            derivedStateOf { scroll.maxValue == 0 || scroll.value >= scroll.maxValue - 8 }
        }
        LaunchedEffect(laidOut, atBottom) {
            if (laidOut && atBottom) readDone = true
        }
        val matched = input.trim() == legalPhrase
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(rememberCouiImeInsets())
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.background,
                topBar = {
                    TopAppBar(
                        title = {
                            BasicText(
                                text = "免责声明与开源协议",
                                style = LocalCouiTextStyle.current,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            ) { inner ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .consumeWindowInsets(inner)
                        .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 10.dp)
                ) {
                    Text(
                        text = "使用本工具前，请完整阅读以下内容；确认一次后不再弹出。不认同其中任何一条，请立即退出并卸载。",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(CouiPageDefaults.shape)
                            .background(colors.card)
                            .couiVerticalScroll(scroll)
                            .padding(16.dp)
                    ) {
                        LegalSection(
                            "免责声明",
                            listOf(
                                "1. 本工具仅限用于您本人拥有或已获得明确授权的设备，用于系统研究、学习与日常维护。严禁用于任何未经授权的设备、他人财产或非法用途；由此产生的一切后果由使用者自行承担。",
                                "2. 本工具通过利用系统内核漏洞实现临时越狱与提权，属于对操作系统运行时行为的深度修改，其行为方式与常规应用程序有本质区别，可能被杀毒软件、企业 MDM 或应用商店安全扫描标记为风险程序。",
                                "3. 使用过程中可能出现设备重启、卡死、无法开机、数据丢失、系统分区损坏等情况；严重时可能需要刷机恢复出厂设置甚至送修。请在操作前完整备份重要数据（照片、聊天记录、密钥、银行与支付凭证等），并确认自己具备恢复设备的能力。",
                                "4. 越狱会削弱或绕过系统的部分安全机制（包括 SELinux、签名校验与启动链完整性检查），设备在越狱期间及其后一段时间内更容易受到恶意软件攻击，银行、支付、政务、企业办公等敏感应用可能拒绝运行或检测到环境异常。",
                                "5. 越狱后设备的保修与售后政策可能受影响；系统 OTA 更新可能失败、被阻断，或因版本校验不匹配导致设备无法启动。是否保留 Root、何时撤销、何时更新系统，由您自行判断并承担风险。",
                                "6. 本工具按「现状」提供，不附带任何明示或默示的担保，包括但不限于适销性、特定用途适用性、稳定运行与不侵权的担保。作者不承诺本工具适用于任何特定设备、系统版本或使用场景。",
                                "7. 在适用法律允许的最大范围内，作者与贡献者不对因使用或无法使用本工具造成的任何直接、间接、偶然、特殊或后果性损失承担责任，包括但不限于数据损失、利润损失、业务中断、设备损坏、保修失效与第三方索赔。",
                                "8. 您应确保使用行为符合所在地法律法规以及设备所属组织（如雇主、学校）的管理规定；不得利用本工具绕过他人设备的安全机制、规避计费、破解受保护内容、干扰公共网络或从事任何侵权活动。",
                                "9. 本工具不提供账户、订阅或云端服务，不收集、不上传您的个人数据，全部操作均在您的设备本地完成。非官方渠道分发的构建版本可能与源码存在差异或含额外改动，请仅从官方仓库获取并自行核对。",
                                "10. 是否使用本工具、在哪些设备上使用、使用到何种程度，完全由您自行决定。若您对上述任何风险存在疑虑，或无法承担相应后果，请立即退出并卸载本工具。",
                                "11. 本工具包含的第三方组件、预编译库与素材分别遵循其自身许可证，相关声明见应用内「关于 — 许可」页面与随仓库分发的 NOTICE 文件；这些组件不因本声明的签署而改变其许可条件。",
                                "12. 作者保留在不另行通知的情况下修改、暂停或终止本项目及其任何功能的权利；条文更新后若您继续使用，即视为接受更新后的全部内容。"
                            )
                        )
                        LegalSection(
                            "开源许可（GNU GPLv3）",
                            listOf(
                                "1. 本项目（含应用程序与内核载荷源码）以 GNU 通用公共许可证第 3 版（GPLv3）发布，许可证全文见项目根目录的 LICENSE 文件，二者内容不一致时以 LICENSE 全文为准。",
                                "2. 您享有运行、研究、修改与再分发本程序的自由，但行使上述自由的前提是完整遵守 GPLv3 的全部条款。",
                                "3. 再分发本程序或其修改版本时，必须保留原有的版权声明与许可证文本；在修改过的文件中显著标明修改内容及修改日期；并向接收者提供完整的对应源代码（§5）。",
                                "4. 以目标代码（二进制）形式分发时，必须同时以不高于实际分发成本的合理方式提供对应源代码，或提供有效期不少于三年的书面获取承诺（§6）。",
                                "5. 通过用户产品（如预装设备、定制固件）分发时，还须提供必要的「安装信息」，使接收者能够在其设备上安装修改后的版本（§6，防止通过硬件限制架空许可证）。",
                                "6. 您不得对 GPLv3 授予的权利附加任何额外限制；分发时不得附加与本许可证冲突的条款，亦不得对接收者行使许可证权利收取许可费（§7、§10）。",
                                "7. 本程序的贡献者授予您非排他性的专利许可；若您对任何贡献者发起专利诉讼，您依据本许可证获得的专利许可将相应终止（§11）。",
                                "8. 许可证授权在您违反条款时自动终止；若您在收到通知后 30 天内纠正违规行为，授权可自纠正之日起恢复（§8）。",
                                "9. 本程序不提供任何担保；在适用法律允许的范围内，作者与贡献者不对任何损害承担赔偿责任（§15、§16）。",
                                "10. GPLv3 仅授予著作权与专利层面的许可，不授予本项目名称、图标、商标或品牌的使用权；未经许可不得以本项目名义发布衍生版本或暗示官方背书。",
                                "11. 违反本许可证的，授权将按 §8 终止；在授权终止后继续复制、分发或修改本程序的，可能构成著作权侵权并承担相应法律责任。"
                            )
                        )
                        Text(
                            text = "— 以上为全部条文 —",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            kind = CouiTextKind.GroupFooter,
                            color = colors.summary.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    SelectionContainer {
                        BasicText(
                            text = legalPhrase,
                            style = CouiTheme.typography.body.copy(
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.accent
                            )
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CouiPageDefaults.shape)
                            .background(colors.card)
                    ) {
                        UnderlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            title = "请滑至底部并原样输入上方确认文字",
                            placeholder = "在此输入确认文字",
                            clearable = true,
                            minLines = 1,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val enabled = readDone && matched
                    CouiButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        onClick = onAccept,
                        enabled = enabled,
                        style = CouiButtonStyle.Primary
                    ) {
                        Text(text = "确认并进入", kind = CouiTextKind.Button)
                    }
                    if (!readDone) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "请先滑动到条文最底部",
                            kind = CouiTextKind.GroupFooter,
                            color = colors.summary
                        )
                    } else if (input.isNotEmpty() && !matched) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "输入内容与要求不一致，请原样输入",
                            kind = CouiTextKind.GroupFooter,
                            color = errorColor
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun AppRoot() {
        ProvideCouiMenuBackdrop { windowSource ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(windowSource)
            ) {
                if (!legalAccepted) {
                    LegalGate(onAccept = {
                        legalAccepted = true
                        getSharedPreferences("pyb110", MODE_PRIVATE).edit()
                            .putBoolean("legal_accepted", true).apply()
                    })
                } else {
                    val entries = rememberDecoratedNavEntries(
                        backStack = backStack.toList(),
                        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<AppRoute>()),
                    ) { route ->
                        NavEntry(route) {
                            when (route) {
                                AppRoute.MAIN -> MainTabsPage()
                                AppRoute.EXTRAS -> ExtrasPage(onBack = ::popRoute)
                                AppRoute.MANUAL -> ManualPage(onBack = ::popRoute)
                                AppRoute.LICENSES -> LicensesPage(onBack = ::popRoute)
                            }
                        }
                    }
                    PredictiveBackNavDisplay(
                        entries = entries,
                        preset = CouiBackPreset.CHATGPT,
                        onBack = { popRoute() }
                    )
                }
            }
            UpdateDialog()
            if (!BuildConfig.LITE) {
                DroidspacesDialog()
                WiredAdbDialog()
                AutoStartDialog()
            }
            LicenseDetailDialog()
            DonateDialog()
            HistoryDetailDialog(
                entry = historyDetail,
                text = historyDetailText,
                onDismiss = { historyDetail = null },
                onDelete = {
                    val name = historyDetail?.fileName
                    if (name != null) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            HistoryStore.delete(applicationContext, name)
                            withContext(Dispatchers.Main) {
                                historyDetail = null
                                refreshHistory()
                            }
                        }
                    }
                }
            )
        }
    }

    @Composable
    private fun MainTabsPage() {
        val colors = CouiPageDefaults.themeColors()
        val listStates = AppTab.entries.map { entry ->
            key(entry) { rememberLazyListState() }
        }
        val behaviors = AppTab.entries.map { entry ->
            key(entry) {
                CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listStates[entry.ordinal])
            }
        }
        val pagerState = rememberPagerState(pageCount = { AppTab.entries.size })
        val scope = rememberCoroutineScope()
        val currentTab = AppTab.entries[pagerState.settledPage.coerceIn(AppTab.entries.indices)]
        val currentBehavior = behaviors[currentTab.ordinal]
        val pageState = rememberSaveableStateHolder()
        val bottomRendererResult = remember {
            if (Build.VERSION.SDK_INT >= 34) {
                runCatching { CouiFloatingRenderer() }
            } else {
                null
            }
        }
        val bottomRenderer = bottomRendererResult?.getOrNull()
        LaunchedEffect(bottomRendererResult) {
            val error = bottomRendererResult?.exceptionOrNull() ?: return@LaunchedEffect
            Log.e("SharkUI", "CouiFloatingRenderer init failed", error)
            addLog("底栏玻璃材质初始化失败：${error.javaClass.simpleName}: ${error.message}")
        }
        val topTitle = if (currentTab == AppTab.HOME) {
            if (BuildConfig.LITE) "Shark Lite" else "Shark"
        } else {
            currentTab.label
        }
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(currentBehavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = {
                        BasicText(
                            text = topTitle,
                            style = LocalCouiTextStyle.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    scrollBehavior = currentBehavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title)
                )
            },
            bottomBar = {
                AppBottomBar(
                    selectedIndex = pagerState.targetPage.coerceIn(AppTab.entries.indices),
                    renderer = bottomRenderer,
                    onSelect = { index ->
                        val target = index.coerceIn(AppTab.entries.indices)
                        if (target != pagerState.targetPage) {
                            scope.launch { pagerState.animateScrollToPage(target) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        ) { inner ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = AppTab.entries.size,
                key = { page -> AppTab.entries[page] }
            ) { page ->
                val current = AppTab.entries[page]
                pageState.SaveableStateProvider(current) {
                    val state = listStates[page]
                    val behavior = behaviors[page]
                    when (current) {
                        AppTab.HOME -> HomeScreen(inner, state, behavior)
                        AppTab.LOGS -> LogScreen(inner, state, behavior)
                        AppTab.HISTORY -> HistoryScreen(inner, state, behavior)
                        AppTab.ABOUT -> AboutHomeScreen(inner, state, behavior)
                    }
                }
            }
        }
    }

    @Composable
    private fun CouiBackButton(onBack: () -> Unit) {
        val dark = CouiTheme.isDark
        if (Build.VERSION.SDK_INT >= 34) {
            val colors = CouiPageDefaults.themeColors()
            val density = LocalDensity.current.density
            val contour = LocalCouiContourGlowEnabled.current
            TopAppBarButton(
                onClick = onBack,
                style = CouiTopAppBarButtonDefaults.style(dark, search = true).copy(
                    contentColor = colors.title,
                    textStyle = rememberCouiTextStyle(CouiTextKind.TopBar),
                    cursorColor = colors.accent,
                    shadow = { CouiTopAppBarButtonDefaults.shadow(dark, it, density, contour, alphaScale = 1f) }
                )
            ) {
                CouiIcon(
                    modifier = Modifier.size(24.dp),
                    imageVector = CouiIcons.Filled.Back,
                    contentDescription = "返回"
                )
            }
        } else {
            val source = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CouiShape(24.dp, 2f))
                    .couiButtonFeedback(dark, source, true)
                    .clickable(source, indication = null, role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "返回" },
                contentAlignment = Alignment.Center
            ) {
                CouiIcon(
                    modifier = Modifier.size(24.dp),
                    imageVector = CouiIcons.Filled.Back,
                    contentDescription = null
                )
            }
        }
    }

    @Composable
    private fun tabIcons(entry: AppTab): Pair<ImageVector, ImageVector> = when (entry) {
        AppTab.HOME -> Icons.Outlined.Home to Icons.Filled.Home
        AppTab.LOGS -> Icons.Outlined.Description to Icons.Filled.Description
        AppTab.HISTORY -> Icons.Outlined.History to Icons.Filled.History
        AppTab.ABOUT -> CouiIcons.Outlined.Info to CouiIcons.Filled.Info
    }

    @Composable
    private fun AppBottomBar(
        selectedIndex: Int,
        renderer: CouiFloatingRenderer?,
        onSelect: (Int) -> Unit,
        modifier: Modifier = Modifier
    ) {
        if (Build.VERSION.SDK_INT >= 34 && renderer != null) {
            val dark = CouiTheme.isDark
            val baseMaterial = CouiNavigationBarDefaults.material(dark)
            val navMaterial = remember(baseMaterial, dark) {
                if (dark) {
                    baseMaterial
                } else {
                    baseMaterial.copy(
                        firstColor = Color(0xA3666666),
                        secondColor = Color(0x80F0F0F0)
                    )
                }
            }
            NavigationBar(
                modifier = modifier,
                renderer = renderer,
                items = AppTab.entries.map { entry ->
                    val (outlined, filled) = tabIcons(entry)
                    CouiNavigationItem(entry.label, outlined, filled)
                },
                selectedIndex = selectedIndex,
                dark = dark,
                material = navMaterial,
                showSelectionIndicator = false,
                hapticFeedbackEnabled = true,
                onSelection = onSelect
            )
        } else {
            PlainBottomBar(
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = modifier
            )
        }
    }

    /* API 33 上底栏浮动材质不可用，使用同一套 COUI 配色的平铺栏位。 */
    @Composable
    private fun PlainBottomBar(
        selectedIndex: Int,
        onSelect: (Int) -> Unit,
        modifier: Modifier = Modifier
    ) {
        val dark = CouiTheme.isDark
        val scheme = CouiTheme.colorScheme
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(scheme.surface)
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom)
                )
                .height(64.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { entry ->
                key(entry) {
                    val isSelected = entry.ordinal == selectedIndex
                    val (outlined, filled) = tabIcons(entry)
                    val source = remember { MutableInteractionSource() }
                    val tint = if (isSelected) scheme.accent else scheme.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CouiCapsuleShape)
                            .couiNavigationFeedback(dark, source)
                            .selectable(
                                selected = isSelected,
                                interactionSource = source,
                                indication = null,
                                enabled = true,
                                role = Role.Tab
                            ) { onSelect(entry.ordinal) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CouiIcon(
                            modifier = Modifier.size(24.dp),
                            imageVector = if (isSelected) filled else outlined,
                            contentDescription = null,
                            tint = tint
                        )
                        Text(text = entry.label, kind = CouiTextKind.GroupTitle, color = tint)
                    }
                }
            }
        }
    }

    /* ===== Shared pieces ===== */

    @Composable
    private fun rememberDialogPlacement(): CouiDialogPlacement {
        val density = LocalDensity.current
        val widthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
        return if (widthDp >= 600.dp) CouiDialogPlacement.Center else CouiDialogPlacement.Bottom
    }

    @Composable
    private fun rememberDialogMaterial(
        dark: Boolean = CouiTheme.isDark
    ): Pair<CouiDialogMaterial?, CouiBackdrop?> {
        val backdrop = rememberCouiWindowBackdrop()
        val material = if (CouiDialogDefaults.isMaterialSupported() && backdrop != null) {
            CouiDialogDefaults.material(dark)
        } else {
            null
        }
        return material to backdrop
    }

    private fun itemDividerIndent(): Dp =
        CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing

    @Composable
    private fun Chevron() {
        val colors = CouiPageDefaults.themeColors()
        CouiIcon(
            modifier = Modifier.padding(start = 4.dp).size(18.dp),
            imageVector = CouiIcons.Outlined.Next,
            contentDescription = null,
            tint = colors.summary
        )
    }

    /**
     * 统一设置行：图标 + 标题 + 可选摘要 + 尾部内容。
     * onClick 为空的行走只读装配，交互由尾部控件负责。
     */
    @Composable
    private fun SettingItem(
        icon: ImageVector,
        title: String,
        modifier: Modifier = Modifier,
        summary: String? = null,
        enabled: Boolean = true,
        dark: Boolean = CouiTheme.isDark,
        position: GroupItemPosition = GroupItemPosition.SINGLE,
        onClick: (() -> Unit)? = null,
        trailing: @Composable () -> Unit = {}
    ) {
        val colors = CouiPageDefaults.themeColors()
        Item(
            modifier = Modifier
                .defaultMinSize(minHeight = groupItemMinHeight(position))
                .then(modifier),
            icon = {
                CouiIcon(
                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) colors.title else colors.disabled
                )
            },
            summary = if (summary == null) null else {
                {
                    Text(
                        text = summary,
                        kind = CouiTextKind.ItemSummary,
                        color = if (enabled) colors.summary else colors.disabled,
                        textAlign = TextAlign.Start
                    )
                }
            },
            trailing = trailing,
            onClick = onClick,
            enabled = enabled,
            dark = dark,
            contentPadding = groupItemContentPadding(position)
        ) {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start
            )
        }
    }

    @Composable
    private fun SettingSwitchItem(
        icon: ImageVector,
        title: String,
        checked: Boolean,
        enabled: Boolean = true,
        position: GroupItemPosition = GroupItemPosition.SINGLE,
        onCheckedChange: (Boolean) -> Unit
    ) {
        val dark = CouiTheme.isDark
        val view = LocalView.current
        val source = remember { MutableInteractionSource() }
        val colors = CouiPageDefaults.themeColors()
        Item(
            modifier = Modifier
                .defaultMinSize(minHeight = groupItemMinHeight(position))
                .couiButtonFeedback(dark, source, enabled, list = true)
                .toggleable(
                    value = checked,
                    interactionSource = source,
                    indication = null,
                    enabled = enabled,
                    role = Role.Switch
                ) { target ->
                    view.performCouiHapticFeedback(CouiHapticFeedback.Switch)
                    onCheckedChange(target)
                },
            icon = {
                CouiIcon(
                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) colors.title else colors.disabled
                )
            },
            trailing = {
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    onDragCheckedChange = onCheckedChange,
                    interactionSource = source,
                    enabled = enabled
                )
            },
            enabled = enabled,
            dark = dark,
            contentPadding = groupItemContentPadding(position)
        ) {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start
            )
        }
    }

    @Composable
    private fun CouiProgressIndicator(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            CouiProgressBarWidget(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                progress = clamped,
                playing = true,
                onSeek = null,
                showConicLight = CouiTheme.isDark,
                thickness = 6.dp
            )
        } else {
            val scheme = CouiTheme.colorScheme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CouiCapsuleShape)
                    .background(scheme.onSurface.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .fillMaxHeight()
                        .background(scheme.controlAccent)
                )
            }
        }
    }

    @Composable
    private fun DialogBody(text: String, monospace: Boolean = false) {
        val scheme = CouiTheme.colorScheme
        val style = CouiTheme.typography.body.let {
            if (monospace) it.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)
            else it.copy(fontSize = 14.sp, lineHeight = 21.sp)
        }
        SelectionContainer {
            Box(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                BasicText(
                    text = text,
                    style = style.copy(color = scheme.onSurface)
                )
            }
        }
    }

    @Composable
    private fun DialogLink(text: String, onClick: () -> Unit) {
        Text(
            text = text,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.accent,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp)
        )
    }

    /* ===== Dialogs ===== */

    @Composable
    private fun DroidspacesDialog() {
        val release = droidspacesRelease
        val savedPath = droidspacesSavedPath
        val scheme = CouiTheme.colorScheme
        val errorColor = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        val confirm = when {
            droidspacesDownloading -> CouiDialogAction(
                text = "下载中 ${(droidspacesProgress * 100).toInt()}%",
                onClick = {},
                enabled = false
            )
            droidspacesLoading -> CouiDialogAction(
                text = "关闭",
                onClick = { droidspacesDialogVisible = false }
            )
            release == null -> CouiDialogAction(
                text = "重试",
                onClick = { loadDroidspacesRelease() },
                style = CouiDialogActionStyle.Primary
            )
            savedPath != null -> CouiDialogAction(
                text = "打开 KernelSU",
                onClick = {
                    droidspacesDialogVisible = false
                    launchManager()
                },
                style = CouiDialogActionStyle.Primary
            )
            else -> CouiDialogAction(
                text = "下载",
                onClick = { downloadDroidspacesModule() },
                style = CouiDialogActionStyle.Primary
            )
        }
        val dismiss = if (droidspacesDownloading || droidspacesLoading) null else {
            CouiDialogAction(text = "关闭", onClick = { droidspacesDialogVisible = false })
        }
        Dialog(
            onDismissRequest = { if (!droidspacesDownloading) droidspacesDialogVisible = false },
            title = "Droidspaces 模块",
            placement = placement,
            confirmAction = confirm,
            dismissAction = dismiss,
            material = material,
            backdrop = backdrop,
            visible = droidspacesDialogVisible
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                when {
                    droidspacesLoading -> BasicText(
                        text = "正在获取最新 release…",
                        style = CouiTheme.typography.body.copy(
                            fontSize = 14.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    )
                    release == null -> BasicText(
                        text = droidspacesError ?: "获取最新 release 失败",
                        style = CouiTheme.typography.body.copy(
                            fontSize = 14.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    )
                    else -> {
                        Text(
                            text = "最新版本 ${release.version}",
                            kind = CouiTextKind.ItemTitle,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Start
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${release.assetName} · ${formatSize(release.assetSize)}",
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                        Spacer(Modifier.height(12.dp))
                        if (savedPath == null) {
                            DialogBody(release.changelog.ifBlank { "无更新说明" })
                        } else {
                            Text(
                                text = "已保存到：",
                                kind = CouiTextKind.ItemSummary,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Start
                            )
                            Spacer(Modifier.height(4.dp))
                            SelectionContainer {
                                BasicText(
                                    text = savedPath,
                                    style = CouiTheme.typography.body.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = scheme.onSurface
                                    )
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            BasicText(
                                text = "请到 KernelSU 管理器 → 模块 → 安装，选择该文件刷入。",
                                style = CouiTheme.typography.body.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Start
                                )
                            )
                        }
                        droidspacesError?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = it,
                                kind = CouiTextKind.ItemSummary,
                                color = errorColor,
                                textAlign = TextAlign.Start
                            )
                        }
                        if (droidspacesDownloading) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "正在下载 ${(droidspacesProgress * 100).toInt()}%",
                                kind = CouiTextKind.ItemSummary,
                                color = scheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                            Spacer(Modifier.height(6.dp))
                            CouiProgressIndicator(droidspacesProgress)
                        }
                    }
                }
            }
        }
    }

    private fun installApk(file: File): Boolean {
        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, "请允许安装未知应用后再次点击安装", Toast.LENGTH_LONG).show()
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName")
                    )
                )
            }
            return false
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            true
        }.getOrElse {
            updateError = "无法启动安装器：${it.message}"
            false
        }
    }

    @Composable
    private fun UpdateDialog() {
        var lastInfo by remember { mutableStateOf(pendingUpdate) }
        if (pendingUpdate != null) lastInfo = pendingUpdate
        val info = lastInfo ?: return
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val scheme = CouiTheme.colorScheme
        val errorColor = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        Dialog(
            onDismissRequest = { if (!updateDownloading) updateDialogVisible = false },
            title = "发现新版本 ${info.version}",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = when {
                    updateDownloading -> "下载中 ${(updateProgress * 100).toInt()}%"
                    pendingApk != null -> "安装"
                    else -> "立即更新"
                },
                onClick = {
                    val ready = pendingApk
                    if (ready != null) {
                        if (installApk(ready)) updateDialogVisible = false
                    } else {
                        updateDownloading = true
                        updateError = null
                        updateProgress = 0f
                        scope.launch {
                            val result = runCatching {
                                UpdateChecker.download(context, info) { p -> updateProgress = p }
                            }
                            updateDownloading = false
                            result.onSuccess { file ->
                                if (!UpdateChecker.verifySignature(context, file)) {
                                    file.delete()
                                    updateError = "安装包签名与当前应用不一致"
                                } else {
                                    pendingApk = file
                                    if (installApk(file)) updateDialogVisible = false
                                }
                            }.onFailure {
                                updateError = it.message ?: "下载失败"
                            }
                        }
                    }
                },
                enabled = !updateDownloading,
                style = CouiDialogActionStyle.Primary
            ),
            dismissAction = CouiDialogAction(
                text = "稍后",
                onClick = { updateDialogVisible = false },
                enabled = !updateDownloading
            ),
            material = material,
            backdrop = backdrop,
            visible = updateDialogVisible
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                Text(
                    text = "当前 ${BuildConfig.VERSION_NAME}  ·  来源 ${info.source}",
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Start
                )
                if (updateDownloading) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "正在下载 ${(updateProgress * 100).toInt()}%",
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(6.dp))
                    CouiProgressIndicator(updateProgress)
                } else {
                    Spacer(Modifier.height(12.dp))
                    DialogBody(info.changelog.ifBlank { "无更新说明" })
                    updateError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = it,
                            kind = CouiTextKind.ItemSummary,
                            color = errorColor,
                            textAlign = TextAlign.Start
                        )
                        DialogLink("打开浏览器下载") { uriHandler.openUri(info.pageUrl) }
                    }
                }
            }
        }
    }

    @Composable
    private fun DonateDialog() {
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        Dialog(
            onDismissRequest = { showDonate = false },
            title = "支持开发者",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "关闭",
                onClick = { showDonate = false },
                style = CouiDialogActionStyle.Primary
            ),
            material = material,
            backdrop = backdrop,
            visible = showDonate
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DonateQr(
                        label = "微信赞赏",
                        assetPath = "donate/wechat.png",
                        modifier = Modifier.weight(1f)
                    )
                    DonateQr(
                        label = "支付宝",
                        assetPath = "donate/alipay.png",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    @Composable
    private fun DonateQr(label: String, assetPath: String, modifier: Modifier = Modifier) {
        val context = LocalContext.current
        val bitmap = remember(assetPath) {
            runCatching {
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            }.getOrNull()
        }
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(CouiShape(14.dp, 2f))
                )
            }
            Text(
                text = label,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    @Composable
    private fun LicenseDetailDialog() {
        var lastItem by remember { mutableStateOf(aboutLicense) }
        if (aboutLicense != null) lastItem = aboutLicense
        val item = lastItem ?: return
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val scheme = CouiTheme.colorScheme
        val accent = scheme.accent
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        val contents = remember(item) {
            item.licenses.map { license ->
                val body = license.content?.takeIf { it.isNotBlank() }
                    ?: license.asset?.let { asset ->
                        runCatching {
                            context.assets.open(asset).bufferedReader().use { it.readText() }
                        }.getOrNull()
                    }
                license to body
            }
        }
        Dialog(
            onDismissRequest = { aboutLicense = null },
            title = item.name,
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "关闭",
                onClick = { aboutLicense = null },
                style = CouiDialogActionStyle.Primary
            ),
            material = material,
            backdrop = backdrop,
            visible = aboutLicense != null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                if (item.licenses.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.licenses.forEach { LicenseChip(it.name) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                SelectionContainer {
                    Box(modifier = Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (contents.isEmpty()) {
                                Text(
                                    text = "未声明许可证文本",
                                    kind = CouiTextKind.ItemSummary,
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Start
                                )
                            }
                            contents.forEach { (license, body) ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = license.name,
                                        kind = CouiTextKind.ItemTitle,
                                        color = accent,
                                        textAlign = TextAlign.Start
                                    )
                                    BasicText(
                                        text = body ?: "未内置许可证文本",
                                        style = CouiTheme.typography.body.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = scheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                item.website?.let { url ->
                    DialogLink("访问主页") { uriHandler.openUri(url) }
                }
            }
        }
    }

    /* ===== Home ===== */

    @Composable
    private fun HomeScreen(
        inner: PaddingValues,
        listState: LazyListState,
        behavior: CouiTopAppBarScrollBehavior
    ) {
        val density = LocalDensity.current
        val contentPadding = remember(behavior.state, inner, density) {
            behavior.state.contentPadding(inner, density).plus(top = 4.dp, bottom = 16.dp)
        }
        LazyColumn(
            state = listState,
            overscrollEffect = rememberCouiOverscrollEffect(),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(inner),
            contentPadding = contentPadding
        ) {
            item {
                StatusCard(granted = binderReady && authorized)
            }
            item {
                PrimaryActionCard()
            }
            item {
                HomeEntriesCard()
            }
            item {
                InfoCard(
                    kernelVersion = kernelVersion,
                    exploit = exploit,
                    exploitChoices = exploitChoices(),
                    onSelectExploit = { selectExploit(it) },
                    deviceModel = deviceModel,
                    fingerprint = Build.FINGERPRINT,
                    selinux = selinuxText
                )
            }
        }
    }

    @Composable
    private fun StatusCard(granted: Boolean) {
        val dark = CouiTheme.isDark
        val colors = CouiPageDefaults.themeColors(dark)
        val backendName = PrivService.pick()?.label
            ?: if (BuildConfig.LITE) "Stellar" else "Shark Shell"
        val greenBg = if (dark) Color(0xFF142E1D) else Color(0xFFE3F9E8)
        val greenTint = if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
        val heroTitleStyle = rememberCouiTextStyle(CouiTextKind.HomeTitle).copy(
            fontSize = 24.sp,
            lineHeight = 30.sp,
            color = colors.title
        )
        val subtitle = when {
            !granted -> "未连接到 $backendName，请授予权限"
            ksuActive -> "已连接到 $backendName · KernelSU 已激活"
            else -> "已连接到 $backendName，可尝试越狱"
        }
        Group(colors = colors.copy(card = if (granted) greenBg else colors.card)) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 136.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, top = 16.dp, end = 120.dp, bottom = 16.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText(
                            text = if (granted) "$backendName 已授权" else "$backendName 未授权",
                            style = heroTitleStyle
                        )
                        BasicText(
                            text = subtitle,
                            style = CouiTheme.typography.body.copy(
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = colors.title.copy(alpha = 0.78f)
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 18.dp, bottom = 12.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    CouiIcon(
                        modifier = Modifier.size(96.dp),
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = if (granted) greenTint else colors.summary.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }

    @Composable
    private fun PrimaryActionCard() {
        if (!BuildConfig.LITE && !binderReady && !busy && !activating) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiPageDefaults.horizontalMargin)
                    .padding(top = CouiPageDefaults.groupSpacing),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CouiButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    onClick = { startShellActivation() },
                    style = CouiButtonStyle.Primary
                ) {
                    Text(text = "无线调试", kind = CouiTextKind.Button)
                }
                CouiButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    onClick = { showWiredAdb = true },
                    style = CouiButtonStyle.Secondary
                ) {
                    Text(text = "有线 ADB", kind = CouiTextKind.Button)
                }
            }
            return
        }
        val label = when {
            busy -> "运行中…"
            activating -> "连接特权服务中…"
            !binderReady -> if (BuildConfig.LITE) "Stellar 未运行（点击打开）" else "连接特权服务"
            !authorized -> if (BuildConfig.LITE) "授权 Stellar" else "授权特权服务"
            ksuActive -> "校验 / 再次越狱"
            else -> "一键越狱"
        }
        CouiButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .padding(top = CouiPageDefaults.groupSpacing)
                .height(50.dp),
            onClick = {
                if (!busy && !activating) {
                    when {
                        !binderReady -> if (BuildConfig.LITE) {
                            PrivService.openManager(this@MainActivity)
                        } else {
                            startShellActivation()
                        }
                        !authorized -> PrivService.request(REQ_SHIZUKU)
                        else -> runFlow()
                    }
                }
            },
            enabled = !busy && !activating,
            style = CouiButtonStyle.Primary
        ) {
            Text(text = label, kind = CouiTextKind.Button)
        }
    }

    @Composable
    private fun WiredAdbDialog() {
        val scheme = CouiTheme.colorScheme
        val command = remember { SharkShell.adbCommand(this@MainActivity) }
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        val copy = CouiDialogAction(
            text = "复制",
            onClick = {
                runCatching {
                    getSystemService(android.content.ClipboardManager::class.java)
                        .setPrimaryClip(android.content.ClipData.newPlainText("adb", command))
                    addLog("已复制有线 ADB 激活命令")
                }
                showWiredAdb = false
            },
            style = CouiDialogActionStyle.Primary
        )
        val dismiss = CouiDialogAction(text = "取消", onClick = { showWiredAdb = false })
        Dialog(
            onDismissRequest = { showWiredAdb = false },
            title = "有线 ADB 激活",
            placement = placement,
            confirmAction = copy,
            dismissAction = dismiss,
            material = material,
            backdrop = backdrop,
            visible = showWiredAdb
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                BasicText(
                    text = "手机连接电脑并开启 USB 调试后执行：",
                    style = CouiTheme.typography.body.copy(
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                )
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    BasicText(
                        text = command,
                        style = CouiTheme.typography.body.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    )
                }
            }
        }
    }

    @Composable
    private fun HomeEntriesCard() {
        val colors = CouiPageDefaults.themeColors()
        Group(colors = colors) {
            DropdownItem(
                icon = Icons.Filled.Tag,
                title = "ROOT管理器",
                values = managerChoices(),
                selected = manager,
                label = { it.fullLabel },
                position = GroupItemPosition.FIRST
            ) { selectManager(it) }
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = Icons.Filled.Tune,
                title = "拓展功能",
                position = GroupItemPosition.MIDDLE,
                onClick = { pushRoute(AppRoute.EXTRAS) },
                trailing = { Chevron() }
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = Icons.Filled.MenuBook,
                title = "使用手册",
                summary = "首次使用、功能说明与异常处理",
                position = GroupItemPosition.LAST,
                onClick = { pushRoute(AppRoute.MANUAL) },
                trailing = { Chevron() }
            )
        }
    }

    @Composable
    private fun <T> DropdownItem(
        icon: ImageVector,
        title: String,
        values: List<T>,
        selected: T,
        label: (T) -> String,
        position: GroupItemPosition = GroupItemPosition.SINGLE,
        enabled: Boolean = true,
        onSelect: (T) -> Unit
    ) {
        var expanded by remember { mutableStateOf(false) }
        val anchor = rememberCouiMenuAnchor()
        val source = remember { MutableInteractionSource() }
        val colors = CouiPageDefaults.themeColors()
        val dark = CouiTheme.isDark
        Box {
            Item(
                modifier = Modifier
                    .defaultMinSize(minHeight = groupItemMinHeight(position))
                    .couiMenuAnchor(anchor)
                    .couiButtonFeedback(dark, source, enabled, list = true, hoverLocked = expanded)
                    .clickable(
                        interactionSource = source,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { anchor.open { expanded = true } }
                    ),
                icon = {
                    CouiIcon(
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) colors.title else colors.disabled
                    )
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label(selected),
                            kind = CouiTextKind.ItemValue,
                            color = if (enabled) colors.summary else colors.disabled,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CouiIcon(
                            modifier = Modifier.padding(start = 4.dp).size(18.dp),
                            imageVector = CouiIcons.Outlined.Popup,
                            contentDescription = null,
                            tint = if (enabled) colors.summary else colors.disabled
                        )
                    }
                },
                enabled = enabled,
                dark = dark,
                contentPadding = groupItemContentPadding(position)
            ) {
                Text(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = if (enabled) colors.title else colors.disabled,
                    textAlign = TextAlign.Start
                )
            }
            Menu(
                modifier = Modifier.heightIn(max = 360.dp),
                expanded = expanded,
                onDismissRequest = { expanded = false },
                items = values.map { CouiMenuItem(value = it, text = label(it), selected = it == selected) },
                onItemClick = { item ->
                    onSelect(item.value)
                    expanded = false
                },
                anchor = anchor
            )
        }
    }

    @Composable
    private fun InfoCard(
        kernelVersion: String,
        exploit: ExploitKind,
        exploitChoices: List<ExploitKind>,
        onSelectExploit: (ExploitKind) -> Unit,
        deviceModel: String,
        fingerprint: String,
        selinux: String
    ) {
        val colors = CouiPageDefaults.themeColors()
        Group(title = "设备信息", colors = colors) {
            SettingItem(
                icon = Icons.Filled.DeveloperBoard,
                title = "内核版本",
                summary = kernelVersion,
                position = GroupItemPosition.FIRST
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            if (exploitChoices.size > 1) {
                DropdownItem(
                    icon = Icons.Filled.BugReport,
                    title = "漏洞利用方式",
                    values = exploitChoices,
                    selected = exploit,
                    label = { it.fullLabel },
                    position = GroupItemPosition.MIDDLE,
                    onSelect = onSelectExploit
                )
            } else {
                SettingItem(
                    icon = Icons.Filled.BugReport,
                    title = "漏洞利用方式",
                    summary = exploit.fullLabel,
                    position = GroupItemPosition.MIDDLE
                )
            }
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = Icons.Filled.Smartphone,
                title = "设备型号",
                summary = deviceModel,
                position = GroupItemPosition.MIDDLE
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = Icons.Filled.Fingerprint,
                title = "系统指纹",
                summary = fingerprint,
                position = GroupItemPosition.MIDDLE
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = Icons.Filled.Security,
                title = "SELinux 状态",
                summary = selinux,
                position = GroupItemPosition.LAST
            )
        }
    }

    /* ===== Extras ===== */

    @Composable
    private fun ExtrasPage(onBack: () -> Unit) {
        val colors = CouiPageDefaults.themeColors()
        val errorColor = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
        val listState = rememberLazyListState()
        val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
        val density = LocalDensity.current
        LaunchedEffect(exploit) {
            if (BuildConfig.LITE || !supportsUniversal()) {
                universalLoaded = false
                return@LaunchedEffect
            }
            val (rc, text) = withContext(Dispatchers.IO) {
                runRootCommand("cat /proc/kernelsu_manager", 20)
            }
            universalLoaded = rc == 0 && text.isNotEmpty()
            if (!universalLoaded) {
                addLog("Universal KO check failed: rc=$rc ${text.take(80)}")
            }
        }
        val postJailbreakRows = buildList<@Composable (GroupItemPosition) -> Unit> {
            if (exploit != ExploitKind.UNSUPPORTED) {
                if (!BuildConfig.LITE && showsOplusOnlyOptions()) {
                    add { pos ->
                        SettingSwitchItem(
                            icon = Icons.Filled.NotificationsOff,
                            title = "越狱后禁用安全弹窗",
                            checked = antiRootGuard,
                            position = pos,
                            onCheckedChange = { updateAntiRootGuard(it) }
                        )
                    }
                }
                add { pos ->
                    SettingSwitchItem(
                        icon = Icons.Filled.RestartAlt,
                        title = "越狱后软重启",
                        checked = softRebootAfter,
                        position = pos,
                        onCheckedChange = { updateSoftRebootAfter(it) }
                    )
                }
                if (softRebootAfter) {
                    add { pos ->
                        DropdownItem(
                            icon = Icons.Filled.Schedule,
                            title = "软重启时间",
                            values = softRebootDelays,
                            selected = softRebootDelayMin,
                            label = { softRebootDelayLabel(it) },
                            position = pos,
                            onSelect = { updateSoftRebootDelay(it) }
                        )
                    }
                }
                add { pos ->
                    SettingSwitchItem(
                        icon = Icons.Filled.DeleteSweep,
                        title = "越狱后清理模块目录",
                        checked = cleanModulesAfter,
                        position = pos,
                        onCheckedChange = { updateCleanModules(it) }
                    )
                }
                if (!BuildConfig.LITE && showsOplusOnlyOptions()) {
                    add { pos ->
                        SettingSwitchItem(
                            icon = Icons.Filled.RemoveModerator,
                            title = "越狱后卸载内核安全防护",
                            checked = unloadGuard,
                            position = pos,
                            onCheckedChange = { updateUnloadGuard(it) }
                        )
                    }
                }
            }
        }
        val runtimeRows = buildList<@Composable (GroupItemPosition) -> Unit> {
            if (exploit != ExploitKind.UNSUPPORTED) {
                if (!BuildConfig.LITE && supportsChaseRetry()) {
                    add { pos ->
                        SettingSwitchItem(
                            icon = Icons.Filled.Refresh,
                            title = "打偏后追页重试",
                            checked = chaseRetry,
                            position = pos,
                            onCheckedChange = { updateChaseRetry(it) }
                        )
                    }
                }
                if (!BuildConfig.LITE) {
                    add { pos ->
                        SettingSwitchItem(
                            icon = Icons.Filled.PowerSettingsNew,
                            title = "开机自动越狱",
                            checked = autoJailbreak,
                            position = pos,
                            onCheckedChange = { updateAutoJailbreak(it) }
                        )
                    }
                }
            }
            if (supportsSusfs()) {
                add { pos ->
                    SettingSwitchItem(
                        icon = Icons.Filled.Extension,
                        title = "SUSFS 支持",
                        checked = susfsSupport,
                        position = pos,
                        onCheckedChange = { updateSusfsSupport(it) }
                    )
                }
            }
            if (supportsVfs()) {
                add { pos ->
                    SettingSwitchItem(
                        icon = Icons.Filled.AccountTree,
                        title = "VFS 支持",
                        checked = vfsSupport,
                        position = pos,
                        onCheckedChange = { updateVfsSupport(it) }
                    )
                }
            }
        }
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(behavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = {
                        BasicText(
                            text = "拓展功能",
                            style = LocalCouiTextStyle.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = { CouiBackButton(onBack) },
                    scrollBehavior = behavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title)
                )
            }
        ) { inner ->
            val contentPadding = remember(behavior.state, inner, density) {
                behavior.state.contentPadding(inner, density).plus(top = 4.dp, bottom = 16.dp)
            }
            LazyColumn(
                state = listState,
                overscrollEffect = rememberCouiOverscrollEffect(),
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(inner),
                contentPadding = contentPadding
            ) {
                if (postJailbreakRows.isNotEmpty()) {
                    item {
                        Group(title = "越狱后操作", colors = colors) {
                            postJailbreakRows.forEachIndexed { index, row ->
                                if (index > 0) Divider(startIndent = itemDividerIndent(), color = colors.divider)
                                row(groupPosition(index, postJailbreakRows.size))
                            }
                        }
                    }
                }
                if (runtimeRows.isNotEmpty()) {
                    item {
                        Group(title = "运行与兼容", colors = colors) {
                            runtimeRows.forEachIndexed { index, row ->
                                if (index > 0) Divider(startIndent = itemDividerIndent(), color = colors.divider)
                                row(groupPosition(index, runtimeRows.size))
                            }
                        }
                    }
                }
                if (!BuildConfig.LITE && supportsUniversal() && universalLoaded) {
                    item {
                        Group(title = "管理器", colors = colors) {
                            DropdownItem(
                                icon = Icons.Filled.SwapHoriz,
                                title = "管理器热切换",
                                values = hotManagerChoices(),
                                selected = hotManager,
                                label = { it.fullLabel },
                                position = GroupItemPosition.SINGLE,
                                enabled = !hotSwitchBusy
                            ) { target ->
                                hotManager = target
                                switchHotManager(target)
                            }
                        }
                        hotSwitchError?.let {
                            Footer(text = it, color = errorColor)
                        }
                    }
                }
                if (!BuildConfig.LITE && exploit == ExploitKind.CVE61821) {
                    item {
                        Group(
                            title = "Droidspaces 支持",
                            footer = "下载最新的 droidspaces_lkm 模块，保存到 Download/Shark，之后到 KernelSU 管理器刷入。",
                            colors = colors
                        ) {
                            SettingItem(
                                icon = Icons.Filled.Download,
                                title = "下载模块",
                                position = GroupItemPosition.SINGLE,
                                onClick = { openDroidspacesDialog() },
                                trailing = { Chevron() }
                            )
                        }
                    }
                }
            }
        }
    }

    /* ===== Manual ===== */

    @Composable
    private fun ManualPage(onBack: () -> Unit) {
        val context = LocalContext.current
        val colors = CouiPageDefaults.themeColors()
        val listState = rememberLazyListState()
        val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
        val density = LocalDensity.current
        val markdown = remember {
            runCatching {
                val asset = if (BuildConfig.LITE) "manual_lite.md" else "manual.md"
                context.assets.open(asset).bufferedReader().use { it.readText() }
            }.getOrElse { "# 使用手册\n\n手册内容读取失败。" }
        }
        val blocks = remember(markdown) { parseManualMarkdown(markdown) }
        val codeBackground = CouiTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(behavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = {
                        BasicText(
                            text = "使用手册",
                            style = LocalCouiTextStyle.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = { CouiBackButton(onBack) },
                    scrollBehavior = behavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title)
                )
            }
        ) { inner ->
            val contentPadding = remember(behavior.state, inner, density) {
                behavior.state.contentPadding(inner, density).plus(
                    start = 20.dp,
                    top = 12.dp,
                    end = 20.dp,
                    bottom = 24.dp
                )
            }
            LazyColumn(
                state = listState,
                overscrollEffect = rememberCouiOverscrollEffect(),
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(inner),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(blocks) { _, block ->
                    MdBlockView(block, codeBackground)
                }
            }
        }
    }

    /* ===== Logs ===== */

    @Composable
    private fun LogScreen(
        inner: PaddingValues,
        listState: LazyListState,
        behavior: CouiTopAppBarScrollBehavior
    ) {
        val scheme = CouiTheme.colorScheme
        val density = LocalDensity.current
        val contentPadding = remember(behavior.state, inner, density) {
            behavior.state.contentPadding(inner, density).plus(
                start = CouiPageDefaults.horizontalMargin,
                top = 8.dp,
                end = CouiPageDefaults.horizontalMargin,
                bottom = 16.dp
            )
        }
        val state = logs.toList()
        if (state.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .couiVerticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .consumeWindowInsets(inner),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CouiIcon(
                        modifier = Modifier.size(40.dp),
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                    Text(
                        text = "暂无日志",
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            return
        }
        var expandedId by remember { mutableStateOf<Long?>(null) }
        LaunchedEffect(state.size) {
            if (expandedId == null) listState.scrollToItem(state.lastIndex)
        }
        LazyColumn(
            state = listState,
            overscrollEffect = rememberCouiOverscrollEffect(),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(inner),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state, key = { it.id }) { item ->
                val entry = remember(item.text) { SharkLogEntry.parse(item.text) }
                LogEntryCard(
                    entry = entry,
                    expanded = expandedId == item.id,
                    onToggle = {
                        expandedId = if (expandedId == item.id) null else item.id
                    }
                )
            }
        }
    }

    @Composable
    private fun LogEntryCard(entry: SharkLogEntry, expanded: Boolean, onToggle: () -> Unit) {
        val scheme = CouiTheme.colorScheme
        val colors = CouiPageDefaults.themeColors()
        val dark = CouiTheme.isDark
        val source = remember { MutableInteractionSource() }
        val mono = CouiTheme.typography.body.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
        val (chipBg, chipFg) = when (entry.status) {
            SharkLogStatus.SUCCESS ->
                (if (dark) Color(0xFF142E1D) else Color(0xFFE3F9E8)) to
                    (if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN)
            SharkLogStatus.FAIL ->
                (if (dark) Color(0xFF3A1A1A) else Color(0xFFFDE2E2)) to
                    (if (dark) CouiColor.Night.RED else CouiColor.Day.RED)
            SharkLogStatus.WARN ->
                (if (dark) Color(0xFF3A2E1A) else Color(0xFFFFF1D6)) to
                    (if (dark) CouiColor.Night.ORANGE else CouiColor.Day.ORANGE)
            SharkLogStatus.INFO ->
                scheme.onSurface.copy(alpha = 0.08f) to scheme.onSurfaceVariant
        }
        val expandable = entry.detail.isNotBlank()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CouiPageDefaults.shape)
                .background(colors.card)
                .couiButtonFeedback(dark, source, enabled = expandable, list = true)
                .clickable(
                    interactionSource = source,
                    indication = null,
                    enabled = expandable,
                    role = Role.Button,
                    onClick = onToggle
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = entry.title,
                    style = mono.copy(
                        color = colors.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                CouiStatusTag(
                    label = entry.statusText,
                    backgroundColor = chipBg,
                    contentColor = chipFg
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.time,
                    kind = CouiTextKind.GroupTitle,
                    color = colors.summary
                )
                entry.process?.let {
                    Text(text = "comm $it", kind = CouiTextKind.GroupTitle, color = colors.summary)
                }
                entry.uid?.let {
                    Text(text = "uid $it", kind = CouiTextKind.GroupTitle, color = colors.summary)
                }
                entry.pid?.let {
                    Text(text = "pid $it", kind = CouiTextKind.GroupTitle, color = colors.summary)
                }
                Spacer(Modifier.weight(1f))
                if (expandable) {
                    CouiIcon(
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer { rotationZ = if (expanded) 270f else 90f },
                        imageVector = CouiIcons.Outlined.Next,
                        contentDescription = null,
                        tint = colors.summary
                    )
                }
            }
            if (expanded && expandable) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CouiShape(10.dp, 2f))
                        .background(scheme.onSurface.copy(alpha = 0.05f))
                        .padding(10.dp)
                ) {
                    BasicText(
                        text = entry.detail,
                        style = mono.copy(color = colors.summary)
                    )
                }
            }
        }
    }

    /* ===== History ===== */

    @Composable
    private fun HistoryScreen(
        inner: PaddingValues,
        listState: LazyListState,
        behavior: CouiTopAppBarScrollBehavior
    ) {
        LaunchedEffect(Unit) { refreshHistory() }
        val entries = historyEntries
        val scheme = CouiTheme.colorScheme
        val density = LocalDensity.current
        val contentPadding = remember(behavior.state, inner, density) {
            behavior.state.contentPadding(inner, density).plus(top = 4.dp, bottom = 16.dp)
        }
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .couiVerticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .consumeWindowInsets(inner),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CouiIcon(
                        modifier = Modifier.size(40.dp),
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                    Text(
                        text = "暂无记录",
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                overscrollEffect = rememberCouiOverscrollEffect(),
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(inner),
                contentPadding = contentPadding
            ) {
                items(entries) { e ->
                    HistoryEntryCard(
                        entry = e,
                        onClick = {
                            val name = e.fileName
                            lifecycleScope.launch(Dispatchers.IO) {
                                val text = HistoryStore.read(applicationContext, name)
                                withContext(Dispatchers.Main) {
                                    historyDetailText = text
                                    historyDetail = e
                                }
                            }
                        },
                        onExport = { shareHistory(e) }
                    )
                }
            }
        }
    }

    /* 条目右侧滑出导出操作；卡片本体使用 COUI 卡片配色与列表按压反馈。 */
    @Composable
    private fun HistoryEntryCard(entry: HistoryEntry, onClick: () -> Unit, onExport: () -> Unit) {
        val scheme = CouiTheme.colorScheme
        val colors = CouiPageDefaults.themeColors()
        val dark = CouiTheme.isDark
        val scope = rememberCoroutineScope()
        val offset = remember { Animatable(0f) }
        val density = LocalDensity.current
        val actionWidth = with(density) { 88.dp.toPx() }
        val source = remember { MutableInteractionSource() }
        val statusColor = when (entry.result) {
            "SUCCESS" -> if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
            "FAIL" -> if (dark) CouiColor.Night.RED else CouiColor.Day.RED
            else -> colors.summary
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .padding(top = 12.dp)
        ) {
            val reveal = (-offset.value).coerceIn(0f, actionWidth)
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(with(density) { reveal.toDp() })
                        .fillMaxHeight()
                        .clipToBounds()
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(88.dp)
                            .fillMaxHeight()
                            .clip(CouiPageDefaults.shape)
                            .background(scheme.accent)
                            .clickable {
                                scope.launch { offset.animateTo(0f, CouiSwipeRevealDefaults.itemSettleSpec) }
                                onExport()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "导出", kind = CouiTextKind.ItemTitle, color = scheme.onAccent)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = offset.value }
                    .clip(CouiPageDefaults.shape)
                    .background(colors.card)
                    .couiButtonFeedback(dark, source, list = true)
                    .clickable(
                        interactionSource = source,
                        indication = null,
                        role = Role.Button
                    ) {
                        if (offset.value < -1f) {
                            scope.launch { offset.animateTo(0f, CouiSwipeRevealDefaults.itemSettleSpec) }
                        } else {
                            onClick()
                        }
                    }
                    .pointerInput(entry.fileName) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val target = if (offset.value < -actionWidth / 2f) -actionWidth else 0f
                                scope.launch { offset.animateTo(target, CouiSwipeRevealDefaults.itemSettleSpec) }
                            },
                            onDragCancel = {
                                scope.launch { offset.animateTo(0f, CouiSwipeRevealDefaults.itemSettleSpec) }
                            },
                            onHorizontalDrag = { _, delta ->
                                scope.launch {
                                    offset.snapTo((offset.value + delta).coerceIn(-actionWidth, 0f))
                                }
                            }
                        )
                    }
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = entry.manager,
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            text = entry.exploit,
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start
                        )
                        Text(
                            text = entry.startTime,
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.basicMarquee()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val tagColors = listOf(
                                scheme.accent to scheme.onAccent,
                                scheme.accent.copy(alpha = 0.14f) to scheme.accent,
                                scheme.onSurface.copy(alpha = 0.08f) to scheme.onSurfaceVariant
                            )
                            historyTags(entry).forEachIndexed { index, tag ->
                                val (bg, fg) = tagColors.getOrElse(index) { tagColors.last() }
                                CouiStatusTag(label = tag, backgroundColor = bg, contentColor = fg)
                            }
                        }
                    }
                    Text(
                        text = historyValue(entry),
                        kind = CouiTextKind.ItemSummary,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                    CouiIcon(
                        modifier = Modifier.padding(start = 4.dp).size(18.dp),
                        imageVector = CouiIcons.Outlined.Next,
                        contentDescription = null,
                        tint = colors.summary
                    )
                }
            }
        }
    }

    @Composable
    private fun CouiStatusTag(label: String, backgroundColor: Color, contentColor: Color) {
        Box(
            modifier = Modifier
                .clip(CouiShape(6.dp, 2f))
                .background(backgroundColor)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = label,
                kind = CouiTextKind.GroupTitle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }

    @Composable
    private fun HistoryDetailDialog(
        entry: HistoryEntry?,
        text: String,
        onDismiss: () -> Unit,
        onDelete: () -> Unit
    ) {
        var lastEntry by remember { mutableStateOf(entry) }
        if (entry != null) lastEntry = entry
        val displayEntry = lastEntry ?: return
        val scheme = CouiTheme.colorScheme
        val dark = CouiTheme.isDark
        val deleteColor = if (dark) CouiColor.Night.RED else CouiColor.Day.RED
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial(dark)
        Dialog(
            onDismissRequest = onDismiss,
            title = "${displayEntry.startTime}  ${displayEntry.manager}",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "确定",
                onClick = onDismiss,
                style = CouiDialogActionStyle.Primary
            ),
            dismissAction = CouiDialogAction(
                text = "删除",
                onClick = onDelete,
                colors = CouiButtonDefaults.secondaryColors(dark).copy(
                    content = deleteColor,
                    disabledContent = deleteColor.copy(alpha = 0.38f)
                )
            ),
            material = material,
            backdrop = backdrop,
            visible = entry != null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
            ) {
                SelectionContainer {
                    Box(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        BasicText(
                            text = text.ifEmpty { "暂无日志" },
                            style = CouiTheme.typography.body.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = scheme.onSurface
                            )
                        )
                    }
                }
            }
        }
    }

    private fun historyTags(e: HistoryEntry): List<String> = listOfNotNull(
        e.model.takeIf { it.isNotBlank() },
        e.kernel.takeIf { it.isNotBlank() }?.substringBefore('-')
    )

    /* Right-swipe export: copy the run log to cache/export and open the
     * system share sheet through FileProvider. */
    private fun shareHistory(entry: HistoryEntry) {
        lifecycleScope.launch(Dispatchers.IO) {
            val text = HistoryStore.read(applicationContext, entry.fileName)
            val dir = File(cacheDir, "export").apply { mkdirs() }
            val out = File(dir, entry.fileName)
            out.writeText(text)
            val uri = runCatching {
                FileProvider.getUriForFile(
                    applicationContext,
                    "$packageName.fileprovider",
                    out
                )
            }.getOrNull()
            withContext(Dispatchers.Main) {
                if (uri == null) {
                    addLog("Failed to prepare log for sharing")
                    return@withContext
                }
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Shark log ${entry.startTime}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    startActivity(Intent.createChooser(send, "导出日志"))
                }.onFailure { addLog("Failed to open share sheet: $it") }
            }
        }
    }

    private fun historyValue(e: HistoryEntry): String {
        val dur = e.durationMs?.let { String.format(java.util.Locale.US, "%.1fs", it / 1000.0) }
        return when {
            e.result == "SUCCESS" && dur != null -> "成功 $dur"
            e.result == "SUCCESS" -> "成功"
            e.result == "FAIL" && dur != null -> "失败 $dur"
            e.result == "FAIL" -> "失败"
            else -> "进行中"
        }
    }

    /* ===== About ===== */

    @Composable
    private fun AboutHomeScreen(
        inner: PaddingValues,
        listState: LazyListState,
        behavior: CouiTopAppBarScrollBehavior
    ) {
        val uriHandler = LocalUriHandler.current
        val colors = CouiPageDefaults.themeColors()
        val scheme = CouiTheme.colorScheme
        val density = LocalDensity.current
        val contentPadding = remember(behavior.state, inner, density) {
            behavior.state.contentPadding(inner, density).plus(top = 4.dp, bottom = 16.dp)
        }
        val linkRows = listOf<@Composable (GroupItemPosition) -> Unit>(
            { pos ->
                SettingItem(
                    icon = Icons.Filled.Code,
                    title = "查看源代码",
                    summary = "在 GitHub 上查看源代码",
                    position = pos,
                    onClick = { uriHandler.openUri(PROJECT_URL) },
                    trailing = { Chevron() }
                )
            },
            { pos ->
                SettingItem(
                    icon = Icons.Filled.Forum,
                    title = "加入社区",
                    summary = "加入 QQ 群",
                    position = pos,
                    onClick = { uriHandler.openUri("https://qun.qq.com/universal-share/share?ac=1&authKey=eE6%2FYVLY%2BFHI2Jp1Zl41xbKG8RF68rLFFsYyiVEX8jXZ8q1vUt%2Fx8qRNuVwXUX%2BN&busi_data=eyJncm91cENvZGUiOiIzMzIxNTgyNzMiLCJ0b2tlbiI6InF0dElWSE1oaFdIRVQzc3dEM2dkVEplR1FMKzdsQWI5Zm83cnBKVVdpdEtpZ2IyVDRHVzdFU3RtL2JpczdtdUUiLCJ1aW4iOiIzMzQ0ODI1NTI5In0%3D&data=Sk6L8EVerfFbnZ9vvaFh8A7VLTyPXMxQLGi5k745ItjvgiYSuIltQO8nDA6llZ0Y6MKw25z0LT3uMNGui0QJjQ&svctype=4&tempid=h5_group_info") },
                    trailing = { Chevron() }
                )
            },
            { pos ->
                SettingItem(
                    icon = Icons.Filled.BugReport,
                    title = "问题反馈",
                    summary = "在 GitHub Issues 提交问题",
                    position = pos,
                    onClick = { uriHandler.openUri("$PROJECT_URL/issues") },
                    trailing = { Chevron() }
                )
            },
            { pos ->
                SettingItem(
                    icon = Icons.Filled.Refresh,
                    title = "检查更新",
                    summary = "当前 v${BuildConfig.VERSION_NAME}",
                    position = pos,
                    onClick = { checkForUpdatesManually() },
                    trailing = { Chevron() }
                )
            },
            { pos ->
                SettingItem(
                    icon = Icons.Filled.Favorite,
                    title = "支持开发者",
                    summary = "微信 / 支付宝赞赏二维码",
                    position = pos,
                    onClick = { showDonate = true },
                    trailing = { Chevron() }
                )
            },
            { pos ->
                SettingItem(
                    icon = Icons.Filled.Copyright,
                    title = "开放源代码许可",
                    summary = "查看本应用所使用的第三方开源库及其许可证信息",
                    position = pos,
                    onClick = { pushRoute(AppRoute.LICENSES) },
                    trailing = { Chevron() }
                )
            }
        )
        LazyColumn(
            state = listState,
            overscrollEffect = rememberCouiOverscrollEffect(),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(inner),
            contentPadding = contentPadding
        ) {
            item {
                Group(colors = colors) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CouiShape(18.dp, 2f))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.mipmap.ic_launcher_foreground),
                                contentDescription = "Shark",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        }
                        Text(
                            text = if (BuildConfig.LITE) "Shark Lite" else "Shark",
                            kind = CouiTextKind.TopBar,
                            color = colors.title
                        )
                        Text(
                            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary
                        )
                    }
                }
            }
            item {
                Group(colors = colors) {
                    Item(
                        icon = {
                            CouiIcon(
                                modifier = Modifier.size(20.dp),
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = scheme.accent
                            )
                        },
                        onClick = { pushRoute(AppRoute.LICENSES) }
                    ) {
                        Text(
                            text = "App 图标由本项目绘制；第三方组件版权归各自作者所有，完整许可见「开放源代码许可」。",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.title,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
            item {
                Group(title = "项目与支持", colors = colors) {
                    linkRows.forEachIndexed { index, row ->
                        if (index > 0) Divider(startIndent = itemDividerIndent(), color = colors.divider)
                        row(groupPosition(index, linkRows.size))
                    }
                }
            }
        }
    }

    @Composable
    private fun LicensesPage(onBack: () -> Unit) {
        val context = LocalContext.current.applicationContext
        val colors = CouiPageDefaults.themeColors()
        val listState = rememberLazyListState()
        val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
        val density = LocalDensity.current
        val libs by produceState(initialValue = Libs(emptyList(), emptySet()), context) {
            value = withContext(Dispatchers.IO) { readBundledLibraries(context) }
        }
        val localItems = remember {
            localLicenses.map { entry ->
                LicenseItem(
                    name = entry.title,
                    author = entry.summary,
                    website = entry.url,
                    licenses = listOf(
                        LicenseText(entry.licenseName, entry.url, asset = entry.asset)
                    )
                )
            }
        }
        val libraryItems = remember(libs) { libs.libraries.map { it.toLicenseItem() } }
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(behavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = {
                        BasicText(
                            text = "开放源代码许可",
                            style = LocalCouiTextStyle.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = { CouiBackButton(onBack) },
                    scrollBehavior = behavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title)
                )
            }
        ) { inner ->
            val contentPadding = remember(behavior.state, inner, density) {
                behavior.state.contentPadding(inner, density).plus(top = 4.dp, bottom = 16.dp)
            }
            LazyColumn(
                state = listState,
                overscrollEffect = rememberCouiOverscrollEffect(),
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(inner),
                contentPadding = contentPadding
            ) {
                item {
                    Group(title = "本项目与附加组件", colors = colors) {
                        localItems.forEachIndexed { index, item ->
                            if (index > 0) Divider(color = colors.divider)
                            LicenseRow(
                                item = item,
                                position = groupPosition(index, localItems.size),
                                onClick = { aboutLicense = item }
                            )
                        }
                    }
                }
                if (libraryItems.isNotEmpty()) {
                    item {
                        Group(title = "第三方依赖（${libraryItems.size}）", colors = colors) {
                            libraryItems.forEachIndexed { index, item ->
                                if (index > 0) Divider(color = colors.divider)
                                LicenseRow(
                                    item = item,
                                    position = groupPosition(index, libraryItems.size),
                                    onClick = { aboutLicense = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun LicenseChip(text: String) {
        val scheme = CouiTheme.colorScheme
        Box(
            modifier = Modifier
                .clip(CouiShape(6.dp, 2f))
                .background(scheme.accent.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(text = text, kind = CouiTextKind.GroupTitle, color = scheme.accent)
        }
    }

    @Composable
    private fun LicenseRow(
        item: LicenseItem,
        position: GroupItemPosition,
        onClick: () -> Unit
    ) {
        val colors = CouiPageDefaults.themeColors()
        val hasSummary = !item.author.isNullOrBlank() || item.licenses.isNotEmpty()
        Item(
            modifier = Modifier.defaultMinSize(minHeight = groupItemMinHeight(position)),
            onClick = onClick,
            contentPadding = groupItemContentPadding(position),
            summary = if (!hasSummary) null else {
                {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.author?.takeIf { it.isNotBlank() }?.let { author ->
                            Text(
                                text = author,
                                kind = CouiTextKind.ItemSummary,
                                color = colors.summary,
                                textAlign = TextAlign.Start
                            )
                        }
                        if (item.licenses.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item.licenses.take(3).forEach { LicenseChip(it.name) }
                            }
                        }
                    }
                }
            },
            trailing = {
                item.version?.takeIf { it.isNotBlank() }?.let { version ->
                    Text(
                        text = version,
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        maxLines = 1
                    )
                }
            }
        ) {
            Text(
                text = item.name,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                textAlign = TextAlign.Start
            )
        }
    }
    private fun addLog(line: String) {
        Log.i("PYB110", line)
        val stamp = timeFmt.format(java.util.Date())
        HistoryStore.append("$stamp  $line")
        if (line.startsWith("DG|")) {
            runOnUiThread {
                diagLines.add("$stamp  ${line.removePrefix("DG|")}")
                if (diagLines.size > 2000) diagLines.subList(0, diagLines.size - 2000).clear()
            }
            return
        }
        var failed = false
        val shown = if (line.startsWith("EV|")) {
            val kv = line.removePrefix("EV|").split('|').mapNotNull {
                val i = it.indexOf('='); if (i > 0) it.substring(0, i) to it.substring(i + 1) else null
            }.toMap()
            failed = kv["status"] == "fail" || kv["step"] == "dump"
            val tag = when (kv["status"]) { "ok" -> "[+]"; "fail", "warn" -> "[-]"; else -> "[*]" }
            buildString {
                append(tag).append(' ').append(kv["phase"]).append('/').append(kv["step"])
                kv["ms"]?.let { append(" ").append(it).append("ms") }
                kv["detail"]?.takeIf { it.isNotBlank() }?.let { append(" ").append(it) }
            }
        } else line
        runOnUiThread {
            logs.add(SharkLogLine(nextLogId++, "$stamp  $shown"))
            if (failed && diagLines.isNotEmpty()) {
                diagLines.forEach { line ->
                    logs.add(SharkLogLine(nextLogId++, line))
                }
                diagLines.clear()
            }
            if (logs.size > 4000) logs.removeRange(0, logs.size - 4000)
        }
    }

    private fun refreshHistory() {
        lifecycleScope.launch(Dispatchers.IO) {
            val entries = HistoryStore.list(applicationContext)
            withContext(Dispatchers.Main) { historyEntries = entries }
        }
    }

    private fun refreshAuth() {
        authorized = PrivService.granted()
    }

    private fun refreshKsuAsync() {
        if (PrivService.pick() == null) return
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val (active, se) = readDeviceState()
                withContext(Dispatchers.Main) {
                    ksuActive = active
                    selinuxText = se
                }
            } catch (t: Throwable) {
                // binder 未就绪时静默
            }
        }
    }

    private fun readDeviceState(): Pair<Boolean, String> {
        val p = PrivService.newProcess(
            arrayOf("sh", "-c", "if grep -q '^kernelsu .* Live ' /proc/modules; then echo YES; elif timeout 3 su -c id 2>/dev/null | grep -q uid=0; then echo YES; else echo NO; fi; getenforce"),
            shizukuEnv(), "/"
        )
        val lines = p.getInputStream()
            .bufferedReader().readLines()
        p.waitFor()
        val active = lines.getOrNull(0)?.trim() == "YES"
        val se = mapSelinux(lines.getOrNull(1)?.trim().orEmpty())
        return active to se
    }

    private fun updateAntiRootGuard(value: Boolean) {
        antiRootGuard = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("antiroot_guard", value).apply()
        addLog("Anti-root guard: ${if (value) "on (stop riskdetect HAL; restored on reboot)" else "off"}")
    }

    private fun updateSoftRebootAfter(value: Boolean) {
        softRebootAfter = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("soft_reboot_after", value).apply()
        if (!value) {
            softRebootJob?.cancel()
            softRebootJob = null
        }
        addLog("Soft reboot after jailbreak: ${if (value) "on" else "off"}")
    }

    private fun updateCleanModules(value: Boolean) {
        cleanModulesAfter = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("clean_modules_after", value).apply()
        addLog("Clean module dirs after jailbreak: ${if (value) "on" else "off"}")
    }

    private fun updateSoftRebootDelay(minutes: Int) {
        softRebootDelayMin = minutes
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putInt("soft_reboot_delay_min", minutes).apply()
        addLog("Soft reboot time: ${softRebootDelayLabel(minutes)}")
    }

    private fun softRebootDelayLabel(minutes: Int): String = when (minutes) {
        0 -> "立即"
        1 -> "1Min后"
        2 -> "2Min后"
        3 -> "3Min后"
        else -> "${minutes}Min后"
    }

    private fun updateUnloadGuard(value: Boolean) {
        unloadGuard = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("unload_guard", value).apply()
        addLog("Unload kernel security guard after jailbreak: ${if (value) "on" else "off"}")
    }

    private fun updateSusfsSupport(value: Boolean) {
        susfsSupport = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("susfs_support", value).apply()
        addLog("SUSFS support: ${if (value) "on (load ko after jailbreak)" else "off"}")
    }

    private fun updateVfsSupport(value: Boolean) {
        vfsSupport = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("vfs_support", value).apply()
        addLog("VFS support: ${if (value) "on (load hybridmount ko after jailbreak)" else "off"}")
    }

    private fun updateChaseRetry(value: Boolean) {
        chaseRetry = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("chase_retry", value).apply()
        addLog("Chase retry: ${if (value) "on (retry a missed victim page)" else "off"}")
    }

    private fun updateAutoJailbreak(value: Boolean) {
        autoJailbreak = value
        getSharedPreferences("pyb110", MODE_PRIVATE).edit().putBoolean("auto_jailbreak", value).apply()
        addLog("Boot auto-jailbreak: ${if (value) "on" else "off"}")
        if (!value) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFICATIONS)
        }
        val power = getSystemService(PowerManager::class.java)
        if (!power.isIgnoringBatteryOptimizations(packageName)) {
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:$packageName")
                    )
                )
            }.onFailure { addLog("Battery optimization request failed: $it") }
        }
        if (Build.MANUFACTURER.equals("xiaomi", ignoreCase = true)) {
            showAutoStart = true
        }
    }

    private fun openAutoStartSettings(): Boolean {
        val candidates = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT)
        )
        for (intent in candidates) {
            if (runCatching { startActivity(intent); true }.getOrDefault(false)) return true
        }
        return false
    }

    private fun exploitChoices(): List<ExploitKind> =
        JailbreakCore.methodsFor(kernelVersion).mapNotNull { name ->
            runCatching { ExploitKind.valueOf(name) }.getOrNull()
        }

    private fun selectExploit(kind: ExploitKind) {
        exploit = kind
        getSharedPreferences("pyb110", MODE_PRIVATE).edit()
            .putString("exploit_method", kind.name)
            .apply()
        addLog("Exploit method selected: ${kind.fullLabel}")
    }

    private fun selectManager(kind: ManagerKind) {
        manager = kind
        dynamicSwitching = kind == ManagerKind.DYNAMIC
        if (dynamicSwitching) {
            hotManager = ManagerKind.KERNELSU
        }
        getSharedPreferences("pyb110", MODE_PRIVATE).edit()
            .putString("manager", kind.name)
            .putBoolean("dynamic_switching", dynamicSwitching)
            .apply()
        addLog(
            if (dynamicSwitching) "ROOT manager selected: Dynamic Switching (universal LKM, initial KernelSU)"
            else "ROOT manager selected: ${kind.fullLabel}"
        )
    }

    /**
     * Prefer the App's own KernelSU grant.
     * The hot-switch card must not disappear just because the privileged
     * backend is not running while the App itself already has root.
     */
    private fun runRootCommand(script: String, timeoutSeconds: Long = 8): Pair<Int, String> {
        var directFailure: Pair<Int, String>? = null
        runCatching {
            val p = ProcessBuilder("/system/bin/su", "-c", script).redirectErrorStream(true).start()
            if (p.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                val out = p.inputStream.bufferedReader().readText().trim()
                val result = p.exitValue() to out
                if (result.first == 0) return result
                directFailure = result
            } else {
                p.destroyForcibly()
                directFailure = -2 to "su timeout"
            }
        }
        val fallback = runCatching {
            val p = PrivService.newProcess(arrayOf("su", "-c", script), shizukuEnv(), "/")
            val out = p.getInputStream().bufferedReader().readText().trim()
            p.waitFor() to out
        }.getOrElse { -1 to (it.message ?: "root command failed") }
        return if (fallback.first == 0) fallback else (directFailure ?: fallback)
    }

    private fun switchHotManager(kind: ManagerKind) {
        if (hotSwitchBusy || kind == ManagerKind.DYNAMIC) return
        hotSwitchBusy = true
        lifecycleScope.launch(Dispatchers.IO) {
            val pkg = kind.pkg
            val appInfo = runCatching {
                packageManager.getPackageInfo(pkg, 0).applicationInfo
            }.getOrNull()
            if (appInfo == null) {
                withContext(Dispatchers.Main) {
                    hotSwitchBusy = false
                    addLog("Hot switch -> ${kind.fullLabel} failed: package not installed")
                }
                return@launch
            }
            val apk = appInfo.sourceDir
            val uid = appInfo.uid
            val script = "printf '%s %u %s' '$pkg' $uid '$apk' > /proc/kernelsu_manager"
            val (rc, out) = runRootCommand(script, 20)
            if (rc == 0) {
                runRootCommand("am force-stop '$pkg'", 10)
            }
            withContext(Dispatchers.Main) {
                hotSwitchBusy = false
                if (rc == 0) {
                    hotSwitchError = null
                    addLog("Hot switch -> ${kind.fullLabel} (rc=0)")
                    val intent = packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                        runCatching { startActivity(intent) }
                            .onFailure { addLog("Failed to open ${kind.fullLabel}: $it") }
                    } else {
                        addLog("Manager launch entry not found: $pkg")
                    }
                } else {
                    hotSwitchError = "切换失败：rc=$rc ${out.take(120)}"
                    addLog("Hot switch -> ${kind.fullLabel} failed rc=$rc ${out.take(120)}")
                }
            }
        }
    }

    private fun resolveDeviceName(): String = JailbreakCore.resolveDeviceName()

    private fun refreshStaticStateAsync() {
        lifecycleScope.launch(Dispatchers.IO) {
            val raw = getSELinuxStatusRaw()
            withContext(Dispatchers.Main) { selinuxText = mapSelinux(raw) }
        }
    }

    private fun getSELinuxStatusRaw(): String = try {
        val process = ProcessBuilder("getenforce").start()
        val stdout = process.inputStream.bufferedReader().readText().trim()
        val stderr = process.errorStream.bufferedReader().readText().trim()
        val ok = process.waitFor() == 0
        if (ok) {
            when (stdout) {
                "Enforcing", "Permissive", "Disabled" -> stdout
                else -> "Unknown"
            }
        } else if (stderr.endsWith("Permission denied")) {
            "Enforcing"
        } else {
            "Unknown"
        }
    } catch (t: Throwable) {
        "Unknown"
    }

    private fun mapSelinux(raw: String): String = when (raw) {
        "Enforcing" -> "强制执行 (Enforcing)"
        "Permissive" -> "宽容模式 (Permissive)"
        "Disabled" -> "已禁用"
        else -> "未知"
    }

    private fun shizukuEnv(): Array<String> = arrayOf(
        "PATH=/system/bin:/system/xbin:/data/adb/ksu/bin",
        "HOME=/"
    )

    /** Remove leftover KernelSU/Magisk module trees once the runner is live. */
    private fun cleanModuleDirs() {
        val script =
            "K=\$(pm path '${manager.pkg}' 2>/dev/null | head -n1 | sed 's/^package://'); " +
                "K=\${K%/base.apk}/lib/arm64/libksud.so; " +
                "[ -x \"\$K\" ] || K=/data/adb/ksu/bin/ksud; " +
                "[ -x \"\$K\" ] || K=/data/adb/ksud; " +
                "printf 'find /data/adb/modules /data/adb/modules_update " +
                "/data/adb/modules_updates -mindepth 1 -maxdepth 1 " +
                "-exec rm -rf {} + 2>/dev/null\\n' | \"\$K\" debug su"
        val rc = runCatching {
            PrivService.newProcess(arrayOf("sh", "-c", script), shizukuEnv(), "/").waitFor()
        }.getOrDefault(-1)
        addLog("Module dirs cleanup rc=$rc")
    }

    private fun launchManager() {
        val intent = packageManager.getLaunchIntentForPackage(manager.pkg)
        if (intent == null) {
            addLog("Manager launch entry not found: ${manager.pkg}")
            return
        }
        /* ksud's late-load and the runner already restart the manager; just
         * bring it up (or to the front) once, without force-stopping it and
         * causing a second visible open/close cycle. */
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { startActivity(intent) }
            .onFailure { addLog("Failed to open manager: $it") }
    }

    private fun runFlow() {
        if (!RunLock.tryAcquire()) {
            Toast.makeText(this, "已有越狱任务在运行", Toast.LENGTH_SHORT).show()
            return
        }
        busy = true
        val softReboot = softRebootAfter
        val startedAt = System.currentTimeMillis()
        HistoryStore.start(applicationContext, manager.fullLabel, exploit.fullLabel, kernelVersion, deviceModel)
        lifecycleScope.launch(Dispatchers.IO) {
            var success = false
            var exit = -1
            try {
                if (exploit == ExploitKind.UNSUPPORTED) {
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(
                            applicationContext,
                            "当前机型/内核不受支持：$kernelVersion",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                    return@launch
                }
                if (PrivService.pick() == null) {
                    addLog(if (BuildConfig.LITE) "Stellar/Shizuku 未连接，请先授权"
                    else "Shark Shell 未连接")
                    return@launch
                }
                val (alreadyActive, _) = readDeviceState()
                val ksudPreflight = PrivService.newProcess(
                    arrayOf("sh", "-c",
                        "[ -n \"$(pm path '${manager.pkg}' 2>/dev/null)\" ]"),
                    shizukuEnv(), "/"
                ).waitFor()
                if (ksudPreflight != 0) {
                    addLog("Manager not installed: ${manager.pkg}. Install the manager APK first; ksud is executed from its APK, no bundled copy.")
                    return@launch
                }
                val nativeDir = applicationInfo.nativeLibraryDir
                addLog("Starting ${exploit.fullLabel}")
                val cmd = when (exploit) {
                    ExploitKind.CVE61821 -> arrayOf(
                        if (isPlantCore61821())
                            if (BuildConfig.VIVO_IQOO_SUPPORT &&
                                BuildConfig.VIVO_61821_SUPPORT
                            ) "$nativeDir/libk61821p.so"
                            else "$nativeDir/libk61821x.so"
                        else
                            "$nativeDir/libk61821.so",
                        "run"
                    )
                    ExploitKind.CVE61269 -> arrayOf("$nativeDir/libk61269.so", "run")
                    ExploitKind.CVE61238 -> arrayOf("$nativeDir/libk61238.so", "run")
                    ExploitKind.CVE61258 -> arrayOf(
                        if (BuildConfig.VIVO_IQOO_SUPPORT)
                            "$nativeDir/libk61258.so"
                        else
                            "$nativeDir/libk61258x.so",
                        "run"
                    )
                    ExploitKind.CVE61223 -> arrayOf("$nativeDir/libk61223.so", "run")
                    ExploitKind.CVE66118 -> arrayOf("$nativeDir/libk66118.so", "run")
                    ExploitKind.CVE66127 -> arrayOf("$nativeDir/libk66127.so", "run")
                    ExploitKind.CVE61157 -> arrayOf("$nativeDir/libk61157.so", "run")
                    ExploitKind.WACOM61821 -> arrayOf("$nativeDir/libk61821w.so", "run")
                    ExploitKind.WACOM61821R -> arrayOf("$nativeDir/libk61821r.so", "run")
                    ExploitKind.WACOM61269R -> arrayOf("$nativeDir/libk61821r.so", "run")
                    ExploitKind.WACOM61258 -> arrayOf("$nativeDir/libk61258w.so", "-p", "-s", "-k")
                    ExploitKind.WACOM61258X -> arrayOf("$nativeDir/libk61258WX.so", "run")
                    ExploitKind.UNSUPPORTED -> null
                } ?: run {
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(
                            applicationContext,
                            "当前机型/内核不受支持：$kernelVersion",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                    return@launch
                }
                val rc = runStreaming(cmd, nativeDir)
                exit = rc
                addLog("exploit exit=$rc")
                var (active, se) = readDeviceState()
                /* The 99490 payload verifies "chain done kernelsu_live=true"
                 * itself and returns 0 only then; the immediate probe can
                 * race the manager restart, so trust the payload for it. */
                if (rc == 0 && exploit == ExploitKind.WACOM61258X) active = true
                success = rc == 0 && active
                withContext(Dispatchers.Main) {
                    ksuActive = active
                    selinuxText = se
                }
                addLog(if (active) "KernelSU module loaded" else "KernelSU module not loaded")
                if (rc == 0 && active && !BuildConfig.LITE) {
                    withContext(Dispatchers.IO) {
                        Bootstrap.ensurePrivileges(applicationContext) { addLog(it) }
                    }
                }
                if (rc == 0 && active && cleanModulesAfter) {
                    cleanModuleDirs()
                }
                if (rc == 0 && active && !softReboot) {
                    withContext(Dispatchers.Main) { launchManager() }
                }
                if (softReboot && rc == 0 && active) {
                    val delayMin = softRebootDelayMin

                    softRebootJob?.cancel()
                    softRebootJob = lifecycleScope.launch(Dispatchers.IO) {
                        if (delayMin > 0) {
                            addLog("Jailbreak complete; restarting zygote in ${softRebootDelayLabel(delayMin)}")
                            delay(delayMin * 60_000L)
                        } else {
                            addLog("Jailbreak complete; restarting zygote")
                        }
                        val rebootRc = runCatching {
                            PrivService.newProcess(
                                arrayOf("su", "-c", "setprop ctl.restart zygote"),
                                shizukuEnv(), "/"
                            ).waitFor()
                        }.getOrDefault(-1)
                        if (rebootRc != 0) addLog("Soft reboot failed rc=$rebootRc")
                    }
                }
            } catch (t: Throwable) {
                addLog("ERROR: $t")
            } finally {
                HistoryStore.finish(success, exit, System.currentTimeMillis() - startedAt)
                RunLock.release()
                withContext(Dispatchers.Main) { busy = false }
            }
        }
    }

    private fun runStreaming(cmd: Array<String>, dir: String): Int {
        val cfg = JailbreakCore.EnvConfig(
            kind = exploit.name,
            release = kernelVersion,
            managerKind = manager.name,
            antiRootGuard = if (BuildConfig.LITE) JailbreakCore.isOplusDevice() else antiRootGuard,
            unloadGuard = if (BuildConfig.LITE) JailbreakCore.isOplusDevice() else unloadGuard,
            susfsSupport = susfsSupport,
            vfsSupport = vfsSupport,
            universal = !BuildConfig.LITE && dynamicSwitching && supportsUniversal(),
            chaseRetry = chaseRetry
        )
        val env = JailbreakCore.buildEnv(applicationContext, cfg, dir)
        return JailbreakCore.runStreaming(cmd, env, dir) { addLog(it) }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderListener)
        if (BuildConfig.LITE) {
            Stellar.removeRequestPermissionResultListener(stellarPermissionListener)
            Stellar.removeBinderReceivedListener(stellarBinderListener)
        }
        super.onDestroy()
    }

    private enum class AppTab(val label: String) {
        HOME("首页"),
        LOGS("日志"),
        HISTORY("历史"),
        ABOUT("关于")
    }

    private enum class ExploitKind(val fullLabel: String) {
        CVE61821("CVE-98260-6.18"),
        WACOM61821("CVE-99491-6.18"),
        WACOM61821R("CVE-99491-6.18 real_cred"),
        WACOM61269R("CVE-99491-6.12 real_cred"),
        WACOM61258("CVE-99491-6.12"),
        WACOM61258X("CVE-99490-6.12"),
        CVE61269("CVE-98260-6.12.69"),
        CVE61238("CVE-98260-6.12.38"),
        CVE61258("CVE-98260-6.12.58"),
        CVE61223("CVE-98260-vivo-6.12.23"),
        CVE66118("CVE-98260-6.6.118"),
        CVE66127("CVE-98260-vivo-6.6.127"),
        CVE61157("CVE-98260-6.1.157"),
        UNSUPPORTED("当前机型不支持")
    }

    private enum class ManagerKind(val fullLabel: String, val pkg: String, val manager: String) {
        KERNELSU("KernelSU", "me.weishu.kernelsu", "kernelsu"),
        FINASU("FinaSU", "me.yuki.fina", "finasu"),
        NEXT("KernelSU Next", "com.rifsxd.ksunext", "next"),
        BAKASU("BakaSU", "com.resukisu.resukisu", "bakasu"),
        SUKISU("SukiSU Ultra", "com.sukisu.ultra", "sukisu"),
        YUKISU("YukiSU", "org.rouyashiki.yukisu", "yukisu"),
        SUKISU_NOVA("SukiSU Nova", "com.sukisu.nova", "sukisu_nova"),
        DYNAMIC("Dynamic Switching", "me.weishu.kernelsu", "kernelsu")
    }

    /** The OPPO anti-root actions only exist on the ColorOS family. */
    private fun showsOplusOnlyOptions(): Boolean = JailbreakCore.isOplusDevice()

    /** OriginOS 7 builds load the KSU LKM through the hooks_defend gate. */
    private fun isGateKernel(): Boolean =
        JailbreakCore.isGateKernel(exploit.name, kernelVersion)

    private fun supportsUniversal(): Boolean = JailbreakCore.supportsUniversal(exploit.name)

    private fun supportsSusfs(): Boolean =
        JailbreakCore.supportsSusfs(exploit.name, isGateKernel())

    private fun supportsVfs(): Boolean = JailbreakCore.supportsVfs(exploit.name)

    private fun isPlantCore61821(): Boolean = JailbreakCore.isPlantCore61821(kernelVersion)

    /** The 6.18.21 standalone chain has its own retry, not the page chase. */
    private fun supportsChaseRetry(): Boolean =
        JailbreakCore.supportsChaseRetry(exploit.name, kernelVersion)

    private fun defaultChaseRetry(): Boolean = JailbreakCore.defaultChaseRetry(exploit.name)

    private fun managerChoices(): List<ManagerKind> =
        if (!BuildConfig.LITE && supportsUniversal()) ManagerKind.entries
        else ManagerKind.entries.filter { it != ManagerKind.DYNAMIC }

    private fun hotManagerChoices(): List<ManagerKind> =
        ManagerKind.entries.filter { it != ManagerKind.DYNAMIC }

    companion object {
        private const val REQ_SHIZUKU = 1001
        private const val REQ_LOCAL_NET = 1002
        private const val REQ_NOTIFICATIONS_ACT = 1003
        private const val REQ_NOTIFICATIONS = 1004
    }
}
