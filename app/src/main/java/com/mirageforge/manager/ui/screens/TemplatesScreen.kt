package com.mirageforge.manager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.LiquidPrimaryButton
import com.mirageforge.manager.ui.components.SectionHeader
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.components.StatusPill
import com.mirageforge.manager.ui.components.TacticalCard
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import com.itos.coui.effect.couiButtonFeedback
import com.mirageforge.manager.ui.component.coui.CouiTopBarBackButton
import com.mirageforge.manager.ui.component.coui.CouiTopBarCircleButton
import com.mirageforge.manager.ui.component.coui.MirageCouiFab
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.itemsIndexed
import com.mirageforge.manager.ui.component.coui.MirageEmptyState
import com.mirageforge.manager.ui.component.coui.MirageSearchBar
import com.mirageforge.manager.ui.components.miragePressScale
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.mirageforge.manager.ui.components.MirageSecondaryButton

private enum class TemplateCategory(val title: String, val icon: ImageVector) {
    SYSTEM("系统属性与 Build", Icons.Rounded.PhoneAndroid),
    CPU("CPU 拓扑与频率", Icons.Rounded.Memory),
    GPU("GPU 与 Vulkan 驱动", Icons.Rounded.Speed),
    MEMORY("内存与内核信息", Icons.Rounded.Storage),
    CUSTOM("自定义属性池", Icons.Rounded.Code)
}

@Composable
fun TemplatesScreen(
    state: MirageUiState,
    onSaveTemplate: (DeviceTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onCloneHost: ((DeviceTemplate) -> Unit) -> Unit,
    onParseProp: (String, (DeviceTemplate) -> Unit) -> Unit,
    onEncodeShareCode: (DeviceTemplate) -> String,
    onDecodeShareCode: (String, (DeviceTemplate) -> Unit) -> Unit,
    onSyncOnlineHub: (String?) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current

    // Full-screen category editor state (matches WebUI TemplateCategoryEditor.vue!)
    var editingTemplate by remember { mutableStateOf<DeviceTemplate?>(null) }
    var isEditingExisting by remember { mutableStateOf(false) }

    // Modals: Online Hub, Transfer (mf:// + Alchemy + Clone), Active Apps
    var showOnlineHub by remember { mutableStateOf(false) }
    var showTransferModal by remember { mutableStateOf(false) }
    var activeAppsTpl by remember { mutableStateOf<DeviceTemplate?>(null) }

    AnimatedContent(
        targetState = editingTemplate,
        transitionSpec = {
            val entering = targetState != null
            val slideIn = slideInHorizontally(tween(260)) { if (entering) it / 4 else -it / 4 } + fadeIn(tween(220))
            val slideOut = slideOutHorizontally(tween(220)) { if (entering) -it / 5 else it / 5 } + fadeOut(tween(180))
            slideIn togetherWith slideOut
        },
        label = "templateScreenFlow",
        modifier = Modifier.fillMaxSize()
    ) { currentEdit ->
        if (currentEdit != null) {
            TemplateCategoryEditorScreen(
                initial = currentEdit,
                isExisting = isEditingExisting,
                boundAppCount = state.appRoutes.values.count { it.tplId == currentEdit.id },
                onBack = { editingTemplate = null },
                onShowActiveApps = { activeAppsTpl = currentEdit },
                onSave = { saved ->
                    onSaveTemplate(saved)
                    editingTemplate = null
                },
                onDelete = {
                    onDeleteTemplate(currentEdit.id)
                    editingTemplate = null
                }
            )
        } else {
            val allTemplates = state.templateList
            var searchQuery by remember { mutableStateOf("") }
            val templates = remember(allTemplates, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) allTemplates
                else allTemplates.filter { tpl ->
                    tpl.name.lowercase().contains(q) ||
                        tpl.id.lowercase().contains(q) ||
                        tpl.brand.lowercase().contains(q) ||
                        tpl.model.lowercase().contains(q) ||
                        tpl.socModel.lowercase().contains(q)
                }
            }
            val listState = rememberLazyListState()
            var expandedTplId by remember { mutableStateOf<String?>(null) }
            val thresholdPx = with(LocalDensity.current) { 90.dp.toPx() }
            var fabExpanded by remember { mutableStateOf(true) }
            LaunchedEffect(listState, thresholdPx) {
                var lastIdx = listState.firstVisibleItemIndex
                var lastOff = listState.firstVisibleItemScrollOffset
                var deltaAcc = 0f
                snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                    .collect { (idx, off) ->
                        val d = if (idx == lastIdx) (off - lastOff).toFloat() else if (idx > lastIdx) 90f else -90f
                        deltaAcc = (deltaAcc + d).coerceIn(-thresholdPx, thresholdPx)
                        lastIdx = idx
                        lastOff = off
                        if (idx == 0) {
                            fabExpanded = true
                            deltaAcc = 0f
                        } else if (fabExpanded && deltaAcc >= thresholdPx) {
                            fabExpanded = false
                            deltaAcc = 0f
                        } else if (!fabExpanded && deltaAcc <= -thresholdPx) {
                            fabExpanded = true
                            deltaAcc = 0f
                        }
                    }
            }

            val listBackdrop = if (palette.isCoui) rememberCouiBackdrop() else null
            val hasWallpaper = palette.wallpaperEnabled && palette.wallpaperPath.isNotBlank()
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    overscrollEffect = rememberMirageOverscrollEffect(),
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (listBackdrop != null) {
                                Modifier
                                    .couiBackdrop(listBackdrop)
                                    .background(if (hasWallpaper) Color.Transparent else palette.canvas)
                            } else {
                                Modifier
                            }
                        ),
                    contentPadding = PaddingValues(bottom = 132.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LargePageHeader(
                            title = "模板",
                            subtitle = "${templates.size} 套全息硬件拓扑",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (palette.isCoui) {
                                        CouiTopBarCircleButton(
                                            onClick = {
                                                showOnlineHub = true
                                                if (state.hubTemplates.isEmpty()) onSyncOnlineHub(null)
                                            }
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = "在线模板")
                                        }
                                        CouiTopBarCircleButton(onClick = { showTransferModal = true }) {
                                            Icon(Icons.Rounded.Terminal, contentDescription = "导入与炼金")
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                showOnlineHub = true
                                                if (state.hubTemplates.isEmpty()) onSyncOnlineHub(null)
                                            }
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = "在线模板", tint = palette.textSecondary)
                                        }
                                        IconButton(onClick = { showTransferModal = true }) {
                                            Icon(Icons.Rounded.Terminal, contentDescription = "导入与炼金", tint = palette.textSecondary)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    if (allTemplates.isNotEmpty()) {
                        item(key = "tpl_search_bar") {
                            MirageSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "搜索模板名称、品牌、型号或芯片..."
                            )
                        }
                    }

                    if (templates.isEmpty()) {
                        item(key = "tpl_empty_state") {
                            MirageEmptyState(
                                icon = Icons.Rounded.Memory,
                                title = if (allTemplates.isEmpty()) "模板库为空" else "未找到匹配模板",
                                subtitle = if (allTemplates.isEmpty()) {
                                    "可从云端旗舰库一键拉取，或解析 build.prop、点击右下角按钮新建全息硬件模板。"
                                } else {
                                    "尝试更换关键词或清空搜索条件。"
                                },
                                action = {
                                    if (allTemplates.isEmpty()) {
                                        LiquidPrimaryButton(
                                            text = "打开在线旗舰模板库",
                                            icon = Icons.Rounded.CloudDownload,
                                            onClick = {
                                                showOnlineHub = true
                                                if (state.hubTemplates.isEmpty()) onSyncOnlineHub(null)
                                            }
                                        )
                                    } else {
                                        MirageSecondaryButton(
                                            text = "清空搜索",
                                            onClick = { searchQuery = "" }
                                        )
                                    }
                                }
                            )
                        }
                    } else {
                        // 借鉴 FinaSU ModuleItemCard / CouiCardFrame：按压缩放 + 顶部胶囊标签 + 点击折叠详情 + COUI 质感动作条
                        itemsIndexed(
                            items = templates,
                            key = { idx, tpl -> "${idx}_${tpl.id.ifBlank { tpl.name }}" }
                        ) { _, tpl ->
                            val boundCount = state.appRoutes.values.count { it.tplId == tpl.id }
                            val cardKey = tpl.id.ifBlank { tpl.name }
                            val isExpanded = expandedTplId == cardKey
                            val cardInteraction = remember { MutableInteractionSource() }
                            val subtitleLine = listOf(
                                "${tpl.brand} ${tpl.model}".trim(),
                                tpl.socModel.ifBlank { tpl.hardware }
                            ).filter { it.isNotBlank() }.joinToString(" · ")

                            MirageGroupCard(
                                modifier = Modifier.miragePressScale(cardInteraction, pressedScale = 0.985f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = cardInteraction, list = true) else Modifier)
                                        .clickable(
                                            interactionSource = cardInteraction,
                                            indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current
                                        ) { expandedTplId = if (isExpanded) null else cardKey }
                                        .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 12.dp)
                                ) {
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusPill(
                                            label = if (boundCount > 0) "生效 $boundCount" else "待命",
                                            color = if (boundCount > 0) palette.emerald else palette.textMuted,
                                            showDot = boundCount > 0
                                        )
                                        if (tpl.ramGb > 0) {
                                            StatusPill(
                                                label = "${tpl.ramGb}GB ${tpl.ddrType}".trim(),
                                                color = palette.accent,
                                                showDot = false
                                            )
                                        }
                                        if (tpl.maxRefreshRate > 0) {
                                            StatusPill(
                                                label = "${tpl.maxRefreshRate}Hz",
                                                color = palette.amber,
                                                showDot = false
                                            )
                                        }
                                        if (tpl.release.isNotBlank()) {
                                            StatusPill(
                                                label = "Android ${tpl.release}",
                                                color = palette.textSecondary,
                                                showDot = false
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = tpl.name.ifBlank { tpl.id },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (subtitleLine.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = subtitleLine,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isExpanded) "收起" else "展开",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (tpl.glRenderer.isNotBlank()) {
                                                Text(
                                                    text = "GPU 渲染器: ${tpl.glRenderer}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (tpl.fingerprint.isNotBlank()) {
                                                Text(
                                                    text = "指纹: ${tpl.fingerprint}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                GroupDivider()

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LiquidPrimaryButton(
                                        text = "编辑",
                                        icon = Icons.Rounded.Edit,
                                        onClick = {
                                            isEditingExisting = true
                                            editingTemplate = tpl
                                        }
                                    )
                                    MirageSecondaryButton(
                                        text = "应用 ($boundCount)",
                                        onClick = { activeAppsTpl = tpl }
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            val code = onEncodeShareCode(tpl)
                                            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("template_share", code))
                                            onShowToast("已复制 mf:// 模板分享码到剪贴板！")
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "复制分享码", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "删除模板", tint = palette.crimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (palette.isCoui) {
                    MirageCouiFab(
                        onClick = {
                            isEditingExisting = false
                            editingTemplate = DeviceTemplate(
                                id = "tpl_${System.currentTimeMillis() % 100000}",
                                name = "新建全息模板"
                            )
                        },
                        expanded = fabExpanded,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = "新建模板") },
                        label = "新建模板",
                        backdrop = listBackdrop,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 104.dp)
                    )
                } else {
                    LiquidPrimaryButton(
                        text = if (fabExpanded) "新建模板" else "",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            isEditingExisting = false
                            editingTemplate = DeviceTemplate(
                                id = "tpl_${System.currentTimeMillis() % 100000}",
                                name = "新建全息模板"
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 104.dp)
                    )
                }
            }
        }
    }

    if (showOnlineHub) {
        OnlineTemplatesHubDialog(
            state = state,
            onDismiss = { showOnlineHub = false },
            onRefresh = { url -> onSyncOnlineHub(url) },
            onImport = { tpl ->
                onSaveTemplate(tpl)
                showOnlineHub = false
            }
        )
    }

    if (showTransferModal) {
        TemplateTransferDialog(
            onDismiss = { showTransferModal = false },
            onDecodeShare = { code ->
                showTransferModal = false
                onDecodeShareCode(code) { parsed ->
                    isEditingExisting = false
                    editingTemplate = parsed
                }
            },
            onParseProp = { raw ->
                showTransferModal = false
                onParseProp(raw) { parsed ->
                    isEditingExisting = false
                    editingTemplate = parsed
                }
            },
            onCloneHost = {
                showTransferModal = false
                onCloneHost { cloned ->
                    isEditingExisting = false
                    editingTemplate = cloned
                }
            }
        )
    }

    val viewingTpl = activeAppsTpl
    if (viewingTpl != null) {
        val boundPkgs = state.appRoutes.filterValues { it.tplId == viewingTpl.id }.keys.toList()
        val labelMap = state.installedApps.associate { it.pkg to it.label }
        AlertDialog(
            onDismissRequest = { activeAppsTpl = null },
            title = { Text("生效应用 · ${viewingTpl.name}") },
            text = {
                if (boundPkgs.isEmpty()) {
                    Text("当前暂无应用绑定此模板。", style = MaterialTheme.typography.bodySmall)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        boundPkgs.forEach { pkg ->
                            Text(
                                text = "• ${labelMap[pkg] ?: pkg} ($pkg)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeAppsTpl = null }) { Text("关闭") }
            }
        )
    }
}

/**
 * Full-screen 5-Category Template Editor matching WebUI TemplateCategoryEditor.vue 1:1.
 */
@Composable
private fun TemplateCategoryEditorScreen(
    initial: DeviceTemplate,
    isExisting: Boolean,
    boundAppCount: Int,
    onBack: () -> Unit,
    onShowActiveApps: () -> Unit,
    onSave: (DeviceTemplate) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalMiragePalette.current
    var draft by remember(initial) { mutableStateOf(initial) }
    var activeCategory by remember { mutableStateOf<TemplateCategory?>(null) }

    BackHandler {
        if (activeCategory != null) {
            activeCategory = null
        } else {
            onBack()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Editor Header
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
                    CouiTopBarBackButton(
                        onClick = {
                            if (activeCategory != null) activeCategory = null else onBack()
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    IconButton(
                        onClick = {
                            if (activeCategory != null) activeCategory = null else onBack()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.textPrimary)
                    }
                }
                Column {
                    Text(
                        text = activeCategory?.title ?: if (isExisting) "编辑全息硬件模板" else "铸造全息硬件模板",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = draft.name.ifBlank { draft.id },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
            if (activeCategory == null) {
                LiquidPrimaryButton(
                    text = "保存编译",
                    icon = Icons.Rounded.Check,
                    onClick = { onSave(draft) }
                )
            } else {
                TextButton(onClick = { activeCategory = null }) {
                    Text("完成分类", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedContent(
            targetState = activeCategory,
            transitionSpec = {
                val drilling = targetState != null
                val slideIn = slideInHorizontally(tween(240)) { if (drilling) it / 4 else -it / 4 } + fadeIn(tween(200))
                val slideOut = slideOutHorizontally(tween(200)) { if (drilling) -it / 5 else it / 5 } + fadeOut(tween(160))
                slideIn togetherWith slideOut
            },
            label = "templateCategoryDrill",
            modifier = Modifier.weight(1f)
        ) { cat ->
            if (cat == null) {
                // 5-Category Hub View
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        TacticalCard {
                            TplField("模板 ID", draft.id, enabled = !isExisting) { draft = draft.copy(id = it) }
                            Spacer(modifier = Modifier.height(8.dp))
                            TplField("模板显示名称", draft.name) { draft = draft.copy(name = it) }
                            if (isExisting) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(onClick = onShowActiveApps) {
                                        Text("查看生效应用 ($boundAppCount)")
                                    }
                                    TextButton(onClick = onDelete) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = palette.crimson, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("删除模板", color = palette.crimson)
                                    }
                                }
                            }
                        }
                    }

                    val customLines = draft.customProps.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .count()

                    val summaries = mapOf(
                        TemplateCategory.SYSTEM to "${draft.brand.ifBlank { "-" }} · ${draft.model.ifBlank { "-" }} · Android ${draft.release.ifBlank { "-" }} (SDK ${draft.sdkInt.ifBlank { "-" }})",
                        TemplateCategory.CPU to "${draft.socModel.ifBlank { draft.board.ifBlank { "-" } }} · ${draft.cpuCores} 核 · 最高 ${"%.2f".format(draft.cpuMaxFreq / 1_000_000.0)} GHz",
                        TemplateCategory.GPU to "${draft.vkDeviceName.ifBlank { draft.glRenderer.ifBlank { "-" } }} · ${draft.maxRefreshRate}Hz",
                        TemplateCategory.MEMORY to "${draft.ramGb}GB ${draft.ddrType} (${draft.ddrVendor}) · ${draft.kernelRelease.substringBefore("-").ifBlank { "Linux" }}",
                        TemplateCategory.CUSTOM to if (customLines > 0) "已配置 $customLines 条附加 OEM / 受限属性" else "点击追加跨品牌属性 (KEY=VALUE)"
                    )

                    val accents = mapOf(
                        TemplateCategory.SYSTEM to palette.accent,
                        TemplateCategory.CPU to palette.accentSecondary,
                        TemplateCategory.GPU to palette.emerald,
                        TemplateCategory.MEMORY to palette.amber,
                        TemplateCategory.CUSTOM to palette.crimson
                    )

                    items(TemplateCategory.entries) { category ->
                        val catAccent = accents[category] ?: palette.accent
                        TacticalCard(
                            modifier = Modifier.clickable { activeCategory = category },
                            borderColor = catAccent.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(catAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(category.icon, contentDescription = null, tint = catAccent, modifier = Modifier.size(22.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(category.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = summaries[category].orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textMuted)
                            }
                        }
                    }
                }
            } else {
                // Dedicated Category Form
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        TacticalCard {
                            when (cat) {
                                TemplateCategory.SYSTEM -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("BRAND", draft.brand, Modifier.weight(1f)) { draft = draft.copy(brand = it) }
                                        TplField("MODEL", draft.model, Modifier.weight(1f)) { draft = draft.copy(model = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("MANUFACTURER", draft.manufacturer, Modifier.weight(1f)) { draft = draft.copy(manufacturer = it) }
                                        TplField("DEVICE", draft.device, Modifier.weight(1f)) { draft = draft.copy(device = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("PRODUCT", draft.product, Modifier.weight(1f)) { draft = draft.copy(product = it) }
                                        TplField("BOARD", draft.board, Modifier.weight(1f)) { draft = draft.copy(board = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("RELEASE", draft.release, Modifier.weight(1f)) { draft = draft.copy(release = it) }
                                        TplField("SDK_INT", draft.sdkInt, Modifier.weight(1f)) { draft = draft.copy(sdkInt = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("BUILD_ID", draft.buildId, Modifier.weight(1f)) { draft = draft.copy(buildId = it) }
                                        TplField("SECURITY_PATCH", draft.securityPatch, Modifier.weight(1f)) { draft = draft.copy(securityPatch = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("DISPLAY_ID", draft.displayId) { draft = draft.copy(displayId = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("INCREMENTAL", draft.incremental) { draft = draft.copy(incremental = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("FINGERPRINT", draft.fingerprint) { draft = draft.copy(fingerprint = it) }
                                }

                                TemplateCategory.CPU -> {
                                    Text("一键填充异构每核心频率分簇拓扑", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                draft = draft.copy(
                                                    socManufacturer = "Qualcomm", socModel = "SM8750", hardware = "qcom",
                                                    cpuCores = 8, cpuMaxFreq = 4320000,
                                                    cpuClusters = "0-5:384000:3532800,6-7:384000:4320000"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("8 Elite", style = MaterialTheme.typography.labelSmall) }
                                        OutlinedButton(
                                            onClick = {
                                                draft = draft.copy(
                                                    socManufacturer = "Qualcomm", socModel = "SM8650", hardware = "qcom",
                                                    cpuCores = 8, cpuMaxFreq = 3302400,
                                                    cpuClusters = "0-1:384000:2265600,2-6:499200:3148800,7-7:595200:3302400"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("8 Gen 3", style = MaterialTheme.typography.labelSmall) }
                                        OutlinedButton(
                                            onClick = {
                                                draft = draft.copy(
                                                    socManufacturer = "Mediatek", socModel = "MT6991", hardware = "mt6991",
                                                    cpuCores = 8, cpuMaxFreq = 3626000,
                                                    cpuClusters = "0-3:500000:2400000,4-6:600000:3300000,7-7:700000:3626000"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("天玑 9400", style = MaterialTheme.typography.labelSmall) }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("SOC_MANUFACTURER", draft.socManufacturer, Modifier.weight(1f)) { draft = draft.copy(socManufacturer = it) }
                                        TplField("SOC_MODEL", draft.socModel, Modifier.weight(1f)) { draft = draft.copy(socModel = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("CPU_CORES", draft.cpuCores.toString(), Modifier.weight(1f)) {
                                            draft = draft.copy(cpuCores = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 8)
                                        }
                                        TplField("CPU_MAX_FREQ (kHz)", draft.cpuMaxFreq.toString(), Modifier.weight(1.3f)) {
                                            draft = draft.copy(cpuMaxFreq = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 3200000)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("CPU_HARDWARE", draft.cpuHardware) { draft = draft.copy(cpuHardware = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("CPU_CLUSTERS", draft.cpuClusters) { draft = draft.copy(cpuClusters = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("SOC_ID", draft.socId, Modifier.weight(1f)) { draft = draft.copy(socId = it) }
                                        TplField("SOC_MACHINE", draft.socMachine, Modifier.weight(1f)) { draft = draft.copy(socMachine = it) }
                                    }
                                }

                                TemplateCategory.GPU -> {
                                    Text("一键填充旗舰 GPU + Vulkan 驱动配置", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                draft = draft.copy(
                                                    glVendor = "Qualcomm", glRenderer = "Adreno (TM) 830",
                                                    glVersion = "OpenGL ES 3.2 V@0800.0",
                                                    vkDeviceName = "Adreno (TM) 830", vkVendorId = "0x5143",
                                                    vkDeviceId = "0x43050a01", vkApiVersion = "1.3.283",
                                                    vkDriverName = "Qualcomm Technologies Inc. Adreno Vulkan Driver"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Adreno 830", style = MaterialTheme.typography.labelSmall) }
                                        OutlinedButton(
                                            onClick = {
                                                draft = draft.copy(
                                                    glVendor = "Qualcomm", glRenderer = "Adreno (TM) 750",
                                                    glVersion = "OpenGL ES 3.2 V@0762.0",
                                                    vkDeviceName = "Adreno (TM) 750", vkVendorId = "0x5143",
                                                    vkDeviceId = "0x43050001", vkApiVersion = "1.3.279",
                                                    vkDriverName = "Qualcomm Technologies Inc. Adreno Vulkan Driver"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Adreno 750", style = MaterialTheme.typography.labelSmall) }
                                        OutlinedButton(
                                            onClick = {
                                                draft = draft.copy(
                                                    glVendor = "ARM", glRenderer = "Immortalis-G925",
                                                    glVersion = "OpenGL ES 3.2 v1.r51p0",
                                                    vkDeviceName = "Immortalis-G925", vkVendorId = "0x13B5",
                                                    vkDeviceId = "0x13801000", vkApiVersion = "1.3.283",
                                                    vkDriverName = "ARM proprietary driver"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("G925", style = MaterialTheme.typography.labelSmall) }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    TplField("GL_VENDOR", draft.glVendor) { draft = draft.copy(glVendor = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("GL_RENDERER", draft.glRenderer) { draft = draft.copy(glRenderer = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("GL_VERSION", draft.glVersion) { draft = draft.copy(glVersion = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("MAX_REFRESH_RATE (Hz)", draft.maxRefreshRate.toString()) {
                                        draft = draft.copy(maxRefreshRate = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 120)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("VK_DEVICE_NAME", draft.vkDeviceName) { draft = draft.copy(vkDeviceName = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("VK_VENDOR_ID", draft.vkVendorId, Modifier.weight(1f)) { draft = draft.copy(vkVendorId = it) }
                                        TplField("VK_DEVICE_ID", draft.vkDeviceId, Modifier.weight(1f)) { draft = draft.copy(vkDeviceId = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("VK_API_VERSION", draft.vkApiVersion, Modifier.weight(1f)) { draft = draft.copy(vkApiVersion = it) }
                                        TplField("VK_DRIVER_VERSION", draft.vkDriverVersion, Modifier.weight(1f)) { draft = draft.copy(vkDriverVersion = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("VK_DRIVER_NAME", draft.vkDriverName) { draft = draft.copy(vkDriverName = it) }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "OpenCL 独立计算层（全空 / 0 即透传原生且不挂钩，绝不借用 GL/VK）",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accent
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("OCL_DEVICE_NAME", draft.oclDeviceName) { draft = draft.copy(oclDeviceName = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("OCL_VENDOR", draft.oclVendor, Modifier.weight(1f)) { draft = draft.copy(oclVendor = it) }
                                        TplField("OCL_VENDOR_ID", draft.oclVendorId, Modifier.weight(1f)) { draft = draft.copy(oclVendorId = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("OCL_PLATFORM_NAME", draft.oclPlatformName) { draft = draft.copy(oclPlatformName = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("OCL_VERSION", draft.oclVersion, Modifier.weight(1f)) { draft = draft.copy(oclVersion = it) }
                                        TplField("OCL_DRIVER_VERSION", draft.oclDriverVersion, Modifier.weight(1f)) { draft = draft.copy(oclDriverVersion = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("OCL_COMPUTE_UNITS", draft.oclComputeUnits.toString(), Modifier.weight(1f)) {
                                            draft = draft.copy(oclComputeUnits = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0)
                                        }
                                        TplField("OCL_MAX_CLOCK_MHZ", draft.oclMaxClockMhz.toString(), Modifier.weight(1f)) {
                                            draft = draft.copy(oclMaxClockMhz = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0)
                                        }
                                    }
                                }

                                TemplateCategory.MEMORY -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TplField("RAM_GB", draft.ramGb.toString(), Modifier.weight(1f)) {
                                            draft = draft.copy(ramGb = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 16)
                                        }
                                        TplField("DDR_TYPE", draft.ddrType, Modifier.weight(1f)) { draft = draft.copy(ddrType = it) }
                                        TplField("DDR_VENDOR", draft.ddrVendor, Modifier.weight(1f)) { draft = draft.copy(ddrVendor = it) }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("KERNEL_RELEASE", draft.kernelRelease) { draft = draft.copy(kernelRelease = it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TplField("KERNEL_VERSION", draft.kernelVersion) { draft = draft.copy(kernelVersion = it) }
                                }

                                TemplateCategory.CUSTOM -> {
                                    Text(
                                        text = "每行一条 KEY=VALUE，支持覆盖任意厂商或受限系统属性（支持 # 注释）",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = draft.customProps,
                                        onValueChange = { draft = draft.copy(customProps = it) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(240.dp),
                                        placeholder = { Text("ro.product.vendor.marketname=...\nro.mi.os.version.name=...") }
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

@Composable
private fun OnlineTemplatesHubDialog(
    state: MirageUiState,
    onDismiss: () -> Unit,
    onRefresh: (String?) -> Unit,
    onImport: (DeviceTemplate) -> Unit
) {
    val palette = LocalMiragePalette.current
    var customUrl by remember(state.prefs.customHubUrl) { mutableStateOf(state.prefs.customHubUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("在线精选旗舰机型库", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { onRefresh(customUrl) }) {
                    if (state.hubLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "同步云端")
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    label = when {
                        state.hubLoading -> "正在同步云端机型库..."
                        state.hubOnline -> "云端在线 (${state.hubSource} · ${state.hubTemplates.size} 款)"
                        else -> "离线兜底库 (${state.hubTemplates.size} 款)"
                    },
                    color = if (state.hubOnline) palette.emerald else palette.amber,
                    pulsing = state.hubLoading
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("可选：自定义 templates-hub.json", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true
                    )
                    TextButton(onClick = { onRefresh(customUrl) }) { Text("拉取") }
                }

                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.hubTemplates) { tpl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.cardElevated)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    text = "${tpl.socModel} · ${tpl.glRenderer} · ${tpl.ramGb}GB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { onImport(tpl) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("一键入库", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun TemplateTransferDialog(
    onDismiss: () -> Unit,
    onDecodeShare: (String) -> Unit,
    onParseProp: (String) -> Unit,
    onCloneHost: () -> Unit
) {
    var mode by remember { mutableStateOf("share") } // "share" | "alchemy" | "clone"
    var textInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导入模板与属性炼金") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SegmentedOptionRow(
                    options = listOf("share" to "mf:// 分享码", "alchemy" to "属性炼金", "clone" to "克隆本机"),
                    selectedKey = mode,
                    onSelect = { mode = it }
                )

                when (mode) {
                    "share" -> {
                        Text("粘贴 mf:// 开头的模板分享码或完整模板 JSON，解析后可按分类精细微调。", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            placeholder = { Text("mf://eyJpZCI6...") }
                        )
                    }

                    "alchemy" -> {
                        Text("粘贴 ROM 的 build.prop 内容，自动提取身份标识并推导异构核簇与 Vulkan 驱动。", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            placeholder = { Text("ro.product.model=...\nro.build.fingerprint=...") }
                        )
                    }

                    else -> {
                        Text("直接读取本机当前真实物理硬件拓扑（SoC、CPU 分簇、GPU、内存与内核）铸造为可编辑模板。", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (mode) {
                        "share" -> if (textInput.isNotBlank()) onDecodeShare(textInput)
                        "alchemy" -> if (textInput.isNotBlank()) onParseProp(textInput)
                        else -> onCloneHost()
                    }
                }
            ) {
                Text(
                    when (mode) {
                        "share" -> "解析分享码"
                        "alchemy" -> "立即炼成模板"
                        else -> "提取本机拓扑"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private val TplFieldTitles: Map<String, Pair<String, String>> = mapOf(
    "模板 ID" to ("模板 ID（唯一标识）" to "例如 xiaomi_15_ultra"),
    "模板显示名称" to ("模板显示名称" to "例如 Xiaomi 15 Ultra"),
    "BRAND" to ("设备品牌 (BRAND)" to "例如 Xiaomi"),
    "MODEL" to ("设备型号 (MODEL)" to "例如 25010PN30C"),
    "MANUFACTURER" to ("制造商 (MANUFACTURER)" to "例如 Xiaomi"),
    "DEVICE" to ("设备代号 (DEVICE)" to "例如 xuanyuan"),
    "PRODUCT" to ("产品名称 (PRODUCT)" to "例如 xuanyuan"),
    "BOARD" to ("主板代号 (BOARD)" to "例如 sun"),
    "RELEASE" to ("安卓版本 (RELEASE)" to "例如 15"),
    "SDK_INT" to ("SDK 版本 (SDK_INT)" to "例如 35"),
    "BUILD_ID" to ("构建 ID (BUILD_ID)" to "例如 AQ3A.240812.002"),
    "SECURITY_PATCH" to ("安全补丁日期 (SECURITY_PATCH)" to "例如 2025-02-01"),
    "DISPLAY_ID" to ("显示版本号 (DISPLAY_ID)" to "例如 OS2.0.105.0.VOACNXM"),
    "INCREMENTAL" to ("增量版本号 (INCREMENTAL)" to "例如 OS2.0.105.0.VOACNXM"),
    "FINGERPRINT" to ("系统指纹 (FINGERPRINT)" to "例如 Xiaomi/xuanyuan/xuanyuan:15/..."),
    "SOC_MANUFACTURER" to ("SoC 厂商 (SOC_MANUFACTURER)" to "例如 Qualcomm"),
    "SOC_MODEL" to ("SoC 型号 (SOC_MODEL)" to "例如 SM8750"),
    "CPU_CORES" to ("CPU 核心数 (CPU_CORES)" to "例如 8"),
    "CPU_MAX_FREQ (kHz)" to ("最高主频 (kHz)" to "例如 4320000"),
    "CPU_HARDWARE" to ("CPU 硬件名 (CPU_HARDWARE)" to "例如 Qualcomm Technologies, Inc SM8750"),
    "CPU_CLUSTERS" to ("异构核簇频率拓扑 (CPU_CLUSTERS)" to "例如 0-5:384000:3532800,6-7:384000:4320000"),
    "SOC_ID" to ("SoC ID (SOC_ID)" to "例如 618"),
    "SOC_MACHINE" to ("SoC 架构代号 (SOC_MACHINE)" to "例如 Sun"),
    "GL_VENDOR" to ("OpenGL 厂商 (GL_VENDOR)" to "例如 Qualcomm"),
    "GL_RENDERER" to ("OpenGL 渲染器 (GL_RENDERER)" to "例如 Adreno (TM) 830"),
    "GL_VERSION" to ("OpenGL 版本 (GL_VERSION)" to "例如 OpenGL ES 3.2 V@0800.0"),
    "MAX_REFRESH_RATE (Hz)" to ("最高刷新率 (Hz)" to "例如 120"),
    "VK_DEVICE_NAME" to ("Vulkan 设备名 (VK_DEVICE_NAME)" to "例如 Adreno (TM) 830"),
    "VK_VENDOR_ID" to ("Vulkan 厂商 ID (VK_VENDOR_ID)" to "例如 0x5143"),
    "VK_DEVICE_ID" to ("Vulkan 设备 ID (VK_DEVICE_ID)" to "例如 0x43050a01"),
    "VK_API_VERSION" to ("Vulkan API 版本" to "例如 1.3.283"),
    "VK_DRIVER_VERSION" to ("Vulkan 驱动版本" to "例如 512.800.0"),
    "VK_DRIVER_NAME" to ("Vulkan 驱动名 (VK_DRIVER_NAME)" to "例如 Qualcomm Technologies Inc. Adreno Vulkan Driver"),
    "OCL_DEVICE_NAME" to ("OpenCL 设备名 (OCL_DEVICE_NAME)" to "留空表示不伪装 OpenCL"),
    "OCL_VENDOR" to ("OpenCL 厂商 (OCL_VENDOR)" to "例如 QUALCOMM"),
    "OCL_VENDOR_ID" to ("OpenCL 厂商 ID (OCL_VENDOR_ID)" to "例如 0x5143"),
    "OCL_PLATFORM_NAME" to ("OpenCL 平台名 (OCL_PLATFORM_NAME)" to "例如 QUALCOMM Snapdragon(TM)"),
    "OCL_VERSION" to ("OpenCL 版本 (OCL_VERSION)" to "例如 OpenCL 3.0 Adreno"),
    "OCL_DRIVER_VERSION" to ("OpenCL 驱动版本 (OCL_DRIVER_VERSION)" to "例如 OpenCL 3.0"),
    "OCL_COMPUTE_UNITS" to ("OpenCL 计算单元数 (0=不改)" to "例如 12"),
    "OCL_MAX_CLOCK_MHZ" to ("OpenCL 最高频率 MHz (0=不改)" to "例如 1100"),
    "RAM_GB" to ("运行内存 (GB)" to "例如 16"),
    "DDR_TYPE" to ("内存规格 (DDR_TYPE)" to "例如 LPDDR5X"),
    "DDR_VENDOR" to ("内存颗粒厂商 (DDR_VENDOR)" to "例如 Samsung"),
    "KERNEL_RELEASE" to ("内核发行版 (KERNEL_RELEASE)" to "例如 6.6.30-android15-8-g..."),
    "KERNEL_VERSION" to ("内核完整版本 (KERNEL_VERSION)" to "例如 #1 SMP PREEMPT ...")
)

@Composable
private fun TplField(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    onValueChange: (String) -> Unit
) {
    val palette = LocalMiragePalette.current
    val (displayTitle, hint) = TplFieldTitles[label] ?: (label to "请输入 $label")
    Column(modifier = modifier) {
        Text(
            text = displayTitle,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            placeholder = {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                disabledTextColor = palette.textMuted,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.divider,
                cursorColor = palette.accent
            )
        )
    }
}
