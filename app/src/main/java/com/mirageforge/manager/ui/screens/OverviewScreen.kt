package com.mirageforge.manager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import androidx.compose.ui.unit.sp
import com.mirageforge.manager.domain.IpcTransport
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.components.DualStyleHeroStatusCard
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.PreferenceRow
import com.mirageforge.manager.ui.component.coui.CouiTopBarCircleButton
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.itos.coui.effect.couiButtonFeedback
import com.mirageforge.manager.ui.components.miragePressScale

/**
 * Clean Overview Screen combining LSPosed/KSU visual clarity with FinaSU's 2-column metric cards.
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
    onOpenAbout: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val ipc = state.ipcStatus
    val host = state.hostInfo

    val heroTitle = when {
        ipc.daemonAlive -> "已激活"
        ipc.connected -> "降级运行中"
        else -> "未连接"
    }
    val heroSubtitle = when {
        ipc.daemonAlive -> "守护中枢在线 · PID ${ipc.daemonPid}${if (ipc.daemonVersion.isNotBlank()) " · v${ipc.daemonVersion}" else ""}"
        ipc.connected -> "CLI 透明降级 · 点击拉起 UDS 守护"
        else -> "需要 Root 权限（KernelSU / APatch / Magisk）"
    }
    val heroBadge = when (ipc.transport) {
        IpcTransport.AIDL_UDS -> "AIDL · UDS"
        IpcTransport.AIDL_CLI -> "AIDL · CLI"
        IpcTransport.SHELL_FALLBACK -> "SU MODE"
        IpcTransport.DISCONNECTED -> "OFFLINE"
    }

    LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LargePageHeader(
                title = "MirageForge",
                trailing = {
                    if (palette.isCoui) {
                        CouiTopBarCircleButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                        }
                    } else {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = palette.textSecondary)
                        }
                    }
                }
            )
        }

        // Hero Status Card
        item {
            DualStyleHeroStatusCard(
                active = ipc.daemonAlive,
                title = heroTitle,
                subtitle = heroSubtitle,
                badgeText = heroBadge,
                onClick = {
                    when {
                        !ipc.connected -> onReconnect()
                        !ipc.daemonAlive -> onStartDaemon()
                        else -> onReloadDaemon()
                    }
                }
            )
        }

        // FinaSU-inspired 2-column Big-Digit Metric Cards (Apps & Templates quick jump)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OverviewMetricCard(
                    title = "已幻化应用",
                    count = state.appRoutes.size,
                    icon = Icons.Rounded.Apps,
                    accent = palette.accent,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenApps
                )
                OverviewMetricCard(
                    title = "硬件模板",
                    count = state.templates.size,
                    icon = Icons.Rounded.Memory,
                    accent = palette.emerald,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTemplates
                )
            }
        }

        // Device & Environment Info Card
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

        // Quick-Entry Card (Logs / OTA / Dedicated About Page)
        item {
            MirageGroupCard {
                PreferenceRow(
                    title = "幻境探针与日志",
                    icon = Icons.Rounded.Description,
                    trailingText = if (state.sessions.isNotEmpty()) "${state.sessions.size} 会话" else null,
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
private fun OverviewMetricCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val shape = if (palette.isCoui) CouiPageDefaults.shape else RoundedCornerShape(if (palette.isMiuix) 18.dp else 22.dp)
    Column(
        modifier = modifier
            .miragePressScale(source)
            .clip(shape)
            .background(palette.cardBg)
            .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source) else Modifier)
            .clickable(
                interactionSource = source,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            text = count.toString(),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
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
