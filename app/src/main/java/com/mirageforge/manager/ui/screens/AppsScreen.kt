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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.mirageforge.manager.domain.AppOverrides
import com.mirageforge.manager.domain.AppRoute
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.InstalledAppInfo
import com.mirageforge.manager.domain.RuntimeStatusEntry
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.component.coui.CouiTopBarBackButton
import com.mirageforge.manager.ui.component.coui.CouiTopBarCircleButton
import com.mirageforge.manager.ui.component.coui.MirageEmptyState
import com.mirageforge.manager.ui.component.coui.MirageSearchBar
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import com.mirageforge.manager.ui.components.InstalledAppIcon
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.LiquidPrimaryButton
import com.mirageforge.manager.ui.components.MirageSecondaryButton
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.prism.PrismPillAction
import com.mirageforge.manager.ui.prism.PrismSurface
import com.mirageforge.manager.ui.prism.PrismTokens
import com.mirageforge.manager.ui.prism.SiliconDieBadge
import com.mirageforge.manager.ui.prism.SiliconDieSpec
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr

/**
 * MirageForge Prism 2.0 应用幻化页（高呼吸列表 × 虚拟设备机架双视图）：
 * - 列表视图：基于 PrismSurface 的高呼吸空间卡片，直观呈现绑定硅基模板、属性引擎与零驻留运行态
 * - 虚拟设备机架视图：按目标硬件模板聚合已幻化应用，头部嵌入活体芯片图谱，底部支持「单机架一键批量热重启」
 * - 独立应用详情编辑器：全量迁移至 PrismSurface，完整支持全部底层策略与局部覆写
 */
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
    var rackView by remember { mutableStateOf(false) } // 高呼吸列表 vs 虚拟设备机架
    var batchMode by remember { mutableStateOf(false) }
    var selectedPkgs by remember { mutableStateOf(setOf<String>()) }
    var editingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showBatchTemplatePicker by remember { mutableStateOf(false) }

    BackHandler(enabled = editingApp != null) {
        editingApp = null
    }
    BackHandler(enabled = editingApp == null && batchMode) {
        batchMode = false
        selectedPkgs = emptySet()
    }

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
            val filteredApps = remember(state.installedApps, query, filterTab, routeMap, runtimeMap) {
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
                }.sortedWith(
                    compareByDescending<InstalledAppInfo> { routeMap[it.pkg]?.tplId?.isNotBlank() == true }
                        .thenByDescending { routeMap.containsKey(it.pkg) }
                        .thenByDescending { runtimeMap[it.pkg]?.pids?.isNotEmpty() == true }
                        .thenBy { it.isSystem }
                        .thenBy { it.label.lowercase() }
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                LargePageHeader(
                    title = if (rackView) tr("虚拟设备机架", "Virtual Device Racks") else tr("应用幻化", "App Cloaking"),
                    subtitle = tr("已幻化 ${routeMap.size} 款 · 当前显示 ${if (rackView) routeMap.size else filteredApps.size} 款", "${routeMap.size} cloaked · Showing ${if (rackView) routeMap.size else filteredApps.size}"),
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (palette.isCoui) {
                                CouiTopBarCircleButton(onClick = { rackView = !rackView }) {
                                    Icon(
                                        imageVector = if (rackView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.Layers,
                                        contentDescription = if (rackView) "切回高呼吸列表" else "切换虚拟设备机架"
                                    )
                                }
                                CouiTopBarCircleButton(
                                    onClick = {
                                        if (rackView) rackView = false
                                        batchMode = !batchMode
                                        if (!batchMode) selectedPkgs = emptySet()
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (batchMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                                        contentDescription = "多选批量操作"
                                    )
                                }
                            } else {
                                IconButton(onClick = { rackView = !rackView }) {
                                    Icon(
                                        imageVector = if (rackView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.Layers,
                                        contentDescription = if (rackView) "切回高呼吸列表" else "切换虚拟设备机架",
                                        tint = if (rackView) palette.accent else palette.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (rackView) rackView = false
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
                        }
                    }
                )

                MirageSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = if (rackView) tr("搜索机架模板或已幻化应用...", "Search racks or cloaked apps...") else tr("搜索应用名称或包名...", "Search app name or package..."),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                AnimatedVisibility(
                    visible = !rackView,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val chips = listOf(
                        0 to tr("全部应用", "All Apps"),
                        1 to tr("仅已幻化 (${routeMap.size})", "Cloaked (${routeMap.size})"),
                        2 to tr("系统应用", "System Apps")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = PrismTokens.ScreenHorizontalGutter, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chips.forEach { (idx, label) ->
                            val selected = filterTab == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.16f)
                                        else palette.textPrimary.copy(alpha = if (palette.isDark) 0.08f else 0.05f)
                                    )
                                    .border(
                                        width = if (selected) 1.dp else 0.5.dp,
                                        color = if (selected) palette.accent.copy(alpha = 0.65f) else palette.divider,
                                        shape = CircleShape
                                    )
                                    .clickable { filterTab = idx }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) palette.accent else palette.textSecondary
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = batchMode && !rackView,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    PrismSurface(
                        accentOverride = palette.accent,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "已选 ${selectedPkgs.size} 款",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrismPillAction(
                                    label = "批量绑定",
                                    icon = Icons.Rounded.Memory,
                                    highlighted = selectedPkgs.isNotEmpty(),
                                    onClick = { if (selectedPkgs.isNotEmpty()) showBatchTemplatePicker = true }
                                )
                                PrismPillAction(
                                    label = "还原原生",
                                    icon = Icons.Rounded.Delete,
                                    accentOverride = palette.crimson,
                                    onClick = {
                                        if (selectedPkgs.isNotEmpty()) {
                                            onBatchRemove(selectedPkgs)
                                            selectedPkgs = emptySet()
                                            batchMode = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = rackView,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        val toRack = targetState
                        (slideInHorizontally(tween(240)) { if (toRack) it / 5 else -it / 5 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(200)) { if (toRack) -it / 5 else it / 5 } + fadeOut(tween(160)))
                    },
                    label = "appsRackToggle"
                ) { isRack ->
                if (isRack) {
                    val groupedByTemplate = remember(state.installedApps, routeMap, state.templates, query) {
                        val q = query.trim().lowercase()
                        val installedByPkg = state.installedApps.associateBy { it.pkg }
                        routeMap.entries
                            .mapNotNull { (pkg, route) ->
                                val info = installedByPkg[pkg] ?: InstalledAppInfo(
                                    pkg = pkg,
                                    label = pkg.substringAfterLast('.'),
                                    isSystem = false,
                                    versionName = ""
                                )
                                val tpl = state.templates[route.tplId]
                                val matches = q.isEmpty() ||
                                    info.label.lowercase().contains(q) ||
                                    info.pkg.lowercase().contains(q) ||
                                    (tpl?.name?.lowercase()?.contains(q) == true) ||
                                    (tpl?.socModel?.lowercase()?.contains(q) == true)
                                if (matches) Triple(route.tplId, info, route) else null
                            }
                            .groupBy { it.first }
                            .entries
                            .sortedByDescending { it.value.size }
                            .toList()
                    }

                    LazyColumn(
                        overscrollEffect = rememberMirageOverscrollEffect(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 132.dp),
                        verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                    ) {
                        if (groupedByTemplate.isEmpty()) {
                            item(key = "rack_empty") {
                                MirageEmptyState(
                                    icon = Icons.Rounded.Layers,
                                    title = "虚拟设备机架为空",
                                    subtitle = "当前没有已绑定硬件模板的应用，切回应用列表可一键为应用配置全息硬件身份。",
                                    action = {
                                        MirageSecondaryButton(text = "切回应用列表", onClick = { rackView = false })
                                    }
                                )
                            }
                        } else {
                            itemsIndexed(groupedByTemplate, key = { idx, entry -> "rack_${idx}_${entry.key}" }) { _, (tplId, entries) ->
                                val tpl = state.templates[tplId]
                                val dieSpec = remember(tpl, palette.accent) {
                                    if (tpl != null) SiliconDieSpec.fromTemplate(tpl, palette.accent)
                                    else SiliconDieSpec.fromTemplate(DeviceTemplate(id = tplId, name = tplId), palette.accent)
                                }
                                val brandColor = dieSpec.brandSpec.primaryColor

                                PrismSurface(accentOverride = brandColor) {
                                    // 机架头部：活体硅基徽标 + 模板参数 + 在机架应用计数
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 15.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(PrismTokens.ChipShape)
                                                .background(brandColor.copy(alpha = if (palette.isDark) 0.14f else 0.08f))
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            SiliconDieBadge(spec = dieSpec, size = 44.dp, animated = true)
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = tpl?.name?.ifBlank { tplId } ?: tplId,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOf(
                                                    tpl?.socModel.orEmpty(),
                                                    "${dieSpec.topologyLabel}C",
                                                    "${dieSpec.ramGb}GB"
                                                ).filter { it.isNotBlank() }.joinToString(" · "),
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = brandColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StatusPill(label = "${entries.size} 款", color = palette.emerald, showDot = true)
                                    }

                                    entries.forEach { (_, appInfo, route) ->
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.5.dp,
                                            color = palette.divider
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { editingApp = appInfo }
                                                .padding(horizontal = 16.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            InstalledAppIcon(pkg = appInfo.pkg, size = 36.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = appInfo.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = appInfo.pkg,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            StatusPill(
                                                label = when (route.propMode) {
                                                    "cow" -> "COW"
                                                    "mount_ns" -> "MountNS"
                                                    else -> "Hook"
                                                },
                                                color = palette.amber,
                                                showDot = false
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    // 单机架一键批量热重启控制栏
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        thickness = 0.5.dp,
                                        color = palette.divider
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        PrismPillAction(
                                            label = "整机架热重启 (${entries.size})",
                                            icon = Icons.Rounded.RestartAlt,
                                            highlighted = true,
                                            accentOverride = brandColor,
                                            onClick = {
                                                entries.forEach { (_, appInfo, _) ->
                                                    onForceStopApp(appInfo.pkg)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 高呼吸应用列表视图
                    LazyColumn(
                        overscrollEffect = rememberMirageOverscrollEffect(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 132.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (filteredApps.isEmpty()) {
                            item(key = "apps_empty") {
                                MirageEmptyState(
                                    icon = Icons.AutoMirrored.Rounded.ViewList,
                                    title = "未找到匹配应用",
                                    subtitle = "尝试切换顶部分类筛选或更换搜索关键词。"
                                )
                            }
                        } else {
                            itemsIndexed(filteredApps, key = { idx, app -> "${idx}_${app.pkg}" }) { _, app ->
                                val route = routeMap[app.pkg]
                                val runtime = runtimeMap[app.pkg]
                                val checked = selectedPkgs.contains(app.pkg)
                                val boundTpl = route?.let { state.templates[it.tplId] }
                                val tplName = boundTpl?.name?.ifBlank { route.tplId } ?: route?.tplId
                                val dieSpec = remember(boundTpl, palette.accent) {
                                    boundTpl?.let { SiliconDieSpec.fromTemplate(it, palette.accent) }
                                }

                                PrismSurface(
                                    accentOverride = dieSpec?.brandSpec?.primaryColor ?: if (route != null) palette.emerald else null,
                                    animateSize = false,
                                    onClick = {
                                        if (batchMode) {
                                            selectedPkgs = if (checked) selectedPkgs - app.pkg else selectedPkgs + app.pkg
                                        } else {
                                            editingApp = app
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (batchMode) {
                                            if (palette.isCoui) {
                                                Box(modifier = Modifier.padding(end = 8.dp)) {
                                                    CouiCheckbox(checked = checked, enabled = true)
                                                }
                                            } else {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = {
                                                        selectedPkgs = if (it) selectedPkgs + app.pkg else selectedPkgs - app.pkg
                                                    }
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        InstalledAppIcon(pkg = app.pkg, size = 46.dp)
                                        Spacer(modifier = Modifier.width(13.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (route != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.emerald)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = app.pkg,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (route != null) {
                                                Spacer(modifier = Modifier.height(7.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (dieSpec != null) {
                                                        SiliconDieBadge(spec = dieSpec, size = 20.dp, animated = false)
                                                    }
                                                    StatusPill(
                                                        label = tplName.orEmpty().ifBlank { "未选模板" },
                                                        color = dieSpec?.brandSpec?.primaryColor ?: palette.accent,
                                                        showDot = false
                                                    )
                                                    StatusPill(
                                                        label = when (route.propMode) {
                                                            "cow" -> "COW"
                                                            "mount_ns" -> "MountNS"
                                                            else -> "Hook"
                                                        },
                                                        color = palette.amber,
                                                        showDot = false
                                                    )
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
 * 独立应用全屏幻化详情编辑器（Prism 2.0 光学表面重制）：
 * 完整支持模板分配、场景预设、属性引擎（Hook/COW/MountNS）、GPU 模式、进程作用域与局部覆写。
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.pkg,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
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
            contentPadding = PaddingValues(top = 6.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
        ) {
            // 1. 本应用最近一次真实生效态
            if (runtime != null) {
                item(key = "app_runtime_status") {
                    PrismSurface(accentOverride = palette.emerald) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("最近一次真实生效态", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.emerald)
                                StatusPill(
                                    label = if (runtime.zeroResidence) "零驻留卸载" else "常驻拦截",
                                    color = if (runtime.zeroResidence) palette.emerald else palette.amber
                                )
                            }
                            Text(
                                text = "PID ${runtime.pid} · 属性 ${runtime.propEff} (核验 ${runtime.propVerified}, 插入 +${runtime.propInserted}) · MountNS ${runtime.vfsMounted}/${runtime.vfsRequested}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // 2. 分配硬件模板（内嵌实时芯片徽标）
            item(key = "app_template_picker") {
                var templatePickerExpanded by remember { mutableStateOf(false) }
                val selectedTemplate = templates.find { it.id == draft.tplId }
                val selectedSpec = remember(selectedTemplate, palette.accent) {
                    selectedTemplate?.let { SiliconDieSpec.fromTemplate(it, palette.accent) }
                }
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

                PrismSurface(accentOverride = selectedSpec?.brandSpec?.primaryColor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { templatePickerExpanded = !templatePickerExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedSpec != null) {
                            SiliconDieBadge(spec = selectedSpec, size = 44.dp, animated = true)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("为本应用分配硬件模板", style = MaterialTheme.typography.labelMedium, color = selectedSpec?.brandSpec?.primaryColor ?: palette.accent)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedDesc,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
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
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = palette.divider)
                            val nativeSelected = draft.tplId.isBlank()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (nativeSelected) palette.accentContainer.copy(alpha = 0.45f) else Color.Transparent)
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
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = palette.divider)
                                val isSel = draft.tplId == tpl.id
                                val itemSpec = remember(tpl, palette.accent) { SiliconDieSpec.fromTemplate(tpl, palette.accent) }
                                val sub = listOf(
                                    "${tpl.brand} ${tpl.model}".trim(),
                                    tpl.socModel.ifBlank { tpl.hardware }
                                ).filter { it.isNotBlank() }.joinToString(" · ")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSel) palette.accentContainer.copy(alpha = 0.45f) else Color.Transparent)
                                        .clickable {
                                            draft = draft.copy(tplId = tpl.id)
                                            templatePickerExpanded = false
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SiliconDieBadge(spec = itemSpec, size = 30.dp, animated = false)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tpl.name.ifBlank { tpl.id },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isSel) palette.accent else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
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

            if (draft.tplId.isNotBlank()) {
                // 3. 一键场景预设
                item(key = "app_presets") {
                    PrismSurface {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("一键场景预设（仅作用于本应用）", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.accent)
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
                }

                // 4. 系统属性伪装引擎
                item(key = "app_prop_engine") {
                    PrismSurface {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("选择系统属性伪装引擎", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.accent)
                            SegmentedOptionRow(
                                options = listOf("hook" to "传统 Hook", "cow" to "纯 COW", "mount_ns" to "MountNS"),
                                selectedKey = draft.propMode,
                                onSelect = { draft = draft.copy(propMode = it, cowProp = it == "cow") }
                            )
                            val modeDesc = when (draft.propMode) {
                                "cow" -> "纯 COW 模式：私有 MAP_PRIVATE 原地覆写 + 尾部原生插入跨品牌属性，0 属性 Hook、无匿名内存段。"
                                "mount_ns" -> "MountNS 挂载模式：内核级 bind-mount 覆盖属性区并以 MAP_SHARED 刷新，0 属性 Hook、r--s 零脏页。"
                                else -> "传统 Hook 模式：通过 Bionic PLT Hook 与只读匿名属性区拦截，兼容性最高，兜底魔改 ROM。"
                            }
                            Text(modeDesc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }

                // 5. 本应用独立虚拟化能力开关
                item(key = "app_switches") {
                    PrismSurface {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("本应用虚拟化能力开关", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.accent)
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
                                shape = PrismTokens.ChipShape,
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

                // 6. Per-Process 进程作用域隔离
                item(key = "app_process_scope") {
                    PrismSurface {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("进程作用域隔离策略 (Per-Process)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.accent)
                            SegmentedOptionRow(
                                options = listOf("smart" to "Smart", "main_only" to "仅主进程", "all" to "全进程", "custom" to "自定义"),
                                selectedKey = draft.processScope,
                                onSelect = { draft = draft.copy(processScope = it) }
                            )
                            AnimatedVisibility(visible = draft.processScope == "custom") {
                                Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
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
                                        shape = PrismTokens.ChipShape,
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
                }

                // 7. 本应用专属局部覆写
                item(key = "app_overrides") {
                    PrismSurface {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("本应用专属局部覆写", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.accent)
                            Text(
                                text = "无需复制模板，仅针对本应用微调内存、核数或追加自定义属性",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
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
                                        shape = PrismTokens.ChipShape,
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
                                        shape = PrismTokens.ChipShape,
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
                                shape = PrismTokens.ChipShape,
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

            if (isConfigured) {
                item(key = "app_remove_btn") {
                    Box(modifier = Modifier.padding(horizontal = PrismTokens.ScreenHorizontalGutter)) {
                        OutlinedButton(
                            onClick = onRemove,
                            modifier = Modifier.fillMaxWidth(),
                            shape = PrismTokens.InnerShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.crimson)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("移除此应用全部幻化规则（还原原生）")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerAppSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMiragePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
