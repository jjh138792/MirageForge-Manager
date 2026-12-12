package com.mirageforge.manager.ui.screens

import androidx.compose.animation.AnimatedVisibility
import com.mirageforge.manager.ui.theme.tr
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirageforge.manager.domain.AuditReport
import com.mirageforge.manager.domain.FlightEvent
import com.mirageforge.manager.domain.FlightSession
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.PipelineSixCellBar
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.prism.DotMatrixBarMeter
import com.mirageforge.manager.ui.prism.DotMatrixOscilloscope
import com.mirageforge.manager.ui.prism.OscilloscopeSample
import com.mirageforge.manager.ui.prism.OscilloscopeSeverity
import com.mirageforge.manager.ui.prism.PrismPillAction
import com.mirageforge.manager.ui.prism.PrismSurface
import com.mirageforge.manager.ui.prism.PrismTokens
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import kotlin.math.max

@Composable
fun FlightRadarScreen(
    state: MirageUiState,
    onBack: () -> Unit,
    onToggleStream: () -> Unit,
    onRefreshRadar: () -> Unit,
    onClearLogs: () -> Unit,
    onCaptureProp: (pkg: String, propKey: String, value: String) -> Unit,
    onRunRedTeamAudit: (pkg: String) -> Unit
) {
    val palette = LocalMiragePalette.current
    var subTab by remember { mutableIntStateOf(0) } // 0=冷启动会话, 1=实时探针流, 2=红队内核体检
    val configuredPkgs = remember(state.appRoutes) { state.appRoutes.keys.sorted() }
    var selectedAuditPkg by remember(configuredPkgs) {
        mutableStateOf(configuredPkgs.firstOrNull().orEmpty())
    }

    val sessionSamples = remember(state.sessions) {
        val recent = state.sessions.take(28).reversed()
        val maxMs = max(120, recent.maxOfOrNull { it.totalMs } ?: 120).toFloat()
        recent.map { s ->
            val sev = when {
                s.hasErrors -> OscilloscopeSeverity.ERROR
                s.hasWarnings -> OscilloscopeSeverity.WARN
                s.zeroResidence -> OscilloscopeSeverity.OK
                else -> OscilloscopeSeverity.NORMAL
            }
            OscilloscopeSample(
                value = (s.totalMs.toFloat() / maxMs).coerceIn(0.16f, 1f),
                severity = sev
            )
        }
    }

    val liveSamples = remember(state.liveLogs) {
        val recent = state.liveLogs.take(32).reversed()
        val maxDt = max(60, recent.maxOfOrNull { it.effectiveDtMs } ?: 60).toFloat()
        recent.map { ev ->
            val sev = when (ev.level.lowercase()) {
                "err", "error" -> OscilloscopeSeverity.ERROR
                "warn" -> OscilloscopeSeverity.WARN
                else -> if (ev.highValue) OscilloscopeSeverity.OK else OscilloscopeSeverity.NORMAL
            }
            val norm = if (ev.effectiveDtMs <= 0) 0.25f else (ev.effectiveDtMs.toFloat() / maxDt).coerceIn(0.18f, 1f)
            OscilloscopeSample(value = norm, severity = sev)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LargePageHeader(
            title = tr("幻境探针", "Flight Radar"),
            subtitle = tr("点阵示波遥测 · 实时 UDS 日志 · 红队内核体检", "Dot-Matrix Telemetry · Live UDS Logs · Kernel Audit"),
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefreshRadar) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = palette.textSecondary)
                    }
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空", tint = palette.crimson)
                    }
                }
            }
        )

        Box(modifier = Modifier.padding(horizontal = PrismTokens.ScreenHorizontalGutter, vertical = 4.dp)) {
            SegmentedOptionRow(
                options = listOf(
                    "0" to tr("冷启动 (${state.sessions.size})", "Cold-Start (${state.sessions.size})"),
                    "1" to tr("实时流 (${state.liveLogs.size})", "Live Stream (${state.liveLogs.size})"),
                    "2" to tr("红队体检", "Red-Team Audit")
                ),
                selectedKey = subTab.toString(),
                onSelect = { subTab = it.toIntOrNull() ?: 0 }
            )
        }

        AnimatedContent(
            targetState = subTab,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(240)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(200)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(160)))
            },
            label = "radarSubTab"
        ) { activeSubTab ->
        when (activeSubTab) {
            0 -> {
                val zeroResCount = remember(state.sessions) { state.sessions.count { it.zeroResidence } }
                val avgMs = remember(state.sessions) {
                    if (state.sessions.isEmpty()) 0 else state.sessions.sumOf { it.totalMs } / state.sessions.size
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PrismTokens.ScreenHorizontalGutter,
                        end = PrismTokens.ScreenHorizontalGutter,
                        top = 8.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "cold_start_scope_deck") {
                        PrismSurface(horizontalMargin = 0.dp) {
                            Column(
                                modifier = Modifier.padding(PrismTokens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Radar,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = tr("冷启动管线示波器", "Cold-Start Pipeline Oscilloscope"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "会话 ${state.sessions.size} · 零驻留 $zeroResCount · 均值 ${avgMs}ms",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                    StatusPill(
                                        label = if (state.sessions.isNotEmpty()) "波形同步" else "待机监听",
                                        color = if (state.sessions.isNotEmpty()) palette.emerald else palette.textMuted,
                                        pulsing = state.sessions.isNotEmpty()
                                    )
                                }

                                DotMatrixOscilloscope(
                                    samples = sessionSamples,
                                    columns = 28,
                                    rows = 7,
                                    liveScanning = state.sessions.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OscilloscopeLegendDot(color = palette.emerald, label = "零驻留")
                                    OscilloscopeLegendDot(color = palette.amber, label = "告警")
                                    OscilloscopeLegendDot(color = palette.crimson, label = "异常阻断")
                                }
                            }
                        }
                    }

                    if (state.sessions.isEmpty()) {
                        item(key = "cold_start_empty") {
                            PrismSurface(horizontalMargin = 0.dp) {
                                Text(
                                    text = "暂无飞行记录仪冷启动会话。请在任意已伪装应用中开启「探针」或冷启动目标应用后点击右上角刷新。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(PrismTokens.CardPadding)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = state.sessions,
                            key = { idx, it -> "${idx}_${it.sid}_${it.pid}" }
                        ) { _, session ->
                            SessionCard(
                                session = session,
                                onCaptureProp = { k, v -> onCaptureProp(session.pkg, k, v) }
                            )
                        }
                    }
                }
            }

            1 -> {
                val highValueCount = remember(state.liveLogs) { state.liveLogs.count { it.highValue } }
                val warnErrCount = remember(state.liveLogs) {
                    state.liveLogs.count {
                        val lv = it.level.lowercase()
                        lv == "warn" || lv == "err" || lv == "error"
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PrismTokens.ScreenHorizontalGutter,
                        end = PrismTokens.ScreenHorizontalGutter,
                        top = 8.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "live_stream_scope_deck") {
                        PrismSurface(
                            horizontalMargin = 0.dp,
                            accentOverride = if (state.isStreaming) palette.emerald else null
                        ) {
                            Column(
                                modifier = Modifier.padding(PrismTokens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        label = if (state.isStreaming) "实时流在线 · ${state.streamChannel}" else "实时流已暂停",
                                        color = if (state.isStreaming) palette.emerald else palette.textMuted,
                                        pulsing = state.isStreaming
                                    )
                                    PrismPillAction(
                                        label = if (state.isStreaming) "暂停" else "接入实时流",
                                        icon = if (state.isStreaming) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        highlighted = state.isStreaming,
                                        accentOverride = if (state.isStreaming) palette.emerald else palette.accent,
                                        onClick = onToggleStream
                                    )
                                }

                                DotMatrixOscilloscope(
                                    samples = liveSamples,
                                    columns = 32,
                                    rows = 7,
                                    liveScanning = state.isStreaming,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "缓冲事件 ${state.liveLogs.size} · 高价值 $highValueCount · 告警 $warnErrCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = "UDS TELEMETRY",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    if (state.liveLogs.isEmpty()) {
                        item(key = "live_stream_empty") {
                            PrismSurface(horizontalMargin = 0.dp) {
                                Text(
                                    text = "暂无实时日志事件，点击上方「接入实时流」监听 daemon logs。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(PrismTokens.CardPadding)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = state.liveLogs,
                            key = { idx, ev -> "${idx}_${ev.phase}_${ev.target}_${ev.effectiveDtMs}" }
                        ) { _, ev ->
                            FlightEventRow(
                                event = ev,
                                onCapture = if (ev.pkg.isNotBlank() && ev.target.isNotBlank()) {
                                    { onCaptureProp(ev.pkg, ev.target, ev.detail.ifBlank { ev.result }) }
                                } else null
                            )
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PrismTokens.ScreenHorizontalGutter,
                        end = PrismTokens.ScreenHorizontalGutter,
                        top = 8.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "audit_selector_card") {
                        PrismSurface(horizontalMargin = 0.dp) {
                            Column(
                                modifier = Modifier.padding(PrismTokens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = tr("选择目标应用执行红队内核体检 (audit.process)", "Select Target App for Kernel Audit (audit.process)"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                                if (configuredPkgs.isEmpty()) {
                                    Text(
                                        text = "暂无已配置伪装应用，请先在「应用」页绑定模板。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(
                                            items = configuredPkgs,
                                            key = { idx, pkg -> "${idx}_$pkg" }
                                        ) { _, pkg ->
                                            FilterChip(
                                                selected = selectedAuditPkg == pkg,
                                                onClick = { selectedAuditPkg = pkg },
                                                label = {
                                                    Text(
                                                        text = pkg,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onRunRedTeamAudit(selectedAuditPkg) },
                                        enabled = !state.isAuditing && selectedAuditPkg.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        if (state.isAuditing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("正在扫描进程 VMA 与 MountNS...")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Security,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(tr("执行红队内核体检", "Run Red-Team Audit"))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    state.auditReport?.let { report ->
                        item(key = "audit_report_${report.pkg}_${report.overall}") {
                            AuditReportView(report = report)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun OscilloscopeLegendDot(color: Color, label: String) {
    val palette = LocalMiragePalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.textMuted
        )
    }
}

@Composable
private fun SessionCard(
    session: FlightSession,
    onCaptureProp: (key: String, value: String) -> Unit
) {
    val palette = LocalMiragePalette.current
    var expanded by remember { mutableStateOf(false) }
    val statusColor = when {
        session.hasErrors -> palette.crimson
        session.hasWarnings -> palette.amber
        else -> palette.emerald
    }

    PrismSurface(
        horizontalMargin = 0.dp,
        accentOverride = statusColor,
        onClick = { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(PrismTokens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = session.pkg.ifBlank { session.proc },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "PID ${session.pid} · +${session.totalMs}ms · 噪音折叠 ${session.noiseCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = if (session.zeroResidence) "零驻留" else "常驻",
                        color = if (session.zeroResidence) palette.emerald else palette.amber
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (session.stages.isNotEmpty()) {
                PipelineSixCellBar(stages = session.stages)
            }

            if (session.blockers.isNotEmpty()) {
                Text(
                    text = "阻断项: ${session.blockers.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.amber
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (session.unmappedHigh.isNotEmpty()) {
                        HorizontalDivider(color = palette.divider)
                        Text(
                            text = "高价值未映射属性 (${session.unmappedHigh.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                        session.unmappedHigh.take(8).forEach { ev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.cardElevated)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = ev.target,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = ev.detail.ifBlank { ev.result },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                PrismPillAction(
                                    label = "捕获",
                                    icon = Icons.Rounded.AddCircleOutline,
                                    highlighted = true,
                                    onClick = { onCaptureProp(ev.target, ev.detail.ifBlank { ev.result }) }
                                )
                            }
                        }
                    }
                    if (session.warnings.isNotEmpty()) {
                        HorizontalDivider(color = palette.divider)
                        Text(
                            text = "警告与错误 (${session.warnings.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.crimson
                        )
                        session.warnings.take(6).forEach { w ->
                            Text(
                                text = "[${w.phase}/${w.domain}] ${w.target} -> ${w.result} ${w.detail}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlightEventRow(
    event: FlightEvent,
    onCapture: (() -> Unit)?
) {
    val palette = LocalMiragePalette.current
    val lvlColor = when (event.level.lowercase()) {
        "err", "error" -> palette.crimson
        "warn" -> palette.amber
        else -> if (event.highValue) palette.emerald else palette.accent
    }

    PrismSurface(
        horizontalMargin = 0.dp,
        cornerRadius = PrismTokens.InnerRadius,
        accentOverride = lvlColor,
        animateSize = false
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "[${event.phase.ifBlank { event.domain }}] ${event.pkg.ifBlank { event.proc }}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = lvlColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Text(
                    text = "+${event.effectiveDtMs}ms",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textMuted
                )
            }
            Text(
                text = "${event.target} -> ${event.result} ${event.detail}".trim(),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.textPrimary
            )
            if (onCapture != null && event.highValue) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    PrismPillAction(
                        label = "捕获入库",
                        icon = Icons.Rounded.AddCircleOutline,
                        highlighted = true,
                        onClick = onCapture
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditReportView(report: AuditReport) {
    val palette = LocalMiragePalette.current
    val overallColor = when (report.overall.uppercase()) {
        "PASS" -> palette.emerald
        "WARN" -> palette.amber
        else -> palette.crimson
    }
    val passCount = remember(report.checks) { report.checks.count { it.status.equals("pass", ignoreCase = true) } }
    val passRatio = remember(report.checks, passCount) {
        if (report.checks.isEmpty()) 1f else passCount.toFloat() / report.checks.size.toFloat()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PrismSurface(
            horizontalMargin = 0.dp,
            accentOverride = overallColor
        ) {
            Column(
                modifier = Modifier.padding(PrismTokens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = report.pkg,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "模板 ${report.tplId.ifBlank { "原生" }} · Prop:${report.propMode} · GPU:${report.gpuMode} · Scope:${report.processScope}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    StatusPill(label = report.overall, color = overallColor)
                }

                if (report.checks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "隐蔽性核验通过率",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = "$passCount / ${report.checks.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = overallColor
                            )
                        }
                        DotMatrixBarMeter(
                            progress = passRatio,
                            dots = 24,
                            activeColor = overallColor,
                            warningThreshold = 1.1f
                        )
                    }
                }

                Text(
                    text = "宿主机 PID1 泄漏挂载: ${report.hostLeakedMounts} · .st_ns 残留: ${report.stageDirResidue} · 活跃进程: ${report.processes.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textMuted
                )
            }
        }

        if (report.checks.isNotEmpty()) {
            PrismSurface(horizontalMargin = 0.dp) {
                Column(
                    modifier = Modifier.padding(PrismTokens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "内核隐蔽性核验项",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                    report.checks.forEachIndexed { idx, chk ->
                        if (idx > 0) {
                            HorizontalDivider(color = palette.divider)
                        }
                        val c = when (chk.status.lowercase()) {
                            "pass" -> palette.emerald
                            "warn" -> palette.amber
                            "fail" -> palette.crimson
                            else -> palette.textMuted
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = chk.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                if (chk.summary.isNotBlank()) {
                                    Text(
                                        text = chk.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            StatusPill(label = chk.status.uppercase(), color = c, showDot = false)
                        }
                    }
                }
            }
        }

        if (report.processes.isNotEmpty()) {
            PrismSurface(horizontalMargin = 0.dp) {
                Column(
                    modifier = Modifier.padding(PrismTokens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "活跃进程 VMA 与挂载矩阵",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                    report.processes.forEach { p ->
                        Text(
                            text = "PID ${p.pid} (${p.proc}) | so=${p.soMapsCount} anon=${p.anonPropCount} dirty=${p.propDirtyKb}KB | mnt(p:${p.procMounts} s:${p.sysMounts} prop:${p.propMounts})",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        if (report.suggestions.isNotEmpty()) {
            PrismSurface(
                horizontalMargin = 0.dp,
                accentOverride = palette.amber
            ) {
                Column(
                    modifier = Modifier.padding(PrismTokens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "优化建议",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.amber
                    )
                    report.suggestions.forEach { s ->
                        Text(
                            text = "• $s",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}
