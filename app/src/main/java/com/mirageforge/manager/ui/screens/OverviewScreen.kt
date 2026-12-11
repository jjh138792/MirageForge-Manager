package com.mirageforge.manager.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.effect.couiButtonFeedback
import com.mirageforge.manager.domain.IpcTransport
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.component.coui.CouiTopBarCircleButton
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import com.mirageforge.manager.ui.components.DualStyleHeroStatusCard
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.PreferenceRow
import com.mirageforge.manager.ui.components.miragePressScale
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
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
)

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
    onOpenAbout: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current
    val ipc = state.ipcStatus
    val host = state.hostInfo
    val daemonOk = ipc.daemonOnline
    val activeCount = state.appRoutes.size
    val templateCount = state.templates.size
    val sessionCount = state.sessions.size

    var metrics by remember { mutableStateOf(LiveSystemMetrics()) }
    LaunchedEffect(context) {
        while (isActive) {
            metrics = withContext(Dispatchers.IO) { readLiveSystemMetrics(context) }
            delay(2_000L)
        }
    }

    LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LargePageHeader(
                title = "MirageForge",
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (palette.isCoui) {
                            CouiTopBarCircleButton(onClick = onOpenLogs) {
                                Icon(Icons.Rounded.Radar, contentDescription = "幻境探针")
                            }
                            CouiTopBarCircleButton(onClick = onOpenOta) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = "在线更新")
                            }
                            CouiTopBarCircleButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                            }
                        } else {
                            IconButton(onClick = onOpenLogs) {
                                Icon(Icons.Rounded.Radar, contentDescription = "幻境探针", tint = palette.textSecondary)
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

        // 1. Hero Status Card (FinaSU clean left-badge card, respects wallpaperCardOpacity)
        item {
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
            val badge = when {
                daemonOk -> "UDS RPC · PID ${ipc.daemonPid}"
                ipc.connected -> "点击拉起"
                else -> "OFFLINE"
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

        // 2. Live System Monitor (borrowed directly from FinaSU HomeBody)
        item {
            MirageGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinaSectionHeader(title = "系统监控")

                    // CPU Temperature
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CPU 温度",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = metrics.cpuTempC?.let { String.format("%.1f °C", it) } ?: "-",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                    }

                    // RAM Usage
                    FinaMetricProgressRow(
                        label = "内存占用",
                        valueText = "${metrics.ramUsedPercent.roundToInt()}%",
                        progress = (metrics.ramUsedPercent / 100f).coerceIn(0f, 1f)
                    )

                    // CPU Cluster Frequencies
                    if (metrics.cpuClusters.isNotEmpty()) {
                        Text(
                            text = "CPU 频率",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            metrics.cpuClusters.forEach { cluster ->
                                val ratio = if (cluster.maxMhz > 0) {
                                    (cluster.curMhz.toFloat() / cluster.maxMhz.toFloat()).coerceIn(0.05f, 1f)
                                } else 0.25f
                                FinaMetricProgressRow(
                                    label = cluster.label,
                                    valueText = "${cluster.curMhz} MHz",
                                    progress = ratio
                                )
                            }
                        }
                    }

                    // Battery
                    FinaMetricProgressRow(
                        label = "电量",
                        valueText = "${metrics.batteryPercent}%",
                        progress = (metrics.batteryPercent / 100f).coerceIn(0f, 1f)
                    )
                }
            }
        }

        // 3. FinaSU Stats Section (统计)
        item {
            val maxStat = maxOf(activeCount, templateCount, sessionCount, 1).toFloat()
            MirageGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinaSectionHeader(title = "统计")
                    FinaClickableStatBar(
                        label = "已幻化应用",
                        count = activeCount,
                        progress = (activeCount / maxStat).coerceIn(if (activeCount > 0) 0.12f else 0.04f, 1f),
                        onClick = onOpenApps
                    )
                    FinaClickableStatBar(
                        label = "硬件模板",
                        count = templateCount,
                        progress = (templateCount / maxStat).coerceIn(if (templateCount > 0) 0.12f else 0.04f, 1f),
                        onClick = onOpenTemplates
                    )
                    FinaClickableStatBar(
                        label = "探针会话",
                        count = sessionCount,
                        progress = (sessionCount / maxStat).coerceIn(if (sessionCount > 0) 0.12f else 0.04f, 1f),
                        onClick = onOpenLogs
                    )
                }
            }
        }

        // 4. Device & Runtime Info Card
        item {
            MirageGroupCard {
                InfoField(
                    title = "底层通信架构",
                    value = when (ipc.transport) {
                        IpcTransport.AIDL_UDS -> "AIDL RootService (PID ${ipc.rootServicePid}) ⇄ UDS .ipc.sock"
                        IpcTransport.AIDL_CLI -> "AIDL RootService (PID ${ipc.rootServicePid}) ⇄ CLI 降级"
                        IpcTransport.SHELL_FALLBACK -> "libsu Shell 降级通道"
                        IpcTransport.DISCONNECTED -> "未授权"
                    }
                )
                InfoField(
                    title = "系统版本",
                    value = if (host.sdkInt.isNotBlank()) {
                        "Android ${host.androidRelease} (API ${host.sdkInt})"
                    } else "等待读取..."
                )
                InfoField(
                    title = "设备",
                    value = host.marketName.ifBlank { "${host.brand} ${host.model}".trim() }.ifBlank { "-" }
                )
                InfoField(
                    title = "处理器与内存",
                    value = listOf(
                        host.socModel.ifBlank { host.cpuHardware },
                        if (host.cpuCores > 0) "${host.cpuCores} 核" else "",
                        if (host.ramGb > 0) "${host.ramGb}GB RAM" else "",
                        host.arch
                    ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "-" }
                )
                InfoField(
                    title = "内核版本",
                    value = if (state.prefs.hideOverviewSensitive) "已隐藏（脱敏模式）" else host.kernelRelease.ifBlank { "-" }
                )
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

        // 5. Quick-Entry Card
        item {
            MirageGroupCard {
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
private fun FinaSectionHeader(title: String) {
    val palette = LocalMiragePalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.GridView,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
    }
}

@Composable
private fun FinaMetricProgressRow(
    label: String,
    valueText: String,
    progress: Float
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(palette.textMuted.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.88f))
            )
        }
    }
}

@Composable
private fun FinaClickableStatBar(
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
            .clip(RoundedCornerShape(12.dp))
            .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source, list = true) else Modifier)
            .clickable(
                interactionSource = source,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Text(
                text = count.toString(),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(palette.textMuted.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.88f))
            )
        }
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
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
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
        val perCore = mutableListOf<Triple<Int, Int, Int>>() // coreIdx, curMhz, maxMhz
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
