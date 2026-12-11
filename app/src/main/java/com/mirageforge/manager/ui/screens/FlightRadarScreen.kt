package com.mirageforge.manager.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.PipelineSixCellBar
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.components.TacticalCard
import com.mirageforge.manager.ui.theme.LocalMiragePalette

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

    Column(modifier = Modifier.fillMaxSize()) {
        LargePageHeader(
            title = "幻境探针",
            subtitle = "飞行记录仪 · 实时 UDS 日志 · 红队内核体检",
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

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            SegmentedOptionRow(
                options = listOf(
                    "0" to "冷启动 (${state.sessions.size})",
                    "1" to "实时流 (${state.liveLogs.size})",
                    "2" to "红队体检"
                ),
                selectedKey = subTab.toString(),
                onSelect = { subTab = it.toIntOrNull() ?: 0 }
            )
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.sessions.isEmpty()) {
                        item {
                            TacticalCard {
                                Text(
                                    text = "暂无飞行记录仪冷启动会话。请在任意已伪装应用中开启「探针」或冷启动目标应用后点击右上角刷新。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        itemsIndexed(state.sessions, key = { idx, it -> "${idx}_${it.sid}_${it.pid}" }) { _, session ->
                            SessionCard(
                                session = session,
                                onCaptureProp = { k, v -> onCaptureProp(session.pkg, k, v) }
                            )
                        }
                    }
                }
            }

            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (state.isStreaming) "实时流在线 · ${state.streamChannel}" else "实时流已暂停",
                        color = if (state.isStreaming) palette.emerald else palette.textMuted,
                        pulsing = state.isStreaming
                    )
                    OutlinedButton(onClick = onToggleStream) {
                        Icon(
                            imageVector = if (state.isStreaming) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (state.isStreaming) "暂停" else "接入实时流", style = MaterialTheme.typography.labelSmall)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.liveLogs.isEmpty()) {
                        item {
                            TacticalCard {
                                Text(
                                    text = "暂无实时日志事件，点击上方「接入实时流」监听 daemon logs。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        items(state.liveLogs) { ev ->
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
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        TacticalCard {
                            Text("选择目标应用执行红队内核体检 (audit.process)", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            Spacer(modifier = Modifier.height(8.dp))
                            if (configuredPkgs.isEmpty()) {
                                Text("暂无已配置伪装应用，请先在「应用」页绑定模板。", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(configuredPkgs) { pkg ->
                                        FilterChip(
                                            selected = selectedAuditPkg == pkg,
                                            onClick = { selectedAuditPkg = pkg },
                                            label = { Text(pkg, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { onRunRedTeamAudit(selectedAuditPkg) },
                                    enabled = !state.isAuditing && selectedAuditPkg.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White)
                                ) {
                                    if (state.isAuditing) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("正在扫描进程 VMA 与 MountNS...")
                                    } else {
                                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("执行红队内核体检")
                                    }
                                }
                            }
                        }
                    }

                    state.auditReport?.let { report ->
                        item { AuditReportView(report = report) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: FlightSession,
    onCaptureProp: (key: String, value: String) -> Unit
) {
    val palette = LocalMiragePalette.current
    var expanded by remember { mutableStateOf(false) }

    TacticalCard(
        modifier = Modifier.clickable { expanded = !expanded },
        borderColor = when {
            session.hasErrors -> palette.crimson.copy(alpha = 0.5f)
            session.hasWarnings -> palette.amber.copy(alpha = 0.5f)
            else -> palette.emerald.copy(alpha = 0.35f)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.pkg.ifBlank { session.proc },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "PID ${session.pid} · +${session.totalMs}ms · 噪音折叠 ${session.noiseCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            StatusPill(
                label = if (session.zeroResidence) "零驻留" else "常驻",
                color = if (session.zeroResidence) palette.emerald else palette.amber
            )
        }

        if (session.stages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            PipelineSixCellBar(stages = session.stages)
        }

        if (session.blockers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "阻断项: ${session.blockers.joinToString(" · ")}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.amber
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (session.unmappedHigh.isNotEmpty()) {
                    Text("高价值未映射属性 (${session.unmappedHigh.size})", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                    session.unmappedHigh.take(8).forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.cardElevated)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.target, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = palette.textPrimary)
                                Text(ev.detail.ifBlank { ev.result }, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { onCaptureProp(ev.target, ev.detail.ifBlank { ev.result }) }) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("捕获", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (session.warnings.isNotEmpty()) {
                    Text("警告与错误 (${session.warnings.size})", style = MaterialTheme.typography.labelSmall, color = palette.crimson)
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

@Composable
private fun FlightEventRow(
    event: FlightEvent,
    onCapture: (() -> Unit)?
) {
    val palette = LocalMiragePalette.current
    val lvlColor = when (event.level.lowercase()) {
        "err", "error" -> palette.crimson
        "warn" -> palette.amber
        else -> palette.accent
    }
    TacticalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[${event.phase.ifBlank { event.domain }}] ${event.pkg.ifBlank { event.proc }}",
                style = MaterialTheme.typography.labelMedium,
                color = lvlColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "+${event.effectiveDtMs}ms",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = palette.textMuted
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${event.target} -> ${event.result} ${event.detail}".trim(),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = palette.textPrimary
        )
        if (onCapture != null && event.highValue) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCapture) {
                    Text("捕获入库", style = MaterialTheme.typography.labelSmall)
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TacticalCard(borderColor = overallColor.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.pkg, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text(
                        text = "模板 ${report.tplId.ifBlank { "原生" }} · Prop:${report.propMode} · GPU:${report.gpuMode} · Scope:${report.processScope}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                StatusPill(label = report.overall, color = overallColor)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "宿主机 PID1 泄漏挂载: ${report.hostLeakedMounts} · .st_ns 残留: ${report.stageDirResidue} · 活跃进程: ${report.processes.size}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }

        if (report.checks.isNotEmpty()) {
            MirageGroupCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("内核隐蔽性核验项", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    report.checks.forEach { chk ->
                        val c = when (chk.status.lowercase()) {
                            "pass" -> palette.emerald
                            "warn" -> palette.amber
                            "fail" -> palette.crimson
                            else -> palette.textMuted
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(chk.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                if (chk.summary.isNotBlank()) {
                                    Text(chk.summary, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            }
                            StatusPill(label = chk.status.uppercase(), color = c, showDot = false)
                        }
                    }
                }
            }
        }

        if (report.processes.isNotEmpty()) {
            TacticalCard {
                Text("活跃进程 VMA 与挂载矩阵", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                Spacer(modifier = Modifier.height(6.dp))
                report.processes.forEach { p ->
                    Text(
                        text = "PID ${p.pid} (${p.proc}) | so=${p.soMapsCount} anon=${p.anonPropCount} dirty=${p.propDirtyKb}KB | mnt(p:${p.procMounts} s:${p.sysMounts} prop:${p.propMounts})",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }
            }
        }

        if (report.suggestions.isNotEmpty()) {
            TacticalCard {
                Text("优化建议", style = MaterialTheme.typography.labelMedium, color = palette.amber)
                Spacer(modifier = Modifier.height(4.dp))
                report.suggestions.forEach { s ->
                    Text("• $s", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
        }
    }
}
