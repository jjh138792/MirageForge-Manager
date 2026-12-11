package com.mirageforge.manager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mirageforge.manager.domain.AppOverrides
import com.mirageforge.manager.domain.AppRoute
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.InstalledAppInfo
import com.mirageforge.manager.domain.RuntimeStatusEntry
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.components.InstalledAppIcon
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.LiquidPrimaryButton
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import com.mirageforge.manager.ui.component.coui.CouiTopBarBackButton
import com.mirageforge.manager.ui.components.MirageSecondaryButton
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.components.TacticalCard
import com.mirageforge.manager.ui.theme.LocalMiragePalette

@Composable
fun AppsScreen(
    state: MirageUiState,
    onSaveRoute: (String, AppRoute) -> Unit,
    onRemoveRoute: (String) -> Unit,
    onForceStopApp: (String) -> Unit,
    onBatchApplyTemplate: (Set<String>, String) -> Unit,
    onBatchRemove: (Set<String>) -> Unit
) {
    val palette = LocalMiragePalette.current
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=全部应用, 1=仅已伪装, 2=系统应用
    var batchMode by remember { mutableStateOf(false) }
    var selectedPkgs by remember { mutableStateOf(setOf<String>()) }
    var editingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    BackHandler(enabled = editingApp != null) {
        editingApp = null
    }
    BackHandler(enabled = editingApp == null && batchMode) {
        batchMode = false
        selectedPkgs = emptySet()
    }
    var showBatchTemplatePicker by remember { mutableStateOf(false) }

    val routeMap = state.appRoutes
    val runtimeMap = state.runtimeStatus
    val templateList = state.templateList

    AnimatedContent(
        targetState = editingApp,
        transitionSpec = {
            val entering = targetState != null
            val slideIn = slideInHorizontally(tween(260)) { if (entering) it / 4 else -it / 4 } + fadeIn(tween(220))
            val slideOut = slideOutHorizontally(tween(220)) { if (entering) -it / 5 else it / 5 } + fadeOut(tween(180))
            slideIn togetherWith slideOut
        },
        label = "appsDetailTransition",
        modifier = Modifier.fillMaxSize()
    ) { targetApp ->
        if (targetApp != null) {
            val initial = routeMap[targetApp.pkg] ?: AppRoute(
                tplId = "",
                propMode = state.prefs.defaultPropMode,
                cowProp = state.prefs.defaultPropMode == "cow",
                mountNs = state.prefs.defaultMountNs
            )
            AppDetailEditorScreen(
                app = targetApp,
                initialRoute = initial,
                isConfigured = routeMap.containsKey(targetApp.pkg),
                runtime = runtimeMap[targetApp.pkg],
                templates = templateList,
                onBack = { editingApp = null },
                onRestart = { onForceStopApp(targetApp.pkg) },
                onSave = { route ->
                    if (route.tplId.isBlank()) {
                        onRemoveRoute(targetApp.pkg)
                    } else {
                        onSaveRoute(targetApp.pkg, route)
                    }
                    editingApp = null
                },
                onRemove = {
                    onRemoveRoute(targetApp.pkg)
                    editingApp = null
                }
            )
        } else {
            val filteredApps = remember(state.installedApps, query, filterTab, routeMap) {
                val q = query.trim().lowercase()
                state.installedApps.filter { app ->
                    val matchesQuery = q.isEmpty() ||
                        app.label.lowercase().contains(q) ||
                        app.pkg.lowercase().contains(q)
                    val matchesFilter = when (filterTab) {
                        1 -> routeMap.containsKey(app.pkg)
                        2 -> app.isSystem
                        else -> !app.isSystem || routeMap.containsKey(app.pkg)
                    }
                    matchesQuery && matchesFilter
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                LargePageHeader(
                    title = "应用",
                    subtitle = "已幻化 ${routeMap.size} 款 · 当前显示 ${filteredApps.size} 款",
                    trailing = {
                        IconButton(
                            onClick = {
                                batchMode = !batchMode
                                if (!batchMode) selectedPkgs = emptySet()
                            }
                        ) {
                            Icon(
                                imageVector = if (batchMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                                contentDescription = "多选批量操作",
                                tint = if (batchMode) palette.accent else palette.textSecondary
                            )
                        }
                    }
                )

                // Modern KSU-style pill search bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("搜索应用名称或包名...", style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.textMuted) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清除", modifier = Modifier.size(16.dp), tint = palette.textMuted)
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.cardBg,
                        unfocusedContainerColor = palette.cardBg,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.divider,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        0 to "全部应用",
                        1 to "仅已伪装 (${routeMap.size})",
                        2 to "系统应用"
                    )
                    items(chips) { (idx, label) ->
                        FilterChip(
                            selected = filterTab == idx,
                            onClick = { filterTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = batchMode,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    MirageGroupCard(modifier = Modifier.padding(bottom = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("已选 ${selectedPkgs.size} 款", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { if (selectedPkgs.isNotEmpty()) showBatchTemplatePicker = true },
                                    enabled = selectedPkgs.isNotEmpty()
                                ) { Text("批量绑定") }
                                TextButton(
                                    onClick = {
                                        if (selectedPkgs.isNotEmpty()) {
                                            onBatchRemove(selectedPkgs)
                                            selectedPkgs = emptySet()
                                            batchMode = false
                                        }
                                    },
                                    enabled = selectedPkgs.isNotEmpty()
                                ) { Text("还原原生", color = palette.crimson) }
                            }
                        }
                    }
                }

                // KSU SuperUser-style clean grouped list
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.pkg }) { app ->
                        val route = routeMap[app.pkg]
                        val runtime = runtimeMap[app.pkg]
                        val checked = selectedPkgs.contains(app.pkg)
                        val tplName = route?.let { state.templates[it.tplId]?.name ?: it.tplId }

                        MirageGroupCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (batchMode) {
                                            selectedPkgs = if (checked) selectedPkgs - app.pkg else selectedPkgs + app.pkg
                                        } else {
                                            editingApp = app
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (batchMode) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            selectedPkgs = if (it) selectedPkgs + app.pkg else selectedPkgs - app.pkg
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                InstalledAppIcon(pkg = app.pkg, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (route != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(palette.emerald)
                                            )
                                        }
                                    }
                                    Text(
                                        text = app.pkg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (route != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                label = tplName.orEmpty().ifBlank { "未选模板" },
                                                color = palette.accent,
                                                showDot = false
                                            )
                                            val propLabel = when (route.propMode) {
                                                "cow" -> "COW"
                                                "mount_ns" -> "MountNS"
                                                else -> "Hook"
                                            }
                                            StatusPill(label = propLabel, color = palette.amber, showDot = false)
                                            if (runtime != null) {
                                                StatusPill(
                                                    label = if (runtime.zeroResidence) "零驻留" else "PID ${runtime.pid}",
                                                    color = palette.emerald,
                                                    showDot = false
                                                )
                                            }
                                        }
                                    }
                                }
                                if (!batchMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showBatchTemplatePicker = false },
            title = { Text("批量绑定硬件模板") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    templateList.forEach { tpl ->
                        OutlinedButton(
                            onClick = {
                                onBatchApplyTemplate(selectedPkgs, tpl.id)
                                showBatchTemplatePicker = false
                                selectedPkgs = emptySet()
                                batchMode = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${tpl.name} (${tpl.model.ifBlank { tpl.id }})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchTemplatePicker = false }) { Text("取消") }
            }
        )
    }
}

/**
 * Full-screen Per-App Detail Editor matching WebUI AppDetailEditor.vue 1:1.
 * Every switch, preset, engine mode, process scope, and override belongs strictly to THIS app.
 */
@Composable
private fun AppDetailEditorScreen(
    app: InstalledAppInfo,
    initialRoute: AppRoute,
    isConfigured: Boolean,
    runtime: RuntimeStatusEntry?,
    templates: List<DeviceTemplate>,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    onSave: (AppRoute) -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalMiragePalette.current
    var draft by remember(initialRoute) { mutableStateOf(initialRoute) }
    var fpsInput by remember(initialRoute) { mutableStateOf(if (initialRoute.refreshRate > 0) initialRoute.refreshRate.toString() else "") }
    var rulesInput by remember(initialRoute) { mutableStateOf(initialRoute.processRules) }
    var ovRam by remember(initialRoute) { mutableStateOf(initialRoute.overrides?.ramGb?.toString().orEmpty()) }
    var ovCores by remember(initialRoute) { mutableStateOf(initialRoute.overrides?.cpuCores?.toString().orEmpty()) }
    var ovProps by remember(initialRoute) { mutableStateOf(initialRoute.overrides?.customProps.orEmpty()) }

    val saveCurrent: () -> Unit = {
        val cleanedRules = rulesInput.split(",", ";", "\n").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")
        val ramVal = ovRam.toIntOrNull()?.takeIf { it in 1..128 }
        val coresVal = ovCores.toIntOrNull()?.takeIf { it in 1..32 }
        val propsVal = ovProps.trim()
        val overrides = if (ramVal != null || coresVal != null || propsVal.isNotEmpty()) {
            AppOverrides(ramGb = ramVal, cpuCores = coresVal, customProps = propsVal)
        } else {
            null
        }
        onSave(draft.copy(processRules = cleanedRules, overrides = overrides))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Dedicated Per-App Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (palette.isCoui) {
                    CouiTopBarBackButton(onClick = onBack)
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.textPrimary)
                    }
                }
                InstalledAppIcon(pkg = app.pkg, size = 34.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.pkg,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRestart) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "重启应用", tint = palette.accent)
                }
                LiquidPrimaryButton(
                    text = "保存",
                    icon = Icons.Rounded.Check,
                    onClick = saveCurrent
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 本应用最近一次真实生效态
            if (runtime != null) {
                item {
                    TacticalCard(borderColor = palette.emerald.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("最近一次真实生效态", style = MaterialTheme.typography.labelMedium, color = palette.emerald)
                            StatusPill(
                                label = if (runtime.zeroResidence) "零驻留卸载" else "常驻拦截",
                                color = if (runtime.zeroResidence) palette.emerald else palette.amber
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "PID ${runtime.pid} · 属性 ${runtime.propEff} (核验 ${runtime.propVerified}, 插入 +${runtime.propInserted}) · MountNS ${runtime.vfsMounted}/${runtime.vfsRequested}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // 2. 选择本应用绑定的硬件模板（折叠选择，借鉴 FinaSU SuperUser / TemplateConfig）
            item {
                var templatePickerExpanded by remember { mutableStateOf(false) }
                val selectedTemplate = templates.find { it.id == draft.tplId }
                val selectedTitle = if (draft.tplId.isBlank()) {
                    "原生环境 (0 改动卸载)"
                } else {
                    selectedTemplate?.name?.ifBlank { draft.tplId } ?: draft.tplId
                }
                val selectedDesc = if (draft.tplId.isBlank()) {
                    "不注入任何硬件伪装，保持真实设备指纹"
                } else {
                    listOfNotNull(
                        selectedTemplate?.let { "${it.brand} ${it.model}".trim() }?.takeIf { it.isNotBlank() },
                        selectedTemplate?.socModel?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").ifBlank { "点击展开切换硬件模板" }
                }
                MirageGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { templatePickerExpanded = !templatePickerExpanded }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("为本应用分配硬件模板", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = selectedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (templatePickerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (templatePickerExpanded) "收起模板列表" else "展开模板列表",
                            tint = palette.textSecondary
                        )
                    }
                    AnimatedVisibility(
                        visible = templatePickerExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GroupDivider()
                            val nativeSelected = draft.tplId.isBlank()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (nativeSelected) palette.accentContainer.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable {
                                        draft = draft.copy(tplId = "")
                                        templatePickerExpanded = false
                                    }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "原生环境 (0 改动卸载)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (nativeSelected) palette.accent else palette.textPrimary
                                    )
                                    Text(
                                        text = "不对本应用启用任何硬件拓扑伪装",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                                if (nativeSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                            templates.forEach { tpl ->
                                GroupDivider()
                                val isSel = draft.tplId == tpl.id
                                val sub = listOf(
                                    "${tpl.brand} ${tpl.model}".trim(),
                                    tpl.socModel.ifBlank { tpl.hardware }
                                ).filter { it.isNotBlank() }.joinToString(" · ")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSel) palette.accentContainer.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
                                        .clickable {
                                            draft = draft.copy(tplId = tpl.id)
                                            templatePickerExpanded = false
                                        }
                                        .padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = tpl.name.ifBlank { tpl.id },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSel) palette.accent else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (isSel) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 仅在选择了模板时展示该应用的精细虚拟化开关（与 WebUI 完全一致）
            if (draft.tplId.isNotBlank()) {
                // 3. 一键场景预设
                item {
                    TacticalCard {
                        Text("一键场景预设（仅作用于本应用）", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MirageSecondaryButton(
                                text = "极致隐匿",
                                onClick = {
                                    draft = draft.copy(
                                        build = true, propMode = "mount_ns", cowProp = false,
                                        cpu = true, gl = false, mem = true, vfsNodes = true,
                                        mountNs = true, hdrSpoof = false, probe = false, sdkSpoof = false,
                                        gpuMode = "safe", processScope = "smart"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MirageSecondaryButton(
                                text = "游戏高刷",
                                onClick = {
                                    draft = draft.copy(
                                        build = true, propMode = "cow", cowProp = true,
                                        cpu = true, gl = true, mem = true, vfsNodes = true,
                                        mountNs = false, hdrSpoof = true, refreshRate = 120,
                                        probe = false, sdkSpoof = false, gpuMode = "safe", processScope = "smart"
                                    )
                                    fpsInput = "120"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MirageSecondaryButton(
                                text = "全量伪装",
                                onClick = {
                                    draft = draft.copy(
                                        build = true, propMode = "cow", cowProp = true,
                                        cpu = true, gl = true, mem = true, vfsNodes = true,
                                        mountNs = true, hdrSpoof = true, probe = false,
                                        gpuMode = "full", processScope = "all"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 4. 选择系统属性伪装引擎
                item {
                    TacticalCard {
                        Text("选择系统属性伪装引擎", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        Spacer(modifier = Modifier.height(8.dp))
                        SegmentedOptionRow(
                            options = listOf("hook" to "传统 Hook", "cow" to "纯 COW", "mount_ns" to "MountNS"),
                            selectedKey = draft.propMode,
                            onSelect = { draft = draft.copy(propMode = it, cowProp = it == "cow") }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val modeDesc = when (draft.propMode) {
                            "cow" -> "纯 COW 模式：私有 MAP_PRIVATE 原地覆写 + 尾部原生插入跨品牌属性，0 属性 Hook、无匿名内存段。"
                            "mount_ns" -> "MountNS 挂载模式：内核级 bind-mount 覆盖属性区并以 MAP_SHARED 刷新，0 属性 Hook、r--s 零脏页。"
                            else -> "传统 Hook 模式：通过 Bionic PLT Hook 与只读匿名属性区拦截，兼容性最高，兜底魔改 ROM。"
                        }
                        Text(modeDesc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }

                // 5. 本应用独立能力开关
                item {
                    TacticalCard {
                        Text("本应用虚拟化能力开关", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        Spacer(modifier = Modifier.height(6.dp))
                        PerAppSwitch("伪装系统属性", draft.build) { draft = draft.copy(build = it) }
                        PerAppSwitch("伪装CPU", draft.cpu) { draft = draft.copy(cpu = it) }
                        PerAppSwitch("伪装GPU（OpenGL / Vulkan / OpenCL）", draft.gl) { draft = draft.copy(gl = it) }
                        AnimatedVisibility(visible = draft.gl) {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
                                Text(
                                    text = "GPU 伪装模式",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                SegmentedOptionRow(
                                    options = listOf("safe" to "安全兼容 (Safe)", "full" to "全量标识 (Full)"),
                                    selectedKey = draft.gpuMode,
                                    onSelect = { draft = draft.copy(gpuMode = it) }
                                )
                            }
                        }
                        PerAppSwitch("伪装内存信息", draft.mem) { draft = draft.copy(mem = it) }
                        PerAppSwitch("伪装CPU/GPU文件节点", draft.vfsNodes) { draft = draft.copy(vfsNodes = it) }
                        PerAppSwitch("使用命名空间挂载方式伪装文件节点（实验性）", draft.mountNs) { draft = draft.copy(mountNs = it) }
                        PerAppSwitch("HDR / 杜比视界能力声明", draft.hdrSpoof) { draft = draft.copy(hdrSpoof = it) }
                        PerAppSwitch("探针与调用栈（trace）", draft.probe) { draft = draft.copy(probe = it) }
                        PerAppSwitch("改动sdk版本（风险）", draft.sdkSpoof) { draft = draft.copy(sdkSpoof = it) }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "屏幕最高刷新率欺骗 (Hz，0 = 原生不改)",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                        )
                        OutlinedTextField(
                            value = fpsInput,
                            onValueChange = {
                                fpsInput = it.filter { c -> c.isDigit() }
                                draft = draft.copy(refreshRate = fpsInput.toIntOrNull() ?: 0)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("例如 120 或留空表示 0", style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.divider
                            )
                        )
                    }
                }

                // 6. Per-Process 进程作用域隔离
                item {
                    TacticalCard {
                        Text("进程作用域隔离策略 (Per-Process)", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        Spacer(modifier = Modifier.height(8.dp))
                        SegmentedOptionRow(
                            options = listOf("smart" to "Smart", "main_only" to "仅主进程", "all" to "全进程", "custom" to "自定义"),
                            selectedKey = draft.processScope,
                            onSelect = { draft = draft.copy(processScope = it) }
                        )
                        AnimatedVisibility(visible = draft.processScope == "custom") {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                Text(
                                    text = "自定义子进程规则（逗号分隔）",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                                )
                                OutlinedTextField(
                                    value = rulesInput,
                                    onValueChange = { rulesInput = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("例如 +:game,-:push,-:webview", style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.divider
                                    )
                                )
                            }
                        }
                    }
                }

                // 7. 本应用专属局部覆写
                item {
                    TacticalCard {
                        Text("本应用专属局部覆写", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        Text(
                            text = "无需复制模板，仅针对本应用微调内存、核数或追加自定义属性",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "覆写运行内存 (GB)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                                )
                                OutlinedTextField(
                                    value = ovRam,
                                    onValueChange = { ovRam = it.filter { c -> c.isDigit() } },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("留空用模板值", style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.divider
                                    )
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "覆写 CPU 核数",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                                )
                                OutlinedTextField(
                                    value = ovCores,
                                    onValueChange = { ovCores = it.filter { c -> c.isDigit() } },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("留空用模板值", style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.divider
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "追加本应用自定义属性（每行 key=value）",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                        )
                        OutlinedTextField(
                            value = ovProps,
                            onValueChange = { ovProps = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("例如 ro.product.vendor.marketname=Xiaomi 15 Ultra", style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.divider
                            )
                        )
                    }
                }
            }

            if (isConfigured) {
                item {
                    OutlinedButton(
                        onClick = onRemove,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.crimson)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("移除本应用伪装（恢复原生环境 0 改动卸载）")
                    }
                }
            }
        }
    }
}

@Composable
private fun PerAppSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalMiragePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
