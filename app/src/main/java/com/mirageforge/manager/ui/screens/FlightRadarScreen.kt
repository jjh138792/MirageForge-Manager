package com.mirageforge.manager.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirageforge.manager.domain.FlightEvent
import com.mirageforge.manager.domain.FlightSession
import com.mirageforge.manager.domain.SelfCheckItem
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.PipelineSixCellBar
import com.mirageforge.manager.ui.components.SectionHeader
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.components.TacticalCard
import com.mirageforge.manager.ui.theme.LocalMiragePalette

@Composable
fun FlightRadarScreen(
    state: MirageUiState,
    onBack: () -> Unit,
    onToggleStream: () -> Unit,
    onToggleNoise: (Boolean) -> Unit,
    onRefreshRadar: () -> Unit,
    onClearLogs: () -> Unit,
    onCaptureProp: (String, String, String) -> Unit,
    onRunSelfCheck: () -> Unit
) {
    var subTab by remember { mutableStateOf("sessions") }

    Column(modifier = Modifier.fillMaxSize()) {
        LargePageHeader(title = "幻境探针与日志", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            SegmentedOptionRow(
                options = listOf(
                    "sessions" to "6 格诊断管线",
                    "stream" to "实时探针流",
                    "selfcheck" to "红队自检台"
                ),
                selectedKey = subTab,
                onSelect = { subTab = it }
            )
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "radarSubTab",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                "sessions" -> SessionsTab(
                    state = state,
                    onToggleNoise = onToggleNoise,
                    onRefreshRadar = onRefreshRadar,
                    onClearLogs = onClearLogs,
                    onCaptureProp = onCaptureProp
                )

                "stream" -> LiveStreamTab(
                    state = state,
                    onToggleStream = onToggleStream,
                    onClearLogs = onClearLogs
                )

                else -> SelfCheckTab(
                    state = state,
                    onRunSelfCheck = onRunSelfCheck
                )
            }
        }
    }
}

@Composable
private fun SessionsTab(
    state: MirageUiState,
    onToggleNoise: (Boolean) -> Unit,
    onRefreshRadar: () -> Unit,
    onClearLogs: () -> Unit,
    onCaptureProp: (String, String, String) -> Unit
) {
    val palette = LocalMiragePalette.current
    val defaultTplId = state.templateList.firstOrNull()?.id.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("显示系统噪音", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = state.includeNoise, onCheckedChange = onToggleNoise)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onRefreshRadar) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        OutlinedButton(onClick = onClearLogs) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = palette.crimson,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.sessions.isEmpty()) {
            item {
                TacticalCard {
                    Text(
                        text = "暂无冷启动诊断会话。冷启动已伪装应用后，将按 Session 展示「配置 → 属性 → VFS → GOT → Java → 收敛」6 格诊断管线。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            items(state.sessions) { session ->
                val boundTpl = state.appRoutes[session.pkg]?.tplId?.ifBlank { defaultTplId } ?: defaultTplId
                SessionDiagnosticCard(
                    session = session,
                    boundTemplateId = boundTpl,
                    onCaptureProp = onCaptureProp
                )
            }
        }
    }
}

@Composable
private fun SessionDiagnosticCard(
    session: FlightSession,
    boundTemplateId: String,
    onCaptureProp: (String, String, String) -> Unit
) {
    val palette = LocalMiragePalette.current
    var expanded by remember { mutableStateOf(false) }

    TacticalCard(modifier = Modifier.clickable { expanded = !expanded }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.process.ifBlank { session.pkg },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "PID ${session.pid} · ${session.elapsedUs / 1000.0}ms · ${session.totalEvents} 事件 · 折叠噪音 ${session.noisyFolded}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            StatusPill(
                label = if (session.zeroResidence) "零驻留卸载" else session.verdict.ifBlank { "ACTIVE" },
                color = if (session.zeroResidence) palette.emerald else palette.accent
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        PipelineSixCellBar(stages = session.stages)

        if (session.highValueCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "捕获 ${session.highValueCount} 项高价值未映射硬件属性（点击展开可一键入库）",
                style = MaterialTheme.typography.labelSmall,
                color = palette.amber
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                session.events.take(20).forEach { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.cardElevated)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[S${ev.stage}] ${ev.domain} · ${ev.target}" + if (ev.count > 1) " ×${ev.count}" else "",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = if (ev.highValue) palette.amber else palette.accent
                            )
                            if (ev.detail.isNotBlank()) {
                                Text(
                                    text = ev.detail,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (ev.highValue && boundTemplateId.isNotBlank() && ev.target.isNotBlank()) {
                            TextButton(onClick = { onCaptureProp(ev.target, boundTemplateId, ev.detail) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("捕获入库", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStreamTab(
    state: MirageUiState,
    onToggleStream: () -> Unit,
    onClearLogs: () -> Unit
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TacticalCard(
            borderColor = if (state.isStreaming) palette.emerald.copy(alpha = 0.5f) else palette.divider
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isStreaming) "AIDL 实时探针流运行中" else "实时探针流待机",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "通道：${state.streamChannel} · 缓冲 ${state.liveLogs.size} 条",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onToggleStream,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isStreaming) palette.crimson else palette.emerald,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (state.isStreaming) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (state.isStreaming) "停止" else "订阅流", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.cardElevated)
                .border(1.dp, palette.divider, RoundedCornerShape(16.dp)),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.liveLogs.isEmpty()) {
                item {
                    Text(
                        text = "> 等待幻境探针事件流... 点击右上角「订阅流」通过 oneway AIDL 实时接收。",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textMuted
                    )
                }
            } else {
                items(state.liveLogs) { ev ->
                    LogLineItem(ev)
                }
            }
        }
    }
}

@Composable
private fun LogLineItem(ev: FlightEvent) {
    val palette = LocalMiragePalette.current
    val accent = when {
        ev.highValue -> palette.amber
        ev.status.equals("err", ignoreCase = true) || ev.status.equals("fail", ignoreCase = true) -> palette.crimson
        ev.status.equals("warn", ignoreCase = true) -> palette.amber
        else -> palette.accent
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.cardBg)
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "[S${ev.stage}] ${ev.domain.ifBlank { "CORE" }} · ${ev.process.ifBlank { ev.pkg }}",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (ev.count > 1) {
                Text(
                    text = "×${ev.count}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = palette.amber
                )
            }
        }
        Text(
            text = "${ev.target} ${ev.detail}".trim(),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = palette.textPrimary
        )
        if (ev.stack.isNotBlank()) {
            Text(
                text = "调用栈回溯: ${ev.stack}",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = palette.textMuted
            )
        }
    }
}

@Composable
private fun SelfCheckTab(
    state: MirageUiState,
    onRunSelfCheck: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val result = state.selfCheck
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalCard(borderColor = palette.accent.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("红队隐蔽性与环境自检台", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = "核验守护 UDS 0600 权限、零驻留卸载策略、MountNS 隔离与模块完整性",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRunSelfCheck,
                        enabled = !state.isSelfChecking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color.White
                        )
                    ) {
                        if (state.isSelfChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("一键自检", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (result != null) {
            item {
                SectionHeader(
                    tag = "RED-TEAM AUDIT",
                    title = "综合评分 ${result.score} / 100",
                    trailing = {
                        StatusPill(
                            label = "通过 ${result.pass} · 警告 ${result.warn} · 失败 ${result.fail}",
                            color = when {
                                result.fail > 0 -> palette.crimson
                                result.warn > 0 -> palette.amber
                                else -> palette.emerald
                            }
                        )
                    }
                )
            }
            items(result.checks) { item ->
                SelfCheckItemCard(item)
            }
        }
    }
}

@Composable
private fun SelfCheckItemCard(item: SelfCheckItem) {
    val palette = LocalMiragePalette.current
    val (icon, color) = when (item.status.lowercase()) {
        "pass", "ok" -> Icons.Rounded.CheckCircle to palette.emerald
        "warn" -> Icons.Rounded.Warning to palette.amber
        else -> Icons.Rounded.Error to palette.crimson
    }
    TacticalCard(borderColor = color.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                if (item.detail.isNotBlank()) {
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
    }
}
