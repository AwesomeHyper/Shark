package com.shark.kty

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonColors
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
import com.itos.coui.progressbar.CouiConicProgressRenderer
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
import com.itos.coui.topappbar.TopAppBar
import com.itos.coui.topappbar.TopAppBarButton
import com.shark.kty.backend.channel.ShellChannels
import com.shark.kty.backend.manager.ManagerCatalog
import com.shark.kty.backend.model.BackendProfileMatch
import com.shark.kty.backend.model.ExecutionContext
import kotlinx.coroutines.launch
import java.io.File

private const val PROJECT_URL = "https://github.com/Yunnijian/Shark"
private const val DIALOG_TEXT_CHUNK_LINES = 60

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

private fun chunkText(text: String, linesPerChunk: Int = DIALOG_TEXT_CHUNK_LINES): List<String> {
    if (text.length <= 2048) return listOf(text)
    val lines = text.split('\n')
    if (lines.size <= linesPerChunk) return listOf(text)
    return lines.chunked(linesPerChunk).map { it.joinToString("\n") }
}

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        vm.probeBackend()
        vm.checkForUpdatesOnStart()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        window.isNavigationBarContrastEnforced = false
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.events.collect { event -> handleUiEvent(event) }
            }
        }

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
                    AppRoot()
                }
            }
        }
    }

    private fun handleUiEvent(event: MainUiEvent) {
        when (event) {
            is MainUiEvent.ShowToast -> {
                Toast.makeText(
                    this,
                    event.message,
                    if (event.long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
                ).show()
            }
            is MainUiEvent.LaunchManager -> launchManager(event.managerId)
            is MainUiEvent.InstallApk -> {
                if (installApk(event.file)) vm.onApkInstallerLaunched()
            }
            is MainUiEvent.ShareFile -> shareFile(event.file, event.subject)
        }
    }

    private fun launchManager(managerId: String?) {
        val target = ManagerCatalog.byId(managerId ?: vm.manager.id.value) ?: vm.manager
        val intent = packageManager.getLaunchIntentForPackage(target.packageName)
        if (intent == null) {
            vm.addLog("Manager launch entry not found: ${target.packageName}")
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { startActivity(intent) }
            .onFailure { vm.addLog("Failed to open manager: $it") }
    }

    private fun shareFile(out: File, subject: String) {
        val uri = runCatching {
            FileProvider.getUriForFile(
                applicationContext,
                "$packageName.fileprovider",
                out,
            )
        }.getOrNull()
        if (uri == null) {
            vm.addLog("Failed to prepare log for sharing")
            return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(send, "导出日志"))
        }.onFailure { vm.addLog("Failed to open share sheet: $it") }
    }

    private fun installApk(file: File): Boolean {
        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, "请允许安装未知应用后再次点击安装", Toast.LENGTH_LONG).show()
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName"),
                    ),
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
            vm.reportUpdateError("无法启动安装器：${it.message}")
            false
        }
    }

    /* ===== Root chrome ===== */

    @Composable
    private fun TopBarTitle(text: String) {
        val contentColor = CouiTheme.contentColor
        BasicText(
            text = text,
            style = LocalCouiTextStyle.current.copy(color = contentColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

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
                .windowInsetsPadding(rememberCouiImeInsets()),
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.background,
                topBar = {
                    TopAppBar(
                        title = { TopBarTitle("免责声明与开源协议") },
                    )
                },
            ) { inner ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .consumeWindowInsets(inner)
                        .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 10.dp),
                ) {
                    Text(
                        text = "使用本工具前，请完整阅读以下内容；确认一次后不再弹出。不认同其中任何一条，请立即退出并卸载。",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(CouiPageDefaults.shape)
                            .background(colors.card)
                            .couiVerticalScroll(scroll)
                            .padding(16.dp),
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
                                "12. 作者保留在不另行通知的情况下修改、暂停或终止本项目及其任何功能的权利；条文更新后若您继续使用，即视为接受更新后的全部内容。",
                            ),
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
                                "11. 违反本许可证的，授权将按 §8 终止；在授权终止后继续复制、分发或修改本程序的，可能构成著作权侵权并承担相应法律责任。",
                            ),
                        )
                        Text(
                            text = "— 以上为全部条文 —",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            kind = CouiTextKind.GroupFooter,
                            color = colors.summary.copy(alpha = 0.7f),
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
                                color = scheme.accent,
                            ),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CouiPageDefaults.shape)
                            .background(colors.card),
                    ) {
                        UnderlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            title = "请滑至底部并原样输入上方确认文字",
                            placeholder = "在此输入确认文字",
                            clearable = true,
                            minLines = 1,
                            maxLines = 2,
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
                        style = CouiButtonStyle.Primary,
                    ) {
                        Text(text = "确认并进入", kind = CouiTextKind.Button)
                    }
                    if (!readDone) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "请先滑动到条文最底部",
                            kind = CouiTextKind.GroupFooter,
                            color = colors.summary,
                        )
                    } else if (input.isNotEmpty() && !matched) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "输入内容与要求不一致，请原样输入",
                            kind = CouiTextKind.GroupFooter,
                            color = errorColor,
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
                    .then(windowSource),
            ) {
                if (!vm.legalAccepted) {
                    LegalGate(onAccept = vm::acceptLegal)
                } else {
                    val entries = rememberDecoratedNavEntries(
                        backStack = vm.backStack.toList(),
                        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<AppRoute>()),
                    ) { route ->
                        NavEntry(route) {
                            when (route) {
                                AppRoute.MAIN -> MainTabsPage()
                                AppRoute.EXTRAS -> ExtrasPage(onBack = vm::popRoute)
                                AppRoute.MANUAL -> ManualPage(onBack = vm::popRoute)
                                AppRoute.LICENSES -> LicensesPage(onBack = vm::popRoute)
                            }
                        }
                    }
                    PredictiveBackNavDisplay(
                        entries = entries,
                        preset = CouiBackPreset.CHATGPT,
                        onBack = vm::popRoute,
                    )
                }
            }
            UpdateDialog()
            LicenseDetailDialog()
            DonateDialog()
            HistoryDetailDialog(
                entry = vm.historyDetail,
                text = vm.historyDetailText,
                onDismiss = vm::dismissHistoryDetail,
                onRequestDelete = vm::requestDeleteHistory,
            )
            DeleteHistoryConfirmDialog()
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
        val pagerState = rememberPagerState(initialPage = vm.selectedTabIndex) { AppTab.entries.size }
        val scope = rememberCoroutineScope()
        LaunchedEffect(pagerState.settledPage) {
            vm.selectedTabIndex = pagerState.settledPage
        }
        BackHandler(enabled = vm.backStack.size == 1 && pagerState.currentPage != 0) {
            scope.launch { pagerState.animateScrollToPage(0) }
        }
        val currentTab = AppTab.entries[pagerState.targetPage.coerceIn(AppTab.entries.indices)]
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
            vm.addLog("底栏玻璃材质初始化失败：${error.javaClass.simpleName}: ${error.message}")
        }
        val topTitle = if (currentTab == AppTab.HOME) "Shark" else currentTab.label
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(currentBehavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = { TopBarTitle(topTitle) },
                    scrollBehavior = currentBehavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title),
                )
            },
            bottomBar = {
                AppBottomBar(
                    selectedIndex = pagerState.targetPage.coerceIn(AppTab.entries.indices),
                    pagerState = pagerState,
                    renderer = bottomRenderer,
                    onSelect = { index ->
                        val target = index.coerceIn(AppTab.entries.indices)
                        if (target != pagerState.targetPage) {
                            scope.launch { pagerState.animateScrollToPage(target) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        ) { inner ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                overscrollEffect = null,
                key = { page -> AppTab.entries[page] },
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
        val colors = CouiPageDefaults.themeColors()
        val rendererResult = remember {
            if (Build.VERSION.SDK_INT >= 34) {
                runCatching { CouiFloatingRenderer.standalone() }
            } else {
                null
            }
        }
        val renderer = rendererResult?.getOrNull()
        LaunchedEffect(rendererResult) {
            val error = rendererResult?.exceptionOrNull() ?: return@LaunchedEffect
            Log.e("SharkUI", "TopAppBarButton standalone renderer init failed", error)
        }
        if (Build.VERSION.SDK_INT >= 34 && renderer != null) {
            val density = LocalDensity.current.density
            val contour = LocalCouiContourGlowEnabled.current
            val baseStyle = CouiTopAppBarButtonDefaults.style(dark, search = true)
            val topBarTextStyle = rememberCouiTextStyle(CouiTextKind.TopBar)
            val buttonStyle = remember(baseStyle, dark, colors.title, colors.accent, topBarTextStyle, density, contour) {
                baseStyle.copy(
                    contentColor = colors.title,
                    textStyle = topBarTextStyle,
                    cursorColor = colors.accent,
                    shadow = {
                        CouiTopAppBarButtonDefaults.shadow(dark, it, density, contour, alphaScale = 1f)
                    },
                )
            }
            TopAppBarButton(
                onClick = onBack,
                renderer = renderer,
                style = buttonStyle,
            ) {
                CouiIcon(
                    modifier = Modifier.size(24.dp),
                    imageVector = CouiIcons.Filled.Back,
                    contentDescription = "返回",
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
                contentAlignment = Alignment.Center,
            ) {
                CouiIcon(
                    modifier = Modifier.size(24.dp),
                    imageVector = CouiIcons.Filled.Back,
                    contentDescription = null,
                    tint = colors.title,
                )
            }
        }
    }

    @Composable
    private fun rememberNavigationItems(): List<CouiNavigationItem> {
        val homeIcon = ImageVector.vectorResource(R.drawable.ic_duotone_home)
        val logsIcon = ImageVector.vectorResource(R.drawable.ic_duotone_logs)
        val historyIcon = ImageVector.vectorResource(R.drawable.ic_duotone_history)
        val aboutIcon = ImageVector.vectorResource(R.drawable.ic_duotone_about)
        return remember(homeIcon, logsIcon, historyIcon, aboutIcon) {
            listOf(
                CouiNavigationItem(AppTab.HOME.label, homeIcon, homeIcon),
                CouiNavigationItem(AppTab.LOGS.label, logsIcon, logsIcon),
                CouiNavigationItem(AppTab.HISTORY.label, historyIcon, historyIcon),
                CouiNavigationItem(AppTab.ABOUT.label, aboutIcon, aboutIcon),
            )
        }
    }

    @Composable
    private fun AppBottomBar(
        selectedIndex: Int,
        pagerState: PagerState,
        renderer: CouiFloatingRenderer?,
        onSelect: (Int) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val items = rememberNavigationItems()
        if (Build.VERSION.SDK_INT >= 34 && renderer != null) {
            val dark = CouiTheme.isDark
            NavigationBar(
                modifier = modifier,
                renderer = renderer,
                items = items,
                selectedIndex = selectedIndex,
                dark = dark,
                material = CouiNavigationBarDefaults.material(dark),
                showSelectionIndicator = true,
                pagerState = pagerState,
                hapticFeedbackEnabled = true,
                onSelection = onSelect,
            )
        } else {
            PlainBottomBar(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = modifier,
            )
        }
    }

    /* API 33 上底栏浮动材质不可用，使用同一套 COUI 配色的平铺栏位。 */
    @Composable
    private fun PlainBottomBar(
        items: List<CouiNavigationItem>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val dark = CouiTheme.isDark
        val scheme = CouiTheme.colorScheme
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(scheme.surface)
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom),
                )
                .height(64.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                key(item.title) {
                    val isSelected = index == selectedIndex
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
                                role = Role.Tab,
                            ) { onSelect(index) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CouiIcon(
                            modifier = Modifier.size(24.dp),
                            imageVector = if (isSelected) item.selectedIcon else item.icon,
                            contentDescription = null,
                            tint = tint,
                        )
                        Text(text = item.title, kind = CouiTextKind.GroupTitle, color = tint)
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
        dark: Boolean = CouiTheme.isDark,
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
    private fun Chevron(enabled: Boolean = true) {
        val colors = CouiPageDefaults.themeColors()
        CouiIcon(
            modifier = Modifier.padding(start = 4.dp).size(18.dp),
            imageVector = CouiIcons.Outlined.Next,
            contentDescription = null,
            tint = if (enabled) colors.summary else colors.disabled,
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
        trailing: @Composable () -> Unit = {},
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
                    tint = if (enabled) colors.title else colors.disabled,
                )
            },
            summary = if (summary == null) {
                null
            } else {
                {
                    Text(
                        text = summary,
                        kind = CouiTextKind.ItemSummary,
                        color = if (enabled) colors.summary else colors.disabled,
                        textAlign = TextAlign.Start,
                    )
                }
            },
            trailing = trailing,
            onClick = onClick,
            enabled = enabled,
            dark = dark,
            contentPadding = groupItemContentPadding(position),
        ) {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start,
            )
        }
    }

    @Composable
    private fun SettingSwitchItem(
        icon: ImageVector,
        title: String,
        checked: Boolean,
        summary: String? = null,
        enabled: Boolean = true,
        position: GroupItemPosition = GroupItemPosition.SINGLE,
        onCheckedChange: (Boolean) -> Unit,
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
                    role = Role.Switch,
                ) { target ->
                    view.performCouiHapticFeedback(CouiHapticFeedback.Switch)
                    onCheckedChange(target)
                },
            icon = {
                CouiIcon(
                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) colors.title else colors.disabled,
                )
            },
            summary = if (summary == null) {
                null
            } else {
                {
                    Text(
                        text = summary,
                        kind = CouiTextKind.ItemSummary,
                        color = if (enabled) colors.summary else colors.disabled,
                        textAlign = TextAlign.Start,
                    )
                }
            },
            trailing = {
                Switch(
                    modifier = Modifier.padding(start = 16.dp),
                    checked = checked,
                    onCheckedChange = null,
                    onDragCheckedChange = onCheckedChange,
                    interactionSource = source,
                    enabled = enabled,
                )
            },
            enabled = enabled,
            dark = dark,
            contentPadding = groupItemContentPadding(position),
        ) {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start,
            )
        }
    }

    @Composable
    private fun CouiProgressIndicator(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        val dark = CouiTheme.isDark
        val conicResult = if (dark) {
            remember { runCatching { CouiConicProgressRenderer() } }
        } else {
            null
        }
        val conicRenderer = conicResult?.getOrNull()
        LaunchedEffect(conicResult) {
            val error = conicResult?.exceptionOrNull() ?: return@LaunchedEffect
            Log.e("SharkUI", "CouiConicProgressRenderer init failed", error)
        }
        CouiProgressBarWidget(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .semantics { contentDescription = "下载进度 ${(clamped * 100).toInt()}%" },
            progress = clamped,
            playing = true,
            onSeek = null,
            renderer = conicRenderer,
            showConicLight = dark && conicRenderer != null,
            thickness = 6.dp,
        )
    }

    @Composable
    private fun DialogBody(text: String, monospace: Boolean = false) {
        val scheme = CouiTheme.colorScheme
        val style = CouiTheme.typography.body.let {
            if (monospace) {
                it.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)
            } else {
                it.copy(fontSize = 14.sp, lineHeight = 21.sp)
            }
        }.copy(color = scheme.onSurface)
        val chunks = remember(text) { chunkText(text) }
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                chunks.forEach { chunk ->
                    BasicText(text = chunk, style = style)
                }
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
                .padding(vertical = 12.dp),
        )
    }

    /* ===== Dialogs ===== */

    @Composable
    private fun UpdateDialog() {
        var lastInfo by remember { mutableStateOf(vm.pendingUpdate) }
        if (vm.pendingUpdate != null) lastInfo = vm.pendingUpdate
        val info = lastInfo ?: return
        val uriHandler = LocalUriHandler.current
        val scheme = CouiTheme.colorScheme
        val errorColor = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        Dialog(
            onDismissRequest = vm::dismissUpdateDialog,
            title = "发现新版本 ${info.version}",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = when {
                    vm.updateDownloading -> "下载中 ${(vm.updateProgress * 100).toInt()}%"
                    vm.pendingApk != null -> "安装"
                    else -> "立即更新"
                },
                onClick = { vm.onUpdateConfirmClick(info) },
                enabled = !vm.updateDownloading,
                style = CouiDialogActionStyle.Primary,
            ),
            dismissAction = CouiDialogAction(
                text = "稍后",
                onClick = vm::dismissUpdateDialog,
                enabled = !vm.updateDownloading,
            ),
            material = material,
            backdrop = backdrop,
            visible = vm.updateDialogVisible,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding),
            ) {
                Text(
                    text = "当前 ${BuildConfig.VERSION_NAME}  ·  来源 ${info.source}",
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
                if (vm.updateDownloading) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "正在下载 ${(vm.updateProgress * 100).toInt()}%",
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(6.dp))
                    CouiProgressIndicator(vm.updateProgress)
                } else {
                    Spacer(Modifier.height(12.dp))
                    DialogBody(info.changelog.ifBlank { "无更新说明" })
                    vm.updateError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = it,
                            kind = CouiTextKind.ItemSummary,
                            color = errorColor,
                            textAlign = TextAlign.Start,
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
            onDismissRequest = { vm.showDonate = false },
            title = "支持开发者",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "关闭",
                onClick = { vm.showDonate = false },
                style = CouiDialogActionStyle.Primary,
            ),
            material = material,
            backdrop = backdrop,
            visible = vm.showDonate,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DonateQr(
                        label = "微信赞赏",
                        assetPath = "donate/wechat.png",
                        modifier = Modifier.weight(1f),
                    )
                    DonateQr(
                        label = "支付宝",
                        assetPath = "donate/alipay.png",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    @Composable
    private fun DonateQr(label: String, assetPath: String, modifier: Modifier = Modifier) {
        val bitmap by produceState<ImageBitmap?>(initialValue = null, assetPath) {
            value = vm.loadQrBitmap(assetPath)
        }
        val qrShape = remember { CouiShape(14.dp, 2f) }
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val loadedBitmap = bitmap
            if (loadedBitmap != null) {
                Image(
                    bitmap = loadedBitmap,
                    contentDescription = label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(qrShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(qrShape)
                        .background(CouiTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                )
            }
            Text(
                text = label,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    @Composable
    private fun LicenseDetailDialog() {
        var lastItem by remember { mutableStateOf(vm.aboutLicense) }
        if (vm.aboutLicense != null) lastItem = vm.aboutLicense
        val item = lastItem ?: return
        val uriHandler = LocalUriHandler.current
        val scheme = CouiTheme.colorScheme
        val accent = scheme.accent
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial()
        val contents by produceState<List<Pair<LicenseText, String?>>?>(initialValue = null, item) {
            value = item.licenses.map { license ->
                val body = license.content?.takeIf { it.isNotBlank() }
                    ?: license.asset?.let { vm.readLicenseAsset(it) }
                license to body
            }
        }
        val monoStyle = CouiTheme.typography.body.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = scheme.onSurface,
        )
        Dialog(
            onDismissRequest = { vm.aboutLicense = null },
            title = item.name,
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "关闭",
                onClick = { vm.aboutLicense = null },
                style = CouiDialogActionStyle.Primary,
            ),
            material = material,
            backdrop = backdrop,
            visible = vm.aboutLicense != null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding),
            ) {
                if (item.licenses.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.licenses.forEach { LicenseChip(it.name) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                val loaded = contents
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        when {
                            loaded == null -> {
                                Text(
                                    text = "正在加载许可证文本…",
                                    kind = CouiTextKind.ItemSummary,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Start,
                                )
                            }
                            loaded.isEmpty() -> {
                                Text(
                                    text = "未声明许可证文本",
                                    kind = CouiTextKind.ItemSummary,
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Start,
                                )
                            }
                            else -> {
                                loaded.forEach { (license, body) ->
                                    val chunks = remember(body) {
                                        chunkText(body ?: "未内置许可证文本")
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = license.name,
                                            kind = CouiTextKind.ItemTitle,
                                            color = accent,
                                            textAlign = TextAlign.Start,
                                        )
                                        chunks.forEach { chunk ->
                                            BasicText(text = chunk, style = monoStyle)
                                        }
                                    }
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

    @Composable
    private fun HistoryDetailDialog(
        entry: HistoryEntry?,
        text: String,
        onDismiss: () -> Unit,
        onRequestDelete: (HistoryEntry) -> Unit,
    ) {
        var lastEntry by remember { mutableStateOf(entry) }
        if (entry != null) lastEntry = entry
        val displayEntry = lastEntry ?: return
        val scheme = CouiTheme.colorScheme
        val dark = CouiTheme.isDark
        val deleteColor = if (dark) CouiColor.Night.RED else CouiColor.Day.RED
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial(dark)
        val themeTint = CouiTheme.materialTintFor(dark)
        val deleteColors = remember(deleteColor, dark, material != null, themeTint) {
            val neutralLayer = if (dark) Color(0x1AFFFFFF) else Color(0x14000000)
            val tinted = themeTint != Color.Unspecified && themeTint.alpha > 0f
            val surface = when {
                material == null || tinted -> neutralLayer
                dark -> Color(0x33FFFFFF)
                else -> Color(0xA6FFFFFF)
            }
            CouiButtonColors(
                surface = surface,
                content = deleteColor,
                disabledSurface = neutralLayer,
                disabledContent = deleteColor.copy(alpha = 0.38f),
            )
        }
        val chunks = remember(text) { chunkText(text.ifEmpty { "暂无日志" }) }
        val monoStyle = CouiTheme.typography.body.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = scheme.onSurface,
        )
        Dialog(
            onDismissRequest = onDismiss,
            title = "${displayEntry.startTime}  ${displayEntry.manager}",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "确定",
                onClick = onDismiss,
                style = CouiDialogActionStyle.Primary,
            ),
            dismissAction = CouiDialogAction(
                text = "删除",
                onClick = { onRequestDelete(displayEntry) },
                colors = deleteColors,
            ),
            material = material,
            backdrop = backdrop,
            visible = entry != null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding),
            ) {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        chunks.forEach { chunk ->
                            BasicText(text = chunk, style = monoStyle)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun DeleteHistoryConfirmDialog() {
        var lastTarget by remember { mutableStateOf(vm.deleteHistoryTarget) }
        if (vm.deleteHistoryTarget != null) lastTarget = vm.deleteHistoryTarget
        val target = lastTarget ?: return
        val dark = CouiTheme.isDark
        val deleteColor = if (dark) CouiColor.Night.RED else CouiColor.Day.RED
        val placement = rememberDialogPlacement()
        val (material, backdrop) = rememberDialogMaterial(dark)
        Dialog(
            visible = vm.deleteHistoryTarget != null,
            onDismissRequest = vm::dismissDeleteHistoryConfirm,
            title = "确认删除该历史记录？",
            message = "${target.startTime} · ${target.manager}\n删除后对应的运行日志文件将无法恢复。",
            placement = placement,
            confirmAction = CouiDialogAction(
                text = "删除",
                onClick = vm::confirmDeleteHistory,
                style = CouiDialogActionStyle.Primary,
                colors = CouiDialogDefaults.primaryActionColors(deleteColor),
            ),
            dismissAction = CouiDialogAction(
                text = "取消",
                onClick = vm::dismissDeleteHistoryConfirm,
            ),
            material = material,
            backdrop = backdrop,
        )
    }

    /* ===== Home ===== */

    @Composable
    private fun HomeScreen(
        inner: PaddingValues,
        listState: LazyListState,
        behavior: CouiTopAppBarScrollBehavior,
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
            contentPadding = contentPadding,
        ) {
            item(key = "status") {
                StatusCard(granted = vm.binderReady && vm.authorized)
            }
            item(key = "primary_action") {
                PrimaryActionCard()
            }
            item(key = "entries") {
                HomeEntriesCard()
            }
            item(key = "info") {
                InfoCard(
                    kernelVersion = vm.kernelVersion,
                    selected = vm.exploit,
                    choices = vm.backendChoices,
                    onSelect = vm::selectExploit,
                    deviceModel = vm.deviceModel,
                    fingerprint = Build.FINGERPRINT,
                    selinux = vm.selinuxText,
                    enabled = !vm.busy,
                )
            }
        }
    }

    @Composable
    private fun StatusCard(granted: Boolean) {
        val dark = CouiTheme.isDark
        val colors = CouiPageDefaults.themeColors(dark)
        val backendName = vm.channelLabel
        val greenBg = if (dark) Color(0xFF142E1D) else Color(0xFFE3F9E8)
        val greenTint = if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
        val heroTitleStyle = rememberCouiTextStyle(CouiTextKind.HomeTitle).copy(
            fontSize = 24.sp,
            lineHeight = 30.sp,
            color = colors.title,
        )
        val subtitle = when {
            !granted -> "未连接到 $backendName，请授予权限"
            vm.ksuActive -> "已连接到 $backendName · KernelSU 已激活"
            else -> "已连接到 $backendName，可尝试越狱"
        }
        Group(colors = colors.copy(card = if (granted) greenBg else colors.card)) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 136.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, top = 16.dp, end = 120.dp, bottom = 16.dp),
                    contentAlignment = Alignment.TopStart,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText(
                            text = if (granted) "$backendName 已授权" else "$backendName 未授权",
                            style = heroTitleStyle,
                        )
                        BasicText(
                            text = subtitle,
                            style = CouiTheme.typography.body.copy(
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = colors.title.copy(alpha = 0.78f),
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 18.dp, bottom = 12.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    CouiIcon(
                        modifier = Modifier.size(96.dp),
                        imageVector = ImageVector.vectorResource(R.drawable.ic_duotone_check_circle),
                        contentDescription = null,
                        tint = if (granted) greenTint else colors.summary.copy(alpha = 0.35f),
                    )
                }
            }
        }
    }

    @Composable
    private fun PrimaryActionCard() {
        val appContext = vm.exploit?.profile?.context == ExecutionContext.APP
        val label = when {
            vm.busy -> "运行中…"
            appContext -> "一键越狱（APP 上下文）"
            !vm.binderReady -> "${vm.channelLabel} 未运行（点击打开）"
            !vm.authorized -> "授权 Stellar / Shizuku"
            vm.ksuActive -> "校验 / 再次越狱"
            else -> "一键越狱"
        }
        CouiButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .padding(top = CouiPageDefaults.groupSpacing)
                .height(50.dp),
            onClick = {
                if (!vm.busy) {
                    when {
                        appContext -> vm.runFlow()
                        !vm.binderReady -> ShellChannels.openManager(this@MainActivity)
                        !vm.authorized -> ShellChannels.request(MainViewModel.REQ_SHIZUKU)
                        else -> vm.runFlow()
                    }
                }
            },
            enabled = !vm.busy,
            style = CouiButtonStyle.Primary,
        ) {
            Text(text = label, kind = CouiTextKind.Button)
        }
    }

    @Composable
    private fun HomeEntriesCard() {
        val colors = CouiPageDefaults.themeColors()
        Group(colors = colors) {
            DropdownItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_tag),
                title = "ROOT管理器",
                values = vm.managerChoices(),
                selected = vm.manager,
                label = { it.displayName },
                position = GroupItemPosition.FIRST,
                enabled = !vm.busy,
                onSelect = vm::selectManager,
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_extras),
                title = "拓展功能",
                position = GroupItemPosition.MIDDLE,
                onClick = { vm.pushRoute(AppRoute.EXTRAS) },
                trailing = { Chevron() },
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_manual),
                title = "使用手册",
                summary = "首次使用、功能说明与异常处理",
                position = GroupItemPosition.LAST,
                onClick = { vm.pushRoute(AppRoute.MANUAL) },
                trailing = { Chevron() },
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
        onSelect: (T) -> Unit,
    ) {
        var expanded by remember { mutableStateOf(false) }
        LaunchedEffect(enabled) {
            if (!enabled && expanded) expanded = false
        }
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
                        onClick = { anchor.open { expanded = true } },
                    ),
                icon = {
                    CouiIcon(
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) colors.title else colors.disabled,
                    )
                },
                trailing = {
                    Row(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .widthIn(max = 160.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label(selected),
                            kind = CouiTextKind.ItemValue,
                            color = if (enabled) colors.summary else colors.disabled,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        CouiIcon(
                            modifier = Modifier.padding(start = 4.dp).size(18.dp),
                            imageVector = CouiIcons.Outlined.Popup,
                            contentDescription = null,
                            tint = if (enabled) colors.summary else colors.disabled,
                        )
                    }
                },
                enabled = enabled,
                dark = dark,
                contentPadding = groupItemContentPadding(position),
            ) {
                Text(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = if (enabled) colors.title else colors.disabled,
                    textAlign = TextAlign.Start,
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
                anchor = anchor,
            )
        }
    }

    @Composable
    private fun InfoCard(
        kernelVersion: String,
        selected: BackendProfileMatch?,
        choices: List<BackendProfileMatch>,
        onSelect: (BackendProfileMatch) -> Unit,
        deviceModel: String,
        fingerprint: String,
        selinux: String,
        enabled: Boolean,
    ) {
        val colors = CouiPageDefaults.themeColors()
        Group(title = "设备信息", colors = colors) {
            SettingItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_kernel),
                title = "内核版本",
                summary = kernelVersion,
                position = GroupItemPosition.FIRST,
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            if (choices.size > 1) {
                DropdownItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_exploit),
                    title = "提权后端",
                    values = choices,
                    selected = selected ?: choices.first(),
                    label = { it.displayLabel },
                    position = GroupItemPosition.MIDDLE,
                    enabled = enabled,
                    onSelect = onSelect,
                )
            } else {
                SettingItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_exploit),
                    title = "提权后端",
                    summary = selected?.displayLabel ?: "当前机型不支持",
                    position = GroupItemPosition.MIDDLE,
                )
            }
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_phone),
                title = "设备型号",
                summary = deviceModel,
                position = GroupItemPosition.MIDDLE,
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_fingerprint),
                title = "系统指纹",
                summary = fingerprint,
                position = GroupItemPosition.MIDDLE,
            )
            Divider(startIndent = itemDividerIndent(), color = colors.divider)
            SettingItem(
                icon = ImageVector.vectorResource(R.drawable.ic_duotone_selinux),
                title = "SELinux 状态",
                summary = selinux,
                position = GroupItemPosition.LAST,
            )
        }
    }

    /* ===== Extras ===== */

    @Composable
    private fun ExtrasPage(onBack: () -> Unit) {
        val colors = CouiPageDefaults.themeColors()
        val listState = rememberLazyListState()
        val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
        val density = LocalDensity.current
        val hasExploit = vm.exploit != null
        val controlsEnabled = hasExploit && !vm.busy
        val postFooter = if (hasExploit) {
            "软重启会重启 Zygote 以恢复完整应用上下文；清理模块目录将在越狱验证通过后清空 /data/adb/modules*。"
        } else {
            "当前机型或内核暂无匹配的提权后端，越狱后操作与内核扩展暂不可用。"
        }
        val runtimeRows = buildList<@Composable (GroupItemPosition) -> Unit> {
            if (hasExploit && vm.supportsSusfs()) {
                add { pos ->
                    SettingSwitchItem(
                        icon = ImageVector.vectorResource(R.drawable.ic_duotone_extension),
                        title = "SUSFS 支持",
                        checked = vm.susfsSupport,
                        enabled = !vm.busy,
                        position = pos,
                        onCheckedChange = vm::updateSusfsSupport,
                    )
                }
            }
            if (hasExploit && vm.supportsVfs()) {
                add { pos ->
                    SettingSwitchItem(
                        icon = ImageVector.vectorResource(R.drawable.ic_duotone_vfs),
                        title = "VFS 支持",
                        checked = vm.vfsSupport,
                        enabled = !vm.busy,
                        position = pos,
                        onCheckedChange = vm::updateVfsSupport,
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
                    title = { TopBarTitle("拓展功能") },
                    navigationIcon = { CouiBackButton(onBack) },
                    scrollBehavior = behavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title),
                )
            },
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
                contentPadding = contentPadding,
            ) {
                item(key = "post_jailbreak") {
                    Group(title = "越狱后操作", footer = postFooter, colors = colors) {
                        SettingSwitchItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_duotone_restart),
                            title = "越狱后软重启",
                            checked = vm.softRebootAfter,
                            enabled = controlsEnabled,
                            position = GroupItemPosition.FIRST,
                            onCheckedChange = vm::updateSoftRebootAfter,
                        )
                        Divider(startIndent = itemDividerIndent(), color = colors.divider)
                        DropdownItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_duotone_clock),
                            title = "软重启时间",
                            values = vm.softRebootDelays,
                            selected = vm.softRebootDelayMin,
                            label = vm::softRebootDelayLabel,
                            enabled = controlsEnabled && vm.softRebootAfter,
                            position = GroupItemPosition.MIDDLE,
                            onSelect = vm::updateSoftRebootDelay,
                        )
                        Divider(startIndent = itemDividerIndent(), color = colors.divider)
                        SettingSwitchItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_duotone_clean),
                            title = "越狱后清理模块目录",
                            checked = vm.cleanModulesAfter,
                            enabled = controlsEnabled,
                            position = GroupItemPosition.LAST,
                            onCheckedChange = vm::updateCleanModules,
                        )
                    }
                }
                if (runtimeRows.isNotEmpty()) {
                    item(key = "runtime_compat") {
                        Group(
                            title = "运行与兼容",
                            footer = "在越狱完成后按当前内核自动加载随包分发的 SUSFS / Hybrid Mount 内核模块。",
                            colors = colors,
                        ) {
                            runtimeRows.forEachIndexed { index, row ->
                                if (index > 0) Divider(startIndent = itemDividerIndent(), color = colors.divider)
                                row(groupPosition(index, runtimeRows.size))
                            }
                        }
                    }
                }
            }
        }
    }

    /* ===== Manual ===== */

    @Composable
    private fun ManualPage(onBack: () -> Unit) {
        val context = LocalContext.current.applicationContext
        val colors = CouiPageDefaults.themeColors()
        val listState = rememberLazyListState()
        val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
        val density = LocalDensity.current
        val blocks by produceState(initialValue = ManualRepository.peekCached(), context) {
            if (value == null) value = ManualRepository.load(context)
        }
        val codeBackground = CouiTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(behavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = { TopBarTitle("使用手册") },
                    navigationIcon = { CouiBackButton(onBack) },
                    scrollBehavior = behavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title),
                )
            },
        ) { inner ->
            val contentPadding = remember(behavior.state, inner, density) {
                behavior.state.contentPadding(inner, density).plus(
                    start = 20.dp,
                    top = 12.dp,
                    end = 20.dp,
                    bottom = 24.dp,
                )
            }
            val loaded = blocks
            if (loaded == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .consumeWindowInsets(inner),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "正在加载使用手册…",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    overscrollEffect = rememberCouiOverscrollEffect(),
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(inner),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = loaded,
                        key = { index, _ -> index },
                        contentType = { _, block -> block::class.simpleName },
                    ) { _, block ->
                        MdBlockView(block, codeBackground)
                    }
                }
            }
        }
    }

    /* ===== Logs ===== */

    @Composable
    private fun LogScreen(
        inner: PaddingValues,
        listState: LazyListState,
        behavior: CouiTopAppBarScrollBehavior,
    ) {
        val scheme = CouiTheme.colorScheme
        val density = LocalDensity.current
        val contentPadding = remember(behavior.state, inner, density) {
            behavior.state.contentPadding(inner, density).plus(
                start = CouiPageDefaults.horizontalMargin,
                top = 8.dp,
                end = CouiPageDefaults.horizontalMargin,
                bottom = 16.dp,
            )
        }
        val logs = vm.logs
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .couiVerticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .consumeWindowInsets(inner),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CouiIcon(
                        modifier = Modifier.size(40.dp),
                        imageVector = ImageVector.vectorResource(R.drawable.ic_duotone_logs),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    )
                    Text(
                        text = "暂无日志",
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            return
        }
        var expandedId by remember { mutableStateOf<Long?>(null) }
        val lastLogId = logs.lastOrNull()?.id
        val isNearBottom by remember {
            derivedStateOf {
                val total = listState.layoutInfo.totalItemsCount
                if (total == 0) {
                    true
                } else {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    lastVisible >= total - 4
                }
            }
        }
        LaunchedEffect(lastLogId) {
            if (
                lastLogId != null &&
                expandedId == null &&
                (isNearBottom || (listState.firstVisibleItemIndex == 0 && logs.size <= 2))
            ) {
                listState.scrollToItem(logs.lastIndex)
            }
        }
        LazyColumn(
            state = listState,
            overscrollEffect = rememberCouiOverscrollEffect(),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(inner),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = logs,
                key = { it.id },
                contentType = { "log" },
            ) { item ->
                LogEntryCard(
                    entry = item.entry,
                    expanded = expandedId == item.id,
                    onToggle = {
                        expandedId = if (expandedId == item.id) null else item.id
                    },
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
            lineHeight = 16.sp,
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
                    onClick = onToggle,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = entry.title,
                    style = mono.copy(
                        color = colors.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                CouiStatusTag(
                    label = entry.statusText,
                    backgroundColor = chipBg,
                    contentColor = chipFg,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = entry.time,
                    kind = CouiTextKind.GroupTitle,
                    color = colors.summary,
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
                        tint = colors.summary,
                    )
                }
            }
            if (expanded && expandable) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CouiShape(10.dp, 2f))
                        .background(scheme.onSurface.copy(alpha = 0.05f))
                        .padding(10.dp),
                ) {
                    BasicText(
                        text = entry.detail,
                        style = mono.copy(color = colors.summary),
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
        behavior: CouiTopAppBarScrollBehavior,
    ) {
        LaunchedEffect(Unit) { vm.refreshHistory() }
        val entries = vm.historyEntries
        val scheme = CouiTheme.colorScheme
        val density = LocalDensity.current
        val contentPadding = remember(behavior.state, inner, density) {
            behavior.state.contentPadding(inner, density).plus(top = 4.dp, bottom = 16.dp)
        }
        var openFileName by remember { mutableStateOf<String?>(null) }
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .couiVerticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .consumeWindowInsets(inner),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CouiIcon(
                        modifier = Modifier.size(40.dp),
                        imageVector = ImageVector.vectorResource(R.drawable.ic_duotone_history),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    )
                    Text(
                        text = "暂无记录",
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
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
                contentPadding = contentPadding,
            ) {
                items(
                    items = entries,
                    key = { it.fileName },
                    contentType = { "history" },
                ) { e ->
                    HistoryEntryCard(
                        entry = e,
                        isOpen = openFileName == e.fileName,
                        onOpenChange = { open ->
                            openFileName = if (open) {
                                e.fileName
                            } else if (openFileName == e.fileName) {
                                null
                            } else {
                                openFileName
                            }
                        },
                        onClick = { vm.openHistoryDetail(e) },
                        onExport = { vm.shareHistory(e) },
                    )
                }
            }
        }
    }

    /* 条目右侧滑出导出操作；揭示区域与卡片位移全部在绘制阶段完成，避免拖动重组。 */
    @Composable
    private fun HistoryEntryCard(
        entry: HistoryEntry,
        isOpen: Boolean,
        onOpenChange: (Boolean) -> Unit,
        onClick: () -> Unit,
        onExport: () -> Unit,
    ) {
        val scheme = CouiTheme.colorScheme
        val colors = CouiPageDefaults.themeColors()
        val dark = CouiTheme.isDark
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val actionWidth = with(density) { 88.dp.toPx() }
        val offset = remember(entry.fileName) { Animatable(if (isOpen) -actionWidth else 0f) }
        var isDragging by remember(entry.fileName) { mutableStateOf(false) }
        val source = remember { MutableInteractionSource() }
        val statusColor = when (entry.result) {
            "SUCCESS" -> if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
            "FAIL" -> if (dark) CouiColor.Night.RED else CouiColor.Day.RED
            else -> colors.summary
        }
        val tags = remember(entry.model, entry.kernel) { historyTags(entry) }
        LaunchedEffect(isOpen, actionWidth) {
            val target = if (isOpen) -actionWidth else 0f
            if (!isDragging) {
                offset.animateTo(target, CouiSwipeRevealDefaults.itemSettleSpec)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .padding(top = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        val revealPx = (-offset.value).coerceIn(0f, actionWidth)
                        if (revealPx > 0.5f) {
                            clipRect(
                                left = if (layoutDirection == LayoutDirection.Ltr) size.width - revealPx else 0f,
                                right = if (layoutDirection == LayoutDirection.Ltr) size.width else revealPx,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .fillMaxHeight()
                        .clip(CouiPageDefaults.shape)
                        .background(scheme.accent)
                        .clickable(enabled = isOpen) {
                            onOpenChange(false)
                            scope.launch { offset.animateTo(0f, CouiSwipeRevealDefaults.itemSettleSpec) }
                            onExport()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "导出", kind = CouiTextKind.ItemTitle, color = scheme.onAccent)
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
                        role = Role.Button,
                    ) {
                        if (offset.value < -1f) {
                            onOpenChange(false)
                            scope.launch { offset.animateTo(0f, CouiSwipeRevealDefaults.itemSettleSpec) }
                        } else {
                            onClick()
                        }
                    }
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction("导出日志") {
                                onExport()
                                true
                            },
                        )
                    }
                    .pointerInput(entry.fileName, actionWidth) {
                        detectHorizontalDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                isDragging = false
                                val open = offset.value < -actionWidth / 2f
                                val target = if (open) -actionWidth else 0f
                                onOpenChange(open)
                                scope.launch { offset.animateTo(target, CouiSwipeRevealDefaults.itemSettleSpec) }
                            },
                            onDragCancel = {
                                isDragging = false
                                val target = if (isOpen) -actionWidth else 0f
                                scope.launch { offset.animateTo(target, CouiSwipeRevealDefaults.itemSettleSpec) }
                            },
                            onHorizontalDrag = { _, delta ->
                                scope.launch {
                                    offset.snapTo((offset.value + delta).coerceIn(-actionWidth, 0f))
                                }
                            },
                        )
                    }
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = entry.manager,
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                        )
                        Text(
                            text = entry.exploit,
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                        )
                        Text(
                            text = entry.startTime,
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val tagColors = listOf(
                                scheme.accent to scheme.onAccent,
                                scheme.accent.copy(alpha = 0.14f) to scheme.accent,
                                scheme.onSurface.copy(alpha = 0.08f) to scheme.onSurfaceVariant,
                            )
                            tags.forEachIndexed { index, tag ->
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
                        modifier = Modifier.padding(start = 12.dp),
                    )
                    CouiIcon(
                        modifier = Modifier.padding(start = 4.dp).size(18.dp),
                        imageVector = CouiIcons.Outlined.Next,
                        contentDescription = null,
                        tint = colors.summary,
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
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = label,
                kind = CouiTextKind.GroupTitle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }

    private fun historyTags(e: HistoryEntry): List<String> = listOfNotNull(
        e.model.takeIf { it.isNotBlank() },
        e.kernel.takeIf { it.isNotBlank() }?.substringBefore('-'),
    )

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
        behavior: CouiTopAppBarScrollBehavior,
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
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_code),
                    title = "查看源代码",
                    summary = "在 GitHub 上查看源代码",
                    position = pos,
                    onClick = { uriHandler.openUri(PROJECT_URL) },
                    trailing = { Chevron() },
                )
            },
            { pos ->
                SettingItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_forum),
                    title = "加入社区",
                    summary = "加入 QQ 群",
                    position = pos,
                    onClick = { uriHandler.openUri("https://qun.qq.com/universal-share/share?ac=1&authKey=eE6%2FYVLY%2BFHI2Jp1Zl41xbKG8RF68rLFFsYyiVEX8jXZ8q1vUt%2Fx8qRNuVwXUX%2BN&busi_data=eyJncm91cENvZGUiOiIzMzIxNTgyNzMiLCJ0b2tlbiI6InF0dElWSE1oaFdIRVQzc3dEM2dkVEplR1FMKzdsQWI5Zm83cnBKVVdpdEtpZ2IyVDRHVzdFU3RtL2JpczdtdUUiLCJ1aW4iOiIzMzQ0ODI1NTI5In0%3D&data=Sk6L8EVerfFbnZ9vvaFh8A7VLTyPXMxQLGi5k745ItjvgiYSuIltQO8nDA6llZ0Y6MKw25z0LT3uMNGui0QJjQ&svctype=4&tempid=h5_group_info") },
                    trailing = { Chevron() },
                )
            },
            { pos ->
                SettingItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_feedback),
                    title = "问题反馈",
                    summary = "在 GitHub Issues 提交问题",
                    position = pos,
                    onClick = { uriHandler.openUri("$PROJECT_URL/issues") },
                    trailing = { Chevron() },
                )
            },
            { pos ->
                SettingItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_refresh),
                    title = "检查更新",
                    summary = "当前 v${BuildConfig.VERSION_NAME}",
                    position = pos,
                    onClick = vm::checkForUpdatesManually,
                    trailing = { Chevron() },
                )
            },
            { pos ->
                SettingItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_heart),
                    title = "支持开发者",
                    summary = "微信 / 支付宝赞赏二维码",
                    position = pos,
                    onClick = { vm.showDonate = true },
                    trailing = { Chevron() },
                )
            },
            { pos ->
                SettingItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_duotone_copyright),
                    title = "开放源代码许可",
                    summary = "查看本应用所使用的第三方开源库及其许可证信息",
                    position = pos,
                    onClick = { vm.pushRoute(AppRoute.LICENSES) },
                    trailing = { Chevron() },
                )
            },
        )
        LazyColumn(
            state = listState,
            overscrollEffect = rememberCouiOverscrollEffect(),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(inner),
            contentPadding = contentPadding,
        ) {
            item(key = "about_header") {
                Group(colors = colors) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CouiShape(18.dp, 2f))
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.mipmap.ic_launcher_foreground),
                                contentDescription = "Shark",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                            )
                        }
                        Text(
                            text = "Shark",
                            kind = CouiTextKind.TopBar,
                            color = colors.title,
                        )
                        Text(
                            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                        )
                    }
                }
            }
            item(key = "about_notice") {
                Group(colors = colors) {
                    Item(
                        icon = {
                            CouiIcon(
                                modifier = Modifier.size(20.dp),
                                imageVector = ImageVector.vectorResource(R.drawable.ic_duotone_about),
                                contentDescription = null,
                                tint = scheme.accent,
                            )
                        },
                        onClick = { vm.pushRoute(AppRoute.LICENSES) },
                    ) {
                        Text(
                            text = "App 图标由本项目绘制；第三方组件版权归各自作者所有，完整许可见「开放源代码许可」。",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.title,
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            }
            item(key = "about_links") {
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
        val colors = CouiPageDefaults.themeColors()
        val listState = rememberLazyListState()
        val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
        val density = LocalDensity.current
        LaunchedEffect(Unit) { vm.loadLicensesAsync() }
        val localItems = remember {
            localLicenses.map { entry ->
                LicenseItem(
                    name = entry.title,
                    author = entry.summary,
                    website = entry.url,
                    licenses = listOf(
                        LicenseText(entry.licenseName, entry.url, asset = entry.asset),
                    ),
                )
            }
        }
        val libraryItems = vm.libraryItems
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(behavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = { TopBarTitle("开放源代码许可") },
                    navigationIcon = { CouiBackButton(onBack) },
                    scrollBehavior = behavior,
                    colors = CouiTopAppBarDefaults.colors(titleColor = colors.title),
                )
            },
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
                contentPadding = contentPadding,
            ) {
                item(key = "local_licenses") {
                    Group(title = "本项目与附加组件", colors = colors) {
                        localItems.forEachIndexed { index, item ->
                            if (index > 0) Divider(color = colors.divider)
                            LicenseRow(
                                item = item,
                                position = groupPosition(index, localItems.size),
                                onClick = { vm.aboutLicense = item },
                            )
                        }
                    }
                }
                if (libraryItems.isNotEmpty()) {
                    item(key = "third_party_licenses") {
                        Group(title = "第三方依赖（${libraryItems.size}）", colors = colors) {
                            libraryItems.forEachIndexed { index, item ->
                                if (index > 0) Divider(color = colors.divider)
                                LicenseRow(
                                    item = item,
                                    position = groupPosition(index, libraryItems.size),
                                    onClick = { vm.aboutLicense = item },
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
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(text = text, kind = CouiTextKind.GroupTitle, color = scheme.accent)
        }
    }

    @Composable
    private fun LicenseRow(
        item: LicenseItem,
        position: GroupItemPosition,
        onClick: () -> Unit,
    ) {
        val colors = CouiPageDefaults.themeColors()
        val hasSummary = !item.author.isNullOrBlank() || item.licenses.isNotEmpty()
        Item(
            modifier = Modifier.defaultMinSize(minHeight = groupItemMinHeight(position)),
            onClick = onClick,
            contentPadding = groupItemContentPadding(position),
            summary = if (!hasSummary) {
                null
            } else {
                {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.author?.takeIf { it.isNotBlank() }?.let { author ->
                            Text(
                                text = author,
                                kind = CouiTextKind.ItemSummary,
                                color = colors.summary,
                                textAlign = TextAlign.Start,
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
                        maxLines = 1,
                    )
                }
            },
        ) {
            Text(
                text = item.name,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                textAlign = TextAlign.Start,
            )
        }
    }
}
