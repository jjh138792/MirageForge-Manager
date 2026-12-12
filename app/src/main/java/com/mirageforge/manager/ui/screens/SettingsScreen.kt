package com.mirageforge.manager.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirageforge.manager.data.UiPreferences
import com.mirageforge.manager.domain.AutoSpoofConfig
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.components.AdaptiveDropdownRow
import com.mirageforge.manager.ui.components.GroupCategoryLabel
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.LiquidPrimaryButton
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.PreferenceRow
import com.mirageforge.manager.ui.components.PreferenceSwitchRow
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.itos.coui.effect.couiButtonFeedback
import com.mirageforge.manager.ui.components.miragePressScale
import com.mirageforge.manager.ui.theme.MirageAccents
import com.mirageforge.manager.ui.theme.hslToColor
import kotlin.math.roundToInt

private enum class SettingsSubPage { MAIN, THEME, AUTO_SPOOF, BACKUP }

/**
 * Clean LSPosed-style SettingsScreen:
 * - ZERO global CPU/GPU switches cluttered on the main settings page!
 * - Dedicated sub-pages for: 主题设置 (Theme), 新应用自动托管 (Auto-Spoof), 备份与还原 (Backup).
 * - Immediate dramatic Material <-> Miuix style switcher.
 */
@Composable
fun SettingsScreen(
    state: MirageUiState,
    onUpdatePrefs: ((UiPreferences) -> UiPreferences) -> Unit,
    onSyncEngineToAll: () -> Unit,
    onStartDaemon: () -> Unit,
    onSaveAutoSpoof: (AutoSpoofConfig) -> Unit,
    onOpenProbe: () -> Unit,
    onOpenOtaScreen: () -> Unit,
    onExportDiagBundle: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    val palette = LocalMiragePalette.current
    var subPage by remember { mutableStateOf(SettingsSubPage.MAIN) }

    BackHandler(enabled = subPage != SettingsSubPage.MAIN) {
        subPage = SettingsSubPage.MAIN
    }


    val dur = palette.motionDurationMs
    AnimatedContent(
        targetState = subPage,
        transitionSpec = {
            val forward = targetState != SettingsSubPage.MAIN
            val enter = slideInHorizontally(tween(dur)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(dur))
            val exit = slideOutHorizontally(tween(dur)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween((dur * 0.8f).toInt()))
            enter togetherWith exit
        },
        label = "settingsSubNav",
        modifier = Modifier.fillMaxSize()
    ) { page ->
        when (page) {
            SettingsSubPage.MAIN -> MainSettingsList(
                state = state,
                onOpenThemePage = { subPage = SettingsSubPage.THEME },
                onUpdatePrefs = onUpdatePrefs,
                onSyncEngineToAll = onSyncEngineToAll,
                onOpenAutoSpoofPage = { subPage = SettingsSubPage.AUTO_SPOOF },
                onOpenProbe = onOpenProbe,
                onOpenOtaScreen = onOpenOtaScreen,
                onExportDiagBundle = onExportDiagBundle,
                onOpenBackupPage = { subPage = SettingsSubPage.BACKUP }
            )

            SettingsSubPage.THEME -> ThemeSettingsScreen(
                prefs = state.prefs,
                onBack = { subPage = SettingsSubPage.MAIN },
                onUpdatePrefs = onUpdatePrefs
            )

            SettingsSubPage.AUTO_SPOOF -> AutoSpoofSubPage(
                state = state,
                onBack = { subPage = SettingsSubPage.MAIN },
                onStartDaemon = onStartDaemon,
                onSaveAutoSpoof = onSaveAutoSpoof
            )

            SettingsSubPage.BACKUP -> BackupSubPage(
                backupPreview = state.backupPreview,
                onBack = { subPage = SettingsSubPage.MAIN },
                onExportBackup = onExportBackup,
                onRestoreBackup = onRestoreBackup
            )
        }
    }

}

@Composable
private fun MainSettingsList(
    state: MirageUiState,
    onOpenThemePage: () -> Unit,
    onUpdatePrefs: ((UiPreferences) -> UiPreferences) -> Unit,
    onSyncEngineToAll: () -> Unit,
    onOpenAutoSpoofPage: () -> Unit,
    onOpenProbe: () -> Unit,
    onOpenOtaScreen: () -> Unit,
    onExportDiagBundle: () -> Unit,
    onOpenBackupPage: () -> Unit
) {
    val prefs = state.prefs

    LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            LargePageHeader(title = tr("设置", "Settings"), subtitle = tr("2.0.0 · 蜃楼工坊", "2.0.0 · MirageForge"))
        }

        // 借鉴 FinaSU SettingsCategoryGrid：顶部 4 列快捷入口网格
        item {
            SettingsCategoryGridCard(
                onOpenThemePage = onOpenThemePage,
                onOpenAutoSpoofPage = onOpenAutoSpoofPage,
                onOpenBackupPage = onOpenBackupPage,
                onOpenProbe = onOpenProbe
            )
        }

        item { GroupCategoryLabel(tr("语言", "Language")) }
        item {
            MirageGroupCard {
                AdaptiveDropdownRow(
                    title = tr("语言", "Language"),
                    icon = Icons.Rounded.Language,
                    options = listOf(
                        "auto" to tr("跟随系统", "Follow System"),
                        "zh-CN" to "简体中文",
                        "zh-TW" to "繁體中文",
                        "en-US" to "English"
                    ),
                    selectedKey = prefs.language,
                    onSelect = { lang -> onUpdatePrefs { it.copy(language = lang) } }
                )
            }
        }

        item { GroupCategoryLabel(tr("主题", "Appearance")) }
        item {
            MirageGroupCard {
                AdaptiveDropdownRow(
                    title = tr("界面风格", "UI Style"),
                    subtitle = tr("选择应用的界面风格", "Choose interface design language"),
                    icon = Icons.Rounded.DashboardCustomize,
                    options = listOf(
                        "coui" to "COUI 17",
                        "miuix" to "Miuix",
                        "material" to "Material"
                    ),
                    selectedKey = prefs.uiStyle,
                    onSelect = { style ->
                        onUpdatePrefs { it.copy(uiStyle = style, floatingDock = style == "coui" || style == "miuix") }
                    }
                )
                GroupDivider()
                PreferenceRow(
                    title = "主题设置",
                    subtitle = "配色引擎、种子色、调色板风格与液态玻璃",
                    icon = Icons.Rounded.Palette,
                    showChevron = true,
                    onClick = onOpenThemePage
                )
            }
        }

        item { GroupCategoryLabel("引擎与自动化") }
        item {
            MirageGroupCard {
                AdaptiveDropdownRow(
                    title = "新建应用默认属性引擎",
                    subtitle = "仅作为添加新伪装应用时的初始值",
                    icon = Icons.Rounded.Memory,
                    options = listOf(
                        "cow" to "纯 COW",
                        "mount_ns" to "MountNS",
                        "hook" to "传统 Hook"
                    ),
                    selectedKey = prefs.defaultPropMode,
                    onSelect = { mode -> onUpdatePrefs { it.copy(defaultPropMode = mode) } }
                )
                GroupDivider()
                PreferenceSwitchRow(
                    title = "保存配置后自动重启目标应用",
                    subtitle = "修改单应用配置后自动执行 am force-stop",
                    checked = prefs.autoRestartOnSave,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoRestartOnSave = v) } }
                )
                GroupDivider()
                PreferenceRow(
                    title = "同步默认引擎至全部已配置应用",
                    icon = Icons.Rounded.Sync,
                    onClick = onSyncEngineToAll
                )
                GroupDivider()
                PreferenceRow(
                    title = "新安装应用自动托管",
                    subtitle = if (state.autoSpoof.enabled) "已开启 · 监听新装应用自动套用模板" else "已关闭 · 点击进入独立配置页",
                    icon = Icons.Rounded.AutoMode,
                    trailingText = if (state.autoSpoof.enabled) "已开启" else "关闭",
                    showChevron = true,
                    onClick = onOpenAutoSpoofPage
                )
            }
        }

        // 诊断、OTA 与备份
        item { GroupCategoryLabel("诊断与维护") }
        item {
            MirageGroupCard {
                PreferenceRow(
                    title = "幻境探针与红队自检",
                    subtitle = "6 格诊断管线、实时 AIDL 日志流与隐蔽性核验",
                    icon = Icons.Rounded.Radar,
                    showChevron = true,
                    onClick = onOpenProbe
                )
                GroupDivider()
                PreferenceRow(
                    title = "模块在线更新 (OTA)",
                    subtitle = "支持 ksud / apd / magiskd 实时直刷",
                    icon = Icons.Rounded.CloudDownload,
                    showChevron = true,
                    onClick = onOpenOtaScreen
                )
                GroupDivider()
                PreferenceRow(
                    title = "导出排障诊断包",
                    subtitle = "打包设备信息、路由与探针日志到 Download 目录",
                    icon = Icons.Rounded.Terminal,
                    showChevron = true,
                    onClick = onExportDiagBundle
                )
                GroupDivider()
                PreferenceRow(
                    title = "全量配置备份与还原",
                    subtitle = "导出/恢复全部硬件模板、应用路由与自动托管配置",
                    icon = Icons.Rounded.Backup,
                    showChevron = true,
                    onClick = onOpenBackupPage
                )
            }
        }
    }
}

/**
 * Dedicated Sub-Page for Auto-Spoof (ONLY affects newly installed apps — NOT global toggles!)
 */
@Composable
private fun AutoSpoofSubPage(
    state: MirageUiState,
    onBack: () -> Unit,
    onStartDaemon: () -> Unit,
    onSaveAutoSpoof: (AutoSpoofConfig) -> Unit
) {
    val palette = LocalMiragePalette.current
    var draft by remember(state.autoSpoof) { mutableStateOf(state.autoSpoof) }
    var newExclude by remember { mutableStateOf("") }
    val templates = state.templateList

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            LargePageHeader(
                title = tr("新应用自动托管", "Auto-Spoof New Apps"),
                subtitle = "仅在新安装第三方应用时自动写入单应用路由",
                onBack = onBack
            )
        }

        item {
            MirageGroupCard {
                PreferenceSwitchRow(
                    title = "开启新装应用自动托管",
                    subtitle = if (state.ipcStatus.daemonAlive) "inotify 守护运行中 · PID ${state.ipcStatus.daemonPid}" else "守护未运行",
                    checked = draft.enabled,
                    onCheckedChange = {
                        draft = draft.copy(enabled = it)
                        onSaveAutoSpoof(draft)
                    }
                )
                if (!state.ipcStatus.daemonAlive) {
                    GroupDivider()
                    Box(modifier = Modifier.padding(16.dp)) {
                        Button(
                            onClick = onStartDaemon,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.emerald, contentColor = Color.White)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("立即启动守护进程")
                        }
                    }
                }
            }
        }

        item { GroupCategoryLabel("新装应用默认模板") }
        item {
            MirageGroupCard {
                LazyRow(
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(templates, key = { idx, t -> "${idx}_${t.id}" }) { _, tpl ->
                        FilterChip(
                            selected = draft.tplId == tpl.id,
                            onClick = { draft = draft.copy(tplId = tpl.id) },
                            label = { Text(tpl.name.ifBlank { tpl.id }, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        item { GroupCategoryLabel("新装应用初始能力") }
        item {
            MirageGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SegmentedOptionRow(
                        options = listOf("hook" to "传统 Hook", "cow" to "纯 COW", "mount_ns" to "MountNS"),
                        selectedKey = draft.propMode,
                        onSelect = { mode: String -> draft = draft.copy(propMode = mode) }
                    )
                }
                GroupDivider()
                PreferenceSwitchRow("伪装系统属性", null, null, draft.build) { draft = draft.copy(build = it) }
                GroupDivider()
                PreferenceSwitchRow("伪装CPU", null, null, draft.cpu) { draft = draft.copy(cpu = it) }
                GroupDivider()
                PreferenceSwitchRow("伪装GPU", null, null, draft.gl) { draft = draft.copy(gl = it) }
                AnimatedVisibility(visible = draft.gl) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("默认 GPU 模式", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        SegmentedOptionRow(
                            options = listOf("safe" to "安全兼容", "full" to "全量标识"),
                            selectedKey = draft.gpuMode,
                            onSelect = { m: String -> draft = draft.copy(gpuMode = m) }
                        )
                    }
                }
                GroupDivider()
                PreferenceSwitchRow("伪装内存信息", null, null, draft.mem) { draft = draft.copy(mem = it) }
                GroupDivider()
                PreferenceSwitchRow("伪装CPU/GPU文件节点", null, null, draft.vfsNodes) { draft = draft.copy(vfsNodes = it) }
                GroupDivider()
                PreferenceSwitchRow("MountNS 文件节点挂载", null, null, draft.mountNs) { draft = draft.copy(mountNs = it) }
                GroupDivider()
                PreferenceSwitchRow("HDR / 杜比视界能力声明", null, null, draft.hdrSpoof) { draft = draft.copy(hdrSpoof = it) }
                GroupDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("默认进程作用域 (Per-Process)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedOptionRow(
                        options = listOf("smart" to "Smart", "main_only" to "仅主进程", "all" to "全进程"),
                        selectedKey = draft.processScope,
                        onSelect = { sc: String -> draft = draft.copy(processScope = sc) }
                    )
                }
            }
        }

        item { GroupCategoryLabel("排除包名（支持 com.xxx.* 前缀）") }
        item {
            MirageGroupCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newExclude,
                            onValueChange = { newExclude = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("例如 com.android.*", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true
                        )
                        IconButton(
                            onClick = {
                                val t = newExclude.trim()
                                if (t.isNotEmpty() && !draft.excludePackages.contains(t)) {
                                    draft = draft.copy(excludePackages = draft.excludePackages + t)
                                    newExclude = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "添加", tint = palette.accent)
                        }
                    }
                    if (draft.excludePackages.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(draft.excludePackages, key = { i, s -> "${i}_$s" }) { _, pkg ->
                                FilterChip(
                                    selected = true,
                                    onClick = { draft = draft.copy(excludePackages = draft.excludePackages - pkg) },
                                    label = { Text(pkg, style = MaterialTheme.typography.labelSmall) },
                                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                    LiquidPrimaryButton(
                        text = "保存自动托管策略",
                        onClick = { onSaveAutoSpoof(draft) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupSubPage(
    backupPreview: String,
    onBack: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current
    var showRestore by remember { mutableStateOf(false) }
    var restoreInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            LargePageHeader(title = tr("备份与还原", "Backup & Restore"), onBack = onBack)
        }
        item {
            MirageGroupCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "一键导出或还原全部自定义硬件模板、单应用伪装路由与自动托管配置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidPrimaryButton(
                            text = "导出 JSON 快照",
                            icon = Icons.Rounded.Backup,
                            onClick = onExportBackup,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showRestore = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("粘贴还原")
                        }
                    }
                    if (backupPreview.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("已生成 (${backupPreview.length} bytes)", style = MaterialTheme.typography.labelSmall, color = palette.emerald)
                            TextButton(onClick = { context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("mirage_backup", backupPreview)) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("复制 JSON")
                            }
                        }
                        Text(
                            text = backupPreview.take(400) + if (backupPreview.length > 400) "\n..." else "",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = palette.textMuted
                        )
                    }
                }
            }
        }
    }

    if (showRestore) {
        AlertDialog(
            onDismissRequest = { showRestore = false },
            title = { Text("还原全量配置快照") },
            text = {
                OutlinedTextField(
                    value = restoreInput,
                    onValueChange = { restoreInput = it },
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    placeholder = { Text("粘贴之前导出的 JSON 备份...") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (restoreInput.isNotBlank()) {
                            onRestoreBackup(restoreInput.trim())
                            showRestore = false
                            restoreInput = ""
                        }
                    }
                ) { Text("确认覆盖还原") }
            },
            dismissButton = {
                TextButton(onClick = { showRestore = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(key) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = key == selected, onClick = { onSelect(key) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun SettingsCategoryGridCard(
    onOpenThemePage: () -> Unit,
    onOpenAutoSpoofPage: () -> Unit,
    onOpenBackupPage: () -> Unit,
    onOpenProbe: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val haptic = LocalHapticFeedback.current
    val items = listOf(
        Triple("外观壁纸", Icons.Rounded.Palette, onOpenThemePage),
        Triple(tr("自动托管", "Auto-Spoof"), Icons.Rounded.AutoMode, onOpenAutoSpoofPage),
        Triple(tr("备份还原", "Backup"), Icons.Rounded.Backup, onOpenBackupPage),
        Triple(tr("幻境探针", "Radar"), Icons.Rounded.Radar, onOpenProbe)
    )
    MirageGroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            items.forEach { (title, icon, onClick) ->
                val source = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .miragePressScale(source)
                        .clip(RoundedCornerShape(14.dp))
                        .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source) else Modifier)
                        .clickable(
                            role = Role.Button,
                            interactionSource = source,
                            indication = null
                        ) {
                            if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
