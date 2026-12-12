package com.mirageforge.manager

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import com.mirageforge.manager.ui.theme.trText
import com.mirageforge.manager.ui.theme.tr
import com.mirageforge.manager.ui.theme.LocalAppLang
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.MirageViewModel
import com.mirageforge.manager.ui.component.FloatingBottomBar
import com.mirageforge.manager.ui.component.FloatingBottomBarItem
import com.mirageforge.manager.ui.component.coui.CouiFloatingBottomBar
import com.mirageforge.manager.ui.component.coui.CouiSnackBarHost
import com.mirageforge.manager.ui.component.coui.LocalMirageCouiBackdrop
import com.mirageforge.manager.ui.components.BottomTabItem
import com.mirageforge.manager.ui.components.DualStyleBottomBar
import com.mirageforge.manager.ui.components.MirageCanvasBackdrop
import com.mirageforge.manager.ui.prism.PrismTokens
import com.mirageforge.manager.ui.screens.AboutScreen
import com.mirageforge.manager.ui.screens.AppsScreen
import com.mirageforge.manager.ui.screens.FlightRadarScreen
import com.mirageforge.manager.ui.screens.OtaUpdateScreen
import com.mirageforge.manager.ui.screens.OverviewScreen
import com.mirageforge.manager.ui.screens.SettingsScreen
import com.mirageforge.manager.ui.screens.TemplatesScreen
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.MirageTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MirageViewModel by viewModels {
        val app = application as MirageApp
        MirageViewModel.Factory(app.repository, app.preferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            MirageTheme(prefs = state.prefs) { _ ->
                MirageManagerAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MirageManagerAppRoot(viewModel: MirageViewModel) {
    val state by viewModel.uiState.collectAsState()
    val palette = LocalMiragePalette.current
    val appLang = LocalAppLang.current
    val snackbarHostState = remember { SnackbarHostState() }

    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val pagerScope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    var overlayRoute by rememberSaveable { mutableStateOf("") }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    var dockReceded by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        if (currentTab != pagerState.currentPage) {
            currentTab = pagerState.currentPage
        }
        dockReceded = false
    }
    LaunchedEffect(overlayRoute) {
        dockReceded = false
    }

    val dockScrollConnection = remember(state.prefs.floatingDock) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (state.prefs.floatingDock) {
                    if (available.y < -18f && !dockReceded) {
                        dockReceded = true
                    } else if (available.y > 14f && dockReceded) {
                        dockReceded = false
                    }
                } else if (dockReceded) {
                    dockReceded = false
                }
                return Offset.Zero
            }
        }
    }

    val dockRecedeFraction by animateFloatAsState(
        targetValue = if (dockReceded && state.prefs.floatingDock && overlayRoute.isEmpty()) 1f else 0f,
        animationSpec = PrismTokens.DockSpring,
        label = "prism_dock_recede"
    )
    val dockMotionMod = Modifier.graphicsLayer {
        translationY = dockRecedeFraction * 108.dp.toPx()
        alpha = (1f - dockRecedeFraction * 0.85f).coerceIn(0f, 1f)
        scaleX = 1f - dockRecedeFraction * 0.06f
        scaleY = 1f - dockRecedeFraction * 0.06f
    }

    val selectTab: (Int) -> Unit = { idx ->
        val safeIdx = idx.coerceIn(0, 3)
        currentTab = safeIdx
        dockReceded = false
        if (pagerState.currentPage != safeIdx) {
            pagerScope.launch { pagerState.animateScrollToPage(safeIdx) }
        }
    }

    // Hierarchical system back gesture handling:
    // 1. Overlay (Probe / OTA / About) -> close overlay
    // 2. Non-home tab -> return to Overview (tab 0)
    // 3. Home tab -> double-back within 2s to exit (prevents accidental exit)
    BackHandler {
        when {
            overlayRoute.isNotEmpty() -> overlayRoute = ""
            currentTab != 0 -> selectTab(0)
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2_000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(context, trText(appLang, "再滑一次返回退出 MirageForge", "Swipe back again to exit MirageForge"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val tabs = listOf(
        BottomTabItem(tr("概览", "Overview"), Icons.Rounded.Home),
        BottomTabItem(tr("应用", "Apps"), Icons.Rounded.Apps, badgeCount = state.appRoutes.size),
        BottomTabItem(tr("模板", "Templates"), Icons.Rounded.Memory, badgeCount = state.templates.size),
        BottomTabItem(tr("设置", "Settings"), Icons.Rounded.Settings)
    )

    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val useMiuixLiquidGlassBar = palette.isMiuix &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        state.prefs.floatingDock

    val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
        Box(
            modifier = contentMod
                .fillMaxSize()
                .nestedScroll(dockScrollConnection)
        ) {
            val activePageKey = when (pagerState.currentPage) {
                0 -> "home"
                1 -> "apps"
                2 -> "templates"
                else -> "settings"
            }
            MirageCanvasBackdrop(pageKey = activePageKey)

            val dur = palette.motionDurationMs

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = overlayRoute.isEmpty(),
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> OverviewScreen(
                        state = state,
                        onRefresh = { viewModel.refreshAll() },
                        onReconnect = { viewModel.bootstrap() },
                        onStartDaemon = { viewModel.startDaemon() },
                        onReloadDaemon = { viewModel.reloadDaemon() },
                        onOpenApps = { selectTab(1) },
                        onOpenTemplates = { selectTab(2) },
                        onOpenLogs = { overlayRoute = "probe" },
                        onOpenOta = { overlayRoute = "ota" },
                        onOpenAbout = { overlayRoute = "about" },
                        onToggleSensitive = {
                            viewModel.updatePrefs { it.copy(hideOverviewSensitive = !it.hideOverviewSensitive) }
                        }
                    )

                    1 -> AppsScreen(
                        state = state,
                        onSaveRoute = { pkg, route -> viewModel.saveRoute(pkg, route) },
                        onRemoveRoute = { viewModel.removeRoute(it) },
                        onForceStopApp = { viewModel.forceStopApp(it) },
                        onBatchApplyTemplate = { pkgs, tplId -> viewModel.batchApplyTemplate(pkgs, tplId) },
                        onBatchRemove = { pkgs -> viewModel.batchRemoveRoutes(pkgs) }
                    )

                    2 -> TemplatesScreen(
                        state = state,
                        onSaveTemplate = { viewModel.saveTemplate(it) },
                        onDeleteTemplate = { viewModel.deleteTemplate(it) },
                        onCloneHost = { cb -> viewModel.cloneHostTemplate(cb) },
                        onParseProp = { raw, cb -> viewModel.parseBuildProp(raw, cb) },
                        onEncodeShareCode = { viewModel.encodeShareCode(it) },
                        onDecodeShareCode = { code, cb -> viewModel.decodeShareCode(code, cb) },
                        onSyncOnlineHub = { viewModel.syncOnlineHub(it) },
                        onShowToast = { viewModel.showToast(it) }
                    )

                    else -> SettingsScreen(
                        state = state,
                        onUpdatePrefs = { viewModel.updatePrefs(it) },
                        onSyncEngineToAll = { viewModel.syncEnginePolicyToAllRoutes() },
                        onStartDaemon = { viewModel.startDaemon() },
                        onSaveAutoSpoof = { viewModel.saveAutoSpoof(it) },
                        onOpenProbe = { overlayRoute = "probe" },
                        onOpenOtaScreen = { overlayRoute = "ota" },
                        onExportDiagBundle = { viewModel.exportDiagnosticBundle() },
                        onExportBackup = { viewModel.exportBackup() },
                        onRestoreBackup = { viewModel.restoreBackup(it) }
                    )
                }
            }

            AnimatedContent(
                targetState = overlayRoute,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val entering = targetState.isNotEmpty()
                    val enter = slideInHorizontally(tween(dur)) { w -> if (entering) w / 4 else -w / 6 } + fadeIn(tween(dur))
                    val exit = slideOutHorizontally(tween(dur)) { w -> if (entering) -w / 8 else w / 4 } + fadeOut(tween((dur * 0.8f).toInt()))
                    enter togetherWith exit
                },
                label = "overlayNav"
            ) { route ->
                when (route) {
                    "probe" -> Box(Modifier.fillMaxSize()) {
                        MirageCanvasBackdrop()
                        FlightRadarScreen(
                            state = state,
                            onBack = { overlayRoute = "" },
                            onToggleStream = { viewModel.toggleLiveStream() },
                            onRefreshRadar = { viewModel.refreshRadar() },
                            onClearLogs = { viewModel.clearLogs() },
                            onCaptureProp = { pkg, k, v -> viewModel.captureHighValueProp(pkg, k, v) },
                            onRunRedTeamAudit = { pkg -> viewModel.runRedTeamAudit(pkg) }
                        )
                    }

                    "ota" -> Box(Modifier.fillMaxSize()) {
                        MirageCanvasBackdrop()
                        OtaUpdateScreen(
                            initialOta = state.otaInfo,
                            onBack = { overlayRoute = "" },
                            onShowToast = { viewModel.showToast(it) }
                        )
                    }

                    "about" -> Box(Modifier.fillMaxSize()) {
                        MirageCanvasBackdrop()
                        AboutScreen(
                            onBack = { overlayRoute = "" }
                        )
                    }
                }
            }
        }
    }

    when {
        palette.isCoui -> {
            val couiBackdrop = rememberCouiBackdrop()
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalMirageCouiBackdrop provides couiBackdrop) {
                    mainContent(Modifier.couiBackdrop(couiBackdrop))
                }

                CouiSnackBarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 100.dp)
                )

                AnimatedVisibility(
                    visible = overlayRoute.isEmpty(),
                    enter = slideInVertically(tween(240)) { it } + fadeIn(tween(200)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    CouiFloatingBottomBar(
                        tabs = tabs,
                        selectedIndex = currentTab,
                        onSelect = { selectTab(it) },
                        backdrop = couiBackdrop,
                        floating = state.prefs.floatingDock,
                        modifier = Modifier.then(dockMotionMod)
                    )
                }
            }
        }

        useMiuixLiquidGlassBar -> {
            Api33LiquidScaffold(
                state = state,
                tabs = tabs,
                currentTab = currentTab,
                showBottomBar = overlayRoute.isEmpty(),
                dockMotionMod = dockMotionMod,
                snackbarHostState = snackbarHostState,
                onSelectTab = { selectTab(it) },
                content = mainContent
            )
        }

        else -> {
            Box(modifier = Modifier.fillMaxSize()) {
                mainContent(Modifier)

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 100.dp, start = 16.dp, end = 16.dp)
                )

                AnimatedVisibility(
                    visible = overlayRoute.isEmpty(),
                    enter = slideInVertically(tween(240)) { it } + fadeIn(tween(200)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    if (state.prefs.floatingDock) {
                        DualStyleBottomBar(
                            tabs = tabs,
                            selectedIndex = currentTab,
                            floatingPill = true,
                            onSelect = { selectTab(it) },
                            modifier = Modifier.then(dockMotionMod)
                        )
                    } else {
                        NavigationBar {
                            tabs.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = currentTab == index,
                                    onClick = { selectTab(index) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (tab.badgeCount > 0) {
                                                    Badge { Text(tab.badgeCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Api33LiquidScaffold(
    state: MirageUiState,
    tabs: List<BottomTabItem>,
    currentTab: Int,
    showBottomBar: Boolean,
    dockMotionMod: Modifier,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (Int) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val palette = LocalMiragePalette.current
    val bgColor = palette.canvas
    val liquidBackdrop = rememberLayerBackdrop {
        drawRect(bgColor)
        drawContent()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        content(Modifier.layerBackdrop(liquidBackdrop))

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp, start = 16.dp, end = 16.dp)
        )

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(tween(240)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                .let { inset -> if (inset != 0.dp) 8.dp + inset else 24.dp }
            FloatingBottomBar(
                modifier = Modifier
                    .then(dockMotionMod)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(start = 24.dp, end = 24.dp, bottom = navBottom),
                selectedIndex = currentTab,
                onSelected = onSelectTab,
                backdrop = liquidBackdrop,
                tabsCount = tabs.size,
                isBlurEnabled = state.prefs.liquidGlassEnabled && state.prefs.blurEnabled,
            ) { activateTab ->
                tabs.forEachIndexed { index, tab ->
                    FloatingBottomBarItem(
                        selected = currentTab == index,
                        onClick = { activateTab(index) },
                        modifier = Modifier.defaultMinSize(minWidth = 72.dp)
                    ) {
                        val iconContent: @Composable () -> Unit = {
                            top.yukonga.miuix.kmp.basic.Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                            )
                        }
                        if (tab.badgeCount > 0) {
                            top.yukonga.miuix.kmp.basic.BadgedBox(
                                badge = {
                                    top.yukonga.miuix.kmp.basic.Badge(
                                        containerColor = if (index == 2) palette.crimson else MiuixTheme.colorScheme.primaryContainer,
                                        contentColor = if (index == 2) Color.White else MiuixTheme.colorScheme.onPrimaryContainer
                                    ) {
                                        top.yukonga.miuix.kmp.basic.Text(tab.badgeCount.toString())
                                    }
                                }
                            ) { iconContent() }
                        } else {
                            iconContent()
                        }
                        top.yukonga.miuix.kmp.basic.Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
        }
    }
}
