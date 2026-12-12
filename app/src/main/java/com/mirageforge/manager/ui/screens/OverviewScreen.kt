package com.mirageforge.manager.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.effect.couiButtonFeedback
import com.mirageforge.manager.domain.IpcTransport
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.component.coui.CouiTopBarCircleButton
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import com.mirageforge.manager.ui.components.DualStyleHeroStatusCard
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.InstalledAppIcon
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.PreferenceRow
import com.mirageforge.manager.ui.components.miragePressScale
import com.mirageforge.manager.ui.prism.DotMatrixBarMeter
import com.mirageforge.manager.ui.prism.DotMatrixSparkline
import com.mirageforge.manager.ui.prism.PrismBentoTile
import com.mirageforge.manager.ui.prism.PrismPillAction
import com.mirageforge.manager.ui.prism.PrismSurface
import com.mirageforge.manager.ui.prism.PrismTokens
import com.mirageforge.manager.ui.prism.SiliconDieCanvas
import com.mirageforge.manager.ui.prism.SiliconDieSpec
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private data class CpuClusterStat(
    val label: String,
    val curMhz: Int,
    val maxMhz: Int
)

private data class LiveSystemMetrics(
    val cpuTempC: Float? = null,
    val ramUsedPercent: Float = 0f,
    val batteryPercent: Int = 0,
    val cpuClusters: List<CpuClusterStat> = emptyList()
) {
    val peakMhz: Int get() = cpuClusters.maxOfOrNull { it.curMhz } ?: 0
    val normalizedLoad: Float
        get() {
            val freqRatio = if (cpuClusters.isNotEmpty()) {
                cpuClusters.map { c ->
                    if (c.maxMhz > 0) (c.curMhz.toFloat() / c.maxMhz.toFloat()).coerceIn(0.05f, 1f) else 0.25f
                }.average().toFloat()
            } else {
                (ramUsedPercent / 100f).coerceIn(0.08f, 1f)
            }
            return (freqRatio * 0.65f + (ramUsedPercent / 100f).coerceIn(0f, 1f) * 0.35f).coerceIn(0.06f, 1f)
        }
}

/**
 * MirageForge Prism 2.0 概览页（幻境指挥台）：
 * - 全量重构于 PrismSurface / PrismBentoTile / SiliconDieCanvas / DotMatrixOscilloscope
 * - 兼容 studio（默认幻境指挥台）、list（FinaSU 极简流）、grid（驾驶舱网格）三种布局
 */
@Composable
fun OverviewScreen(
    state: MirageUiState,
    onRefresh: () -> Unit,
    onReconnect: () -> Unit,
    onStartDaemon: () -> Unit,
    onReloadDaemon: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenOta: () -> Unit,
    onOpenAbout: () -> Unit,
    onToggleSensitive: () -> Unit = {}
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current
    val ipc = state.ipcStatus
    val host = state.hostInfo
    val daemonOk = ipc.daemonAlive
    val activeCount = state.appRoutes.size
    val templateCount = state.templates.size
    val sessionCount = state.sessions.size
    val layoutMode = state.prefs.statsLayout // "studio" | "list" | "grid"

    val hostDieSpec = remember(host, palette.accent) {
        SiliconDieSpec.fromHost(host, palette.accent)
    }

    var metrics by remember { mutableStateOf(LiveSystemMetrics()) }
    val loadHistory = remember { mutableStateListOf<Float>() }
    var telemetryExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(context, state.prefs.showSystemMonitor) {
        if (!state.prefs.showSystemMonitor) return@LaunchedEffect
        while (isActive) {
            val sampled = withContext(Dispatchers.IO) { readLiveSystemMetrics(context) }
            metrics = sampled
            loadHistory.add(sampled.normalizedLoad)
            if (loadHistory.size > 24) {
                loadHistory.removeAt(0)
            }
            delay(2_000L)
        }
    }

    LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
    ) {
        item(key = "header") {
            LargePageHeader(
                title = "MirageForge",
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (palette.isCoui) {
                            CouiTopBarCircleButton(onClick = onToggleSensitive) {
                                Icon(
                                    imageVector = if (state.prefs.hideOverviewSensitive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "敏感信息脱敏"
                                )
                            }
                            CouiTopBarCircleButton(onClick = onOpenOta) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = "在线更新")
                            }
                            CouiTopBarCircleButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                            }
                        } else {
                            IconButton(onClick = onToggleSensitive) {
                                Icon(
                                    imageVector = if (state.prefs.hideOverviewSensitive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "敏感信息脱敏",
                                    tint = palette.textSecondary
                                )
                            }
                            IconButton(onClick = onOpenOta) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = "在线更新", tint = palette.textSecondary)
                            }
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = palette.textSecondary)
                            }
                        }
                    }
                }
            )
        }

        if (layoutMode == "studio") {
            // =========================================================================
            // PRISM 2.0 COMMAND DECK ("studio" — 默认旗舰幻境指挥台)
            // =========================================================================
            item(key = "command_hero") {
                PrismCommandHeroCard(
                    daemonOk = daemonOk,
                    connected = ipc.connected,
                    daemonVersion = ipc.daemonVersion.ifBlank { "v2.0" },
                    transportLabel = when (ipc.transport) {
                        IpcTransport.AIDL_UDS -> "UDS · PID ${ipc.daemonPid}"
                        IpcTransport.AIDL_CLI -> "CLI · PID ${ipc.rootServicePid}"
                        IpcTransport.SHELL_FALLBACK -> "SHELL FALLBACK"
                        IpcTransport.DISCONNECTED -> "OFFLINE"
                    },
                    hostSummary = host.marketName.ifBlank { "${host.brand} ${host.model}".trim() }.ifBlank { "等待读取宿主设备" },
                    socSummary = host.socModel.ifBlank { host.cpuHardware }.ifBlank { host.arch },
                    hostDieSpec = hostDieSpec,
                    hideBadge = state.prefs.hideHeroBadge,
                    sensitiveHidden = state.prefs.hideOverviewSensitive,
                    onPrimaryAction = {
                        when {
                            !ipc.connected -> onReconnect()
                            !daemonOk -> onStartDaemon()
                            else -> onReloadDaemon()
                        }
                    },
                    onOpenRadar = onOpenLogs,
                    onToggleSensitive = onToggleSensitive
                )
            }

            // 非对称 6:4 空间 Bento 网格：左 活跃幻境实时队列 / 右 双层高密度瓦片
            item(key = "bento_workspace") {
                val installedMap = remember(state.installedApps) {
                    state.installedApps.associateBy { it.pkg }
                }
                val activeEntries = remember(state.appRoutes, state.templates, installedMap) {
                    state.appRoutes.entries.take(3).map { (pkg, route) ->
                        val appLabel = installedMap[pkg]?.label ?: pkg.substringAfterLast('.')
                        val tplLabel = state.templates[route.tplId]?.name?.ifBlank { route.tplId } ?: route.tplId
                        Triple(pkg, appLabel, tplLabel)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PrismTokens.ScreenHorizontalGutter)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                ) {
                    // Left 60% Bento Tile: Active Mirage Feed
                    PrismBentoTile(
                        modifier = Modifier
                            .weight(1.32f)
                            .fillMaxHeight(),
                        accentOverride = if (activeCount > 0) palette.emerald else palette.accent,
                        onClick = onOpenApps
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (activeCount > 0) palette.emerald else palette.textMuted)
                                    )
                                    Text(
                                        text = "活跃幻境",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = "$activeCount 款",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (activeEntries.isEmpty()) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "尚无幻化应用",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "点击前往应用页分配全息硬件身份 →",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    activeEntries.forEach { (pkg, appName, tplName) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            InstalledAppIcon(pkg = pkg, size = 28.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = appName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = tplName.ifBlank { "默认模板" },
                                                    fontSize = 10.sp,
                                                    color = palette.accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (activeCount > 3) {
                                        Text(
                                            text = "查看全部 $activeCount 款幻化应用 →",
                                            fontSize = 11.sp,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right 40% Stacked Bento Tiles: Templates & Flight Radar
                    Column(
                        modifier = Modifier
                            .weight(0.86f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                    ) {
                        PrismBentoTile(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            accentOverride = palette.accent,
                            onClick = onOpenTemplates
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "硬件模板",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Memory,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = templateCount.toString(),
                                        fontSize = 28.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "SILICON PROFILES",
                                        fontSize = 9.sp,
                                        letterSpacing = 0.6.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }

                        PrismBentoTile(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            accentOverride = if (sessionCount > 0) palette.emerald else palette.accentSecondary,
                            onClick = onOpenLogs
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "探针会话",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Radar,
                                        contentDescription = null,
                                        tint = if (sessionCount > 0) palette.emerald else palette.accentSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = sessionCount.toString(),
                                        fontSize = 28.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (state.isStreaming) "LIVE STREAMING" else "FLIGHT RADAR",
                                        fontSize = 9.sp,
                                        letterSpacing = 0.6.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (state.isStreaming) palette.emerald else palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 点阵 LED 实时硬件遥测面板（带波形示波器 + 可展开集群频点）
            if (state.prefs.showSystemMonitor) {
                item(key = "telemetry_hud") {
                    PrismSurface(
                        onClick = { telemetryExpanded = !telemetryExpanded }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "宿主硬件遥测 HUD",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "2s 采样 · ${hostDieSpec.topologyLabel} 集群拓扑",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.textMuted
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (telemetryExpanded) "收起频点" else "展开频点",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Icon(
                                        imageVector = if (telemetryExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // 实时负载点阵示波器
                            DotMatrixSparkline(
                                values = loadHistory.toList(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp),
                                columns = 28,
                                rows = 6,
                                accentOverride = palette.accent,
                                liveScanning = daemonOk || loadHistory.isNotEmpty()
                            )

                            // 四维硬件仪表条
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TelemetryHudCell(
                                    label = "温度",
                                    value = metrics.cpuTempC?.let { String.format(Locale.US, "%.0f°C", it) } ?: "-",
                                    progress = ((metrics.cpuTempC ?: 32f) / 85f).coerceIn(0.1f, 1f),
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryHudCell(
                                    label = "内存",
                                    value = "${metrics.ramUsedPercent.roundToInt()}%",
                                    progress = (metrics.ramUsedPercent / 100f).coerceIn(0f, 1f),
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryHudCell(
                                    label = "峰值",
                                    value = if (metrics.peakMhz > 0) "${metrics.peakMhz}" else "-",
                                    progress = (metrics.peakMhz / 3600f).coerceIn(0.1f, 1f),
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryHudCell(
                                    label = "电量",
                                    value = "${metrics.batteryPercent}%",
                                    progress = (metrics.batteryPercent / 100f).coerceIn(0f, 1f),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AnimatedVisibility(
                                visible = telemetryExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    metrics.cpuClusters.forEach { cluster ->
                                        val ratio = if (cluster.maxMhz > 0) {
                                            (cluster.curMhz.toFloat() / cluster.maxMhz.toFloat()).coerceIn(0.05f, 1f)
                                        } else 0.25f
                                        PrismMetricDotRow(
                                            label = cluster.label,
                                            valueText = "${cluster.curMhz} MHz",
                                            progress = ratio
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // FINASU CLASSIC ("list") & COCKPIT GRID ("grid") — Prism 2.0 全面升级
            // =========================================================================
            item(key = "classic_hero") {
                val statusTitle = when {
                    daemonOk -> "运行中"
                    ipc.connected -> "守护未运行"
                    else -> "未连接"
                }
                val statusSub = when {
                    daemonOk -> "版本: ${ipc.daemonVersion.ifBlank { "v2.0" }} · 通道: ${ipc.transport.name}"
                    ipc.connected -> "Root 服务已就绪，点击启动 C++ 守护进程"
                    else -> "需要 Root 权限（KernelSU / APatch / Magisk）"
                }
                val badge = if (state.prefs.hideHeroBadge) {
                    ""
                } else {
                    when {
                        daemonOk -> "UDS RPC · PID ${ipc.daemonPid}"
                        ipc.connected -> "点击拉起"
                        else -> "OFFLINE"
                    }
                }
                DualStyleHeroStatusCard(
                    active = daemonOk,
                    title = statusTitle,
                    subtitle = statusSub,
                    badgeText = badge,
                    onClick = {
                        when {
                            !ipc.connected -> onReconnect()
                            !daemonOk -> onStartDaemon()
                            else -> onReloadDaemon()
                        }
                    }
                )
            }

            if (state.prefs.showSystemMonitor) {
                item(key = "classic_monitor") {
                    PrismSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "系统监控",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("CPU 温度", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                Text(
                                    text = metrics.cpuTempC?.let { String.format(Locale.US, "%.1f °C", it) } ?: "-",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                            PrismMetricDotRow(
                                label = "内存占用",
                                valueText = "${metrics.ramUsedPercent.roundToInt()}%",
                                progress = (metrics.ramUsedPercent / 100f).coerceIn(0f, 1f)
                            )
                            if (metrics.cpuClusters.isNotEmpty()) {
                                Text("CPU 集群频率", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    metrics.cpuClusters.forEach { cluster ->
                                        val ratio = if (cluster.maxMhz > 0) {
                                            (cluster.curMhz.toFloat() / cluster.maxMhz.toFloat()).coerceIn(0.05f, 1f)
                                        } else 0.25f
                                        PrismMetricDotRow(
                                            label = cluster.label,
                                            valueText = "${cluster.curMhz} MHz",
                                            progress = ratio
                                        )
                                    }
                                }
                            }
                            PrismMetricDotRow(
                                label = "电量",
                                valueText = "${metrics.batteryPercent}%",
                                progress = (metrics.batteryPercent / 100f).coerceIn(0f, 1f)
                            )
                        }
                    }
                }
            }

            item(key = "classic_stats") {
                if (layoutMode == "grid") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PrismTokens.ScreenHorizontalGutter),
                        verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                        ) {
                            PrismGridStatTile(
                                title = "已幻化应用",
                                count = activeCount,
                                icon = Icons.Rounded.Apps,
                                tint = palette.accent,
                                onClick = onOpenApps,
                                modifier = Modifier.weight(1f)
                            )
                            PrismGridStatTile(
                                title = "硬件模板",
                                count = templateCount,
                                icon = Icons.Rounded.Memory,
                                tint = palette.emerald,
                                onClick = onOpenTemplates,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        PrismGridStatTile(
                            title = "探针会话",
                            count = sessionCount,
                            icon = Icons.Rounded.Radar,
                            tint = palette.accentSecondary,
                            onClick = onOpenLogs,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    val maxStat = maxOf(activeCount, templateCount, sessionCount, 1).toFloat()
                    PrismSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "统计",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            PrismClickableStatRow(
                                label = "已幻化应用",
                                count = activeCount,
                                progress = (activeCount / maxStat).coerceIn(if (activeCount > 0) 0.12f else 0.04f, 1f),
                                onClick = onOpenApps
                            )
                            PrismClickableStatRow(
                                label = "硬件模板",
                                count = templateCount,
                                progress = (templateCount / maxStat).coerceIn(if (templateCount > 0) 0.12f else 0.04f, 1f),
                                onClick = onOpenTemplates
                            )
                            PrismClickableStatRow(
                                label = "探针会话",
                                count = sessionCount,
                                progress = (sessionCount / maxStat).coerceIn(if (sessionCount > 0) 0.12f else 0.04f, 1f),
                                onClick = onOpenLogs
                            )
                        }
                    }
                }
            }
        }

        // 宿主与底层架构规格铭牌
        item(key = "host_specs") {
            PrismSurface {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    InfoField(
                        title = "底层通信架构",
                        value = when (ipc.transport) {
                            IpcTransport.AIDL_UDS -> "AIDL RootService (PID ${ipc.rootServicePid}) ⇄ UDS .ipc.sock"
                            IpcTransport.AIDL_CLI -> "AIDL RootService (PID ${ipc.rootServicePid}) ⇄ CLI 降级"
                            IpcTransport.SHELL_FALLBACK -> "libsu Shell 降级通道"
                            IpcTransport.DISCONNECTED -> "未授权"
                        }
                    )
                    GroupDivider()
                    InfoField(
                        title = "系统版本",
                        value = if (host.sdkInt.isNotBlank()) {
                            "Android ${host.androidRelease} (API ${host.sdkInt})"
                        } else "等待读取..."
                    )
                    GroupDivider()
                    InfoField(
                        title = "宿主设备",
                        value = host.marketName.ifBlank { "${host.brand} ${host.model}".trim() }.ifBlank { "-" }
                    )
                    GroupDivider()
                    InfoField(
                        title = "处理器与内存",
                        value = listOf(
                            host.socModel.ifBlank { host.cpuHardware },
                            if (host.cpuCores > 0) "${host.cpuCores} 核" else "",
                            if (host.ramGb > 0) "${host.ramGb}GB RAM" else "",
                            host.arch
                        ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "-" }
                    )
                    GroupDivider()
                    InfoField(
                        title = "内核版本",
                        value = if (state.prefs.hideOverviewSensitive) "已隐藏（脱敏模式）" else host.kernelRelease.ifBlank { "-" }
                    )
                    GroupDivider()
                    InfoField(
                        title = "Root 与 Zygisk 环境",
                        value = if (state.prefs.hideOverviewSensitive) {
                            "已隐藏（脱敏模式）"
                        } else {
                            listOf(
                                "${host.rootManager} ${host.rootVersion}".trim(),
                                "${host.zygiskImpl} ${host.zygiskVersion}".trim()
                            ).filter { it.isNotBlank() }.joinToString(" / ").ifBlank { "-" }
                        }
                    )
                }
            }
        }

        // 快捷工具入口
        item(key = "quick_entries") {
            PrismSurface {
                PreferenceRow(
                    title = "幻境探针与日志",
                    icon = Icons.Rounded.Description,
                    trailingText = if (sessionCount > 0) "$sessionCount 会话" else null,
                    showChevron = true,
                    onClick = onOpenLogs
                )
                GroupDivider()
                PreferenceRow(
                    title = "在线更新 (OTA)",
                    icon = Icons.Rounded.CloudDownload,
                    trailingText = state.otaInfo?.version,
                    showChevron = true,
                    onClick = onOpenOta
                )
                GroupDivider()
                PreferenceRow(
                    title = "关于",
                    icon = Icons.Rounded.Info,
                    showChevron = true,
                    onClick = onOpenAbout
                )
            }
        }
    }
}

@Composable
private fun PrismCommandHeroCard(
    daemonOk: Boolean,
    connected: Boolean,
    daemonVersion: String,
    transportLabel: String,
    hostSummary: String,
    socSummary: String,
    hostDieSpec: SiliconDieSpec,
    hideBadge: Boolean,
    sensitiveHidden: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenRadar: () -> Unit,
    onToggleSensitive: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val statusColor = when {
        daemonOk -> palette.emerald
        connected -> palette.amber
        else -> palette.crimson
    }
    val statusTitle = when {
        daemonOk -> "幻境引擎运行中"
        connected -> "守护进程待命"
        else -> "等待 Root 授权"
    }
    val primaryActionLabel = when {
        !connected -> "重连 Root"
        !daemonOk -> "拉起守护"
        else -> "热重载"
    }
    val primaryActionIcon = when {
        !connected -> Icons.Rounded.Shield
        !daemonOk -> Icons.Rounded.PlayArrow
        else -> Icons.Rounded.Refresh
    }

    val pulseAlpha = if (daemonOk) {
        val transition = rememberInfiniteTransition(label = "hero_status_pulse")
        val v by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alpha"
        )
        v
    } else {
        1f
    }

    PrismSurface(
        accentOverride = statusColor,
        onClick = onPrimaryAction
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧状态与宿主铭牌信息
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = pulseAlpha))
                        )
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!hideBadge) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = if (palette.isDark) 0.20f else 0.13f))
                                .border(
                                    0.7.dp,
                                    statusColor.copy(alpha = 0.42f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$daemonVersion · $transportLabel",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = if (sensitiveHidden) "宿主型号已脱敏" else hostSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (sensitiveHidden) {
                            "${hostDieSpec.brandSpec.familyName} · ${hostDieSpec.topologyLabel} 核"
                        } else {
                            listOf(socSummary, "${hostDieSpec.totalCores}C", "${hostDieSpec.ramGb}GB")
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                        },
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 右侧活体硅基芯片图谱（随陀螺仪倾角微光扫描）
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(PrismTokens.InnerShape)
                        .background(statusColor.copy(alpha = if (palette.isDark) 0.08f else 0.05f))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SiliconDieCanvas(
                        spec = hostDieSpec,
                        modifier = Modifier.fillMaxSize(),
                        animated = daemonOk,
                        showPins = true,
                        accentOverride = if (daemonOk) null else statusColor
                    )
                }
            }

            // 底部同心快捷动作胶囊条
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrismPillAction(
                    label = primaryActionLabel,
                    icon = primaryActionIcon,
                    highlighted = true,
                    accentOverride = statusColor,
                    onClick = onPrimaryAction,
                    modifier = Modifier.weight(1f)
                )
                PrismPillAction(
                    label = "探针雷达",
                    icon = Icons.Rounded.Radar,
                    onClick = onOpenRadar,
                    modifier = Modifier.weight(1f)
                )
                PrismPillAction(
                    label = if (sensitiveHidden) "明文" else "脱敏",
                    icon = if (sensitiveHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    onClick = onToggleSensitive,
                    modifier = Modifier.weight(0.82f)
                )
            }
        }
    }
}

@Composable
private fun TelemetryHudCell(
    label: String,
    value: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = modifier
            .clip(PrismTokens.ChipShape)
            .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.07f else 0.045f))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = palette.textMuted,
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        DotMatrixBarMeter(
            progress = progress,
            dots = 8,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}

@Composable
private fun PrismMetricDotRow(
    label: String,
    valueText: String,
    progress: Float
) {
    val palette = LocalMiragePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            Text(
                text = valueText,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }
        DotMatrixBarMeter(
            progress = progress,
            dots = 24,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}

@Composable
private fun PrismGridStatTile(
    title: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiragePalette.current
    PrismBentoTile(
        modifier = modifier,
        accentOverride = tint,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = count.toString(),
                fontSize = 26.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun PrismClickableStatRow(
    label: String,
    count: Int,
    progress: Float,
    onClick: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .miragePressScale(source, pressedScale = 0.98f)
            .clip(PrismTokens.ChipShape)
            .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source, list = true) else Modifier)
            .clickable(
                interactionSource = source,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Text(
                text = count.toString(),
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
        DotMatrixBarMeter(
            progress = progress,
            dots = 24,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}

@Composable
private fun InfoField(title: String, value: String) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 11.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = palette.textMuted
        )
    }
}

private fun readLiveSystemMetrics(context: Context): LiveSystemMetrics {
    val ramPct = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        if (mi.totalMem > 0L) ((mi.totalMem - mi.availMem).toFloat() / mi.totalMem.toFloat() * 100f) else 0f
    }.getOrDefault(0f)

    val batteryPct = runCatching {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 0
    }.getOrDefault(0)

    val tempC = runCatching {
        val thermalDir = File("/sys/class/thermal")
        val zones = thermalDir.listFiles { f -> f.name.startsWith("thermal_zone") }?.sortedBy { it.name }.orEmpty()
        var best: Float? = null
        for (z in zones) {
            val type = runCatching { File(z, "type").readText().trim().lowercase() }.getOrDefault("")
            if (type.contains("cpu") || type.contains("soc") || type.contains("tsens") || best == null) {
                val raw = runCatching { File(z, "temp").readText().trim().toFloatOrNull() }.getOrNull() ?: continue
                val c = if (raw > 1000f) raw / 1000f else if (raw > 150f) raw / 10f else raw
                if (c in 15f..110f) {
                    best = c
                    if (type.contains("cpu") || type.contains("soc")) break
                }
            }
        }
        best
    }.getOrNull()

    val clusters = runCatching {
        val cpuCount = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
        val perCore = mutableListOf<Triple<Int, Int, Int>>()
        for (i in 0 until cpuCount) {
            val curKhz = runCatching {
                File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq").readText().trim().toIntOrNull()
            }.getOrNull() ?: continue
            val maxKhz = runCatching {
                File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toIntOrNull()
            }.getOrNull() ?: curKhz
            perCore.add(Triple(i, curKhz / 1000, (maxKhz / 1000).coerceAtLeast(1)))
        }
        val grouped = mutableListOf<CpuClusterStat>()
        var idx = 0
        while (idx < perCore.size) {
            val startCore = perCore[idx].first
            val maxMhz = perCore[idx].third
            var endCore = startCore
            var curSum = perCore[idx].second
            var cnt = 1
            var j = idx + 1
            while (j < perCore.size && perCore[j].third == maxMhz) {
                endCore = perCore[j].first
                curSum += perCore[j].second
                cnt++
                j++
            }
            val label = if (startCore == endCore) "CPU$startCore" else "CPU$startCore-$endCore"
            grouped.add(CpuClusterStat(label = label, curMhz = curSum / cnt, maxMhz = maxMhz))
            idx = j
        }
        grouped
    }.getOrDefault(emptyList())

    return LiveSystemMetrics(
        cpuTempC = tempC,
        ramUsedPercent = ramPct,
        batteryPercent = batteryPct,
        cpuClusters = clusters
    )
}
