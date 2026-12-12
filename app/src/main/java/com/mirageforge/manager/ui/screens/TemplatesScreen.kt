package com.mirageforge.manager.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.ui.MirageUiState
import com.mirageforge.manager.ui.component.coui.CouiTopBarBackButton
import com.mirageforge.manager.ui.component.coui.CouiTopBarCircleButton
import com.mirageforge.manager.ui.component.coui.MirageCouiFab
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
import com.mirageforge.manager.ui.prism.SiliconDieCanvas
import com.mirageforge.manager.ui.prism.SiliconDieSpec
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr
import java.util.Locale

private enum class TemplateCategory(val title: String, val icon: ImageVector) {
    SYSTEM("系统属性与 Build", Icons.Rounded.PhoneAndroid),
    CPU("CPU 拓扑与频率", Icons.Rounded.Memory),
    GPU("GPU 与 Vulkan 驱动", Icons.Rounded.Speed),
    MEMORY("内存与内核信息", Icons.Rounded.Storage),
    CUSTOM("自定义属性池", Icons.Rounded.Code)
}

/**
 * MirageForge Prism 2.0 硬件模板库（动态微架构硅基铭牌库）：
 * - 每张模板卡实时绘制活体硅基芯片图谱（SiliconDieBadge），直观呈现核簇比例、L3 总线与 GPU 阵列
 * - 支持按芯片家族（全部 / Snapdragon / Dimensity / Tensor / Apple / Gaming）一键筛选
 * - 点击铭牌卡弹出光学硬件规格抽屉（ModalBottomSheet），并支持 5 分类实时预览全屏编辑器
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    var editingTemplate by remember { mutableStateOf<DeviceTemplate?>(null) }
    var isEditingExisting by remember { mutableStateOf(false) }

    var previewTemplate by remember { mutableStateOf<DeviceTemplate?>(null) }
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
            var selectedFamily by remember { mutableStateOf("ALL") }

            val templateSpecs = remember(allTemplates, palette.accent) {
                allTemplates.associateWith { SiliconDieSpec.fromTemplate(it, palette.accent) }
            }

            val allFamilyLabel = tr("全部", "All")
            val availableFamilies = remember(templateSpecs, allFamilyLabel) {
                val codes = templateSpecs.values.map { it.brandSpec.code to it.brandSpec.familyName }.distinctBy { it.first }
                listOf("ALL" to allFamilyLabel) + codes
            }

            val templates = remember(allTemplates, templateSpecs, searchQuery, selectedFamily) {
                val q = searchQuery.trim().lowercase()
                allTemplates.filter { tpl ->
                    val familyMatch = selectedFamily == "ALL" || templateSpecs[tpl]?.brandSpec?.code == selectedFamily
                    val queryMatch = q.isEmpty() ||
                        tpl.name.lowercase().contains(q) ||
                        tpl.id.lowercase().contains(q) ||
                        tpl.brand.lowercase().contains(q) ||
                        tpl.model.lowercase().contains(q) ||
                        tpl.socModel.lowercase().contains(q) ||
                        tpl.glRenderer.lowercase().contains(q)
                    familyMatch && queryMatch
                }
            }

            val listState = rememberLazyListState()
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
            val hasWallpaper = palette.hasAnyWallpaper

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
                    contentPadding = PaddingValues(bottom = 136.dp),
                    verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                ) {
                    item(key = "tpl_header") {
                        LargePageHeader(
                            title = tr("硅基铭牌库", "Silicon Spec Plates"),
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
                        item(key = "tpl_search_and_filter") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MirageSearchBar(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    placeholder = "搜索铭牌名称、品牌、SoC 或 GPU..."
                                )
                                if (availableFamilies.size > 2) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = PrismTokens.ScreenHorizontalGutter),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        availableFamilies.forEach { (code, label) ->
                                            val selected = selectedFamily == code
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
                                                    .clickable { selectedFamily = code }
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
                            }
                        }
                    }

                    if (templates.isEmpty()) {
                        item(key = "tpl_empty_state") {
                            MirageEmptyState(
                                icon = Icons.Rounded.Memory,
                                title = if (allTemplates.isEmpty()) "铭牌库为空" else "未找到匹配铭牌",
                                subtitle = if (allTemplates.isEmpty()) {
                                    "可从云端旗舰库一键拉取，或解析 build.prop、点击右下角铸造全新硬件拓扑。"
                                } else {
                                    "尝试更换芯片家族筛选或清空搜索关键词。"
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
                                            text = "重置筛选",
                                            onClick = {
                                                searchQuery = ""
                                                selectedFamily = "ALL"
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = templates,
                            key = { idx, tpl -> "${idx}_${tpl.id.ifBlank { tpl.name }}" }
                        ) { _, tpl ->
                            val boundCount = state.appRoutes.values.count { it.tplId == tpl.id }
                            val dieSpec = templateSpecs[tpl] ?: SiliconDieSpec.fromTemplate(tpl, palette.accent)
                            SiliconSpecPlateCard(
                                tpl = tpl,
                                dieSpec = dieSpec,
                                boundCount = boundCount,
                                onPreview = { previewTemplate = tpl },
                                onEdit = {
                                    isEditingExisting = true
                                    editingTemplate = tpl
                                },
                                onViewApps = { activeAppsTpl = tpl },
                                onShare = {
                                    val code = onEncodeShareCode(tpl)
                                    context.getSystemService(ClipboardManager::class.java)
                                        ?.setPrimaryClip(ClipData.newPlainText("template_share", code))
                                    onShowToast("已复制 mf:// 模板分享码到剪贴板！")
                                },
                                onDelete = { onDeleteTemplate(tpl.id) }
                            )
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
                        icon = { Icon(Icons.Rounded.Add, contentDescription = "铸造模板") },
                        label = "铸造模板",
                        backdrop = listBackdrop,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 104.dp)
                    )
                } else {
                    LiquidPrimaryButton(
                        text = if (fabExpanded) "铸造模板" else "",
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

    // 光学底部规格抽屉（点击硅基铭牌卡弹出）
    val sheetTpl = previewTemplate
    if (sheetTpl != null) {
        val dieSpec = remember(sheetTpl, palette.accent) { SiliconDieSpec.fromTemplate(sheetTpl, palette.accent) }
        val boundPkgs = remember(state.appRoutes, sheetTpl.id) {
            state.appRoutes.filterValues { it.tplId == sheetTpl.id }.keys.toList()
        }
        val labelMap = remember(state.installedApps) { state.installedApps.associate { it.pkg to it.label } }
        val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))

        ModalBottomSheet(
            onDismissRequest = { previewTemplate = null },
            sheetState = sheetState,
            containerColor = palette.cardElevated,
            shape = RoundedCornerShape(topStart = PrismTokens.OuterRadius, topEnd = PrismTokens.OuterRadius)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(PrismTokens.InnerShape)
                            .background(dieSpec.brandSpec.primaryColor.copy(alpha = if (palette.isDark) 0.14f else 0.08f))
                            .padding(6.dp)
                    ) {
                        SiliconDieCanvas(
                            spec = dieSpec,
                            modifier = Modifier.fillMaxSize(),
                            animated = true,
                            showPins = true
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = sheetTpl.name.ifBlank { sheetTpl.id },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOf(sheetTpl.brand, sheetTpl.model, sheetTpl.socModel)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = dieSpec.brandSpec.primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${dieSpec.topologyLabel} 核心 · ${dieSpec.maxFreqGhz} · ${dieSpec.ramGb}GB ${dieSpec.ddrType}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textMuted
                        )
                    }
                }

                // 硬件参数矩阵
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PrismTokens.InnerShape)
                        .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.06f else 0.04f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpecSheetRow("系统版本", "Android ${sheetTpl.release.ifBlank { "-" }} (SDK ${sheetTpl.sdkInt.ifBlank { "-" }}) · ${sheetTpl.maxRefreshRate}Hz")
                    SpecSheetRow("OpenGL / GPU", sheetTpl.glRenderer.ifBlank { "-" })
                    SpecSheetRow("Vulkan 驱动", sheetTpl.vkDeviceName.ifBlank { "-" })
                    if (sheetTpl.oclDeviceName.isNotBlank()) {
                        SpecSheetRow("OpenCL 计算层", "${sheetTpl.oclDeviceName} (${sheetTpl.oclComputeUnits} CU)")
                    }
                    SpecSheetRow("系统指纹", sheetTpl.fingerprint.ifBlank { "-" })
                }

                if (boundPkgs.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "已绑定应用 (${boundPkgs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            boundPkgs.take(8).forEach { pkg ->
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.08f else 0.05f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    InstalledAppIcon(pkg = pkg, size = 18.dp)
                                    Text(
                                        text = labelMap[pkg] ?: pkg.substringAfterLast('.'),
                                        fontSize = 11.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 快捷动作胶囊组
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrismPillAction(
                        label = "深度编辑",
                        icon = Icons.Rounded.Edit,
                        highlighted = true,
                        accentOverride = dieSpec.brandSpec.primaryColor,
                        onClick = {
                            previewTemplate = null
                            isEditingExisting = true
                            editingTemplate = sheetTpl
                        },
                        modifier = Modifier.weight(1.1f)
                    )
                    PrismPillAction(
                        label = "分享码",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            val code = onEncodeShareCode(sheetTpl)
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("template_share", code))
                            onShowToast("已复制 mf:// 模板分享码到剪贴板！")
                        },
                        modifier = Modifier.weight(0.95f)
                    )
                    PrismPillAction(
                        label = "删除",
                        icon = Icons.Rounded.Delete,
                        accentOverride = palette.crimson,
                        onClick = {
                            previewTemplate = null
                            onDeleteTemplate(sheetTpl.id)
                        },
                        modifier = Modifier.weight(0.75f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        boundPkgs.forEach { pkg ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InstalledAppIcon(pkg = pkg, size = 24.dp)
                                Column {
                                    Text(labelMap[pkg] ?: pkg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text(pkg, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                            }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SiliconSpecPlateCard(
    tpl: DeviceTemplate,
    dieSpec: SiliconDieSpec,
    boundCount: Int,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onViewApps: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val brandColor = dieSpec.brandSpec.primaryColor
    val subtitleLine = listOf(
        "${tpl.brand} ${tpl.model}".trim(),
        tpl.socModel.ifBlank { tpl.hardware }
    ).filter { it.isNotBlank() }.joinToString(" · ")

    PrismSurface(
        accentOverride = brandColor,
        onClick = onPreview
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 顶部铭牌主区：左 64dp 活体硅基芯片图谱 / 右 硬件标题 + 微架构参数
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(PrismTokens.InnerShape)
                        .background(brandColor.copy(alpha = if (palette.isDark) 0.12f else 0.07f))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SiliconDieBadge(
                        spec = dieSpec,
                        size = 56.dp,
                        animated = boundCount > 0
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tpl.name.ifBlank { tpl.id },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(
                            label = if (boundCount > 0) "生效 $boundCount" else dieSpec.brandSpec.code,
                            color = if (boundCount > 0) palette.emerald else brandColor,
                            showDot = boundCount > 0
                        )
                    }

                    if (subtitleLine.isNotBlank()) {
                        Text(
                            text = subtitleLine,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = listOf(
                            "${dieSpec.topologyLabel}C",
                            dieSpec.maxFreqGhz,
                            dieSpec.gpuShort
                        ).filter { it.isNotBlank() && it != "--" }.joinToString(" · "),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 规格胶囊标签带
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (tpl.ramGb > 0) {
                    SpecMiniBadge("${tpl.ramGb}GB ${tpl.ddrType}".trim(), brandColor)
                }
                if (tpl.maxRefreshRate > 0) {
                    SpecMiniBadge("${tpl.maxRefreshRate}Hz", palette.amber)
                }
                if (tpl.release.isNotBlank()) {
                    SpecMiniBadge("Android ${tpl.release}", palette.textSecondary)
                }
                if (dieSpec.hasVulkan) {
                    SpecMiniBadge("Vulkan", palette.emerald)
                }
                if (dieSpec.hasOpenCl) {
                    SpecMiniBadge("OpenCL", palette.accentSecondary)
                }
            }

            androidx.compose.material3.HorizontalDivider(thickness = 0.6.dp, color = palette.divider)

            // 底部同心快捷动作胶囊栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrismPillAction(
                    label = "编辑",
                    icon = Icons.Rounded.Edit,
                    highlighted = true,
                    accentOverride = brandColor,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
                PrismPillAction(
                    label = "应用 ($boundCount)",
                    icon = Icons.Rounded.Apps,
                    onClick = onViewApps,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = "复制分享码", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "删除模板", tint = palette.crimson, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun SpecMiniBadge(text: String, tint: Color) {
    val palette = LocalMiragePalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = if (palette.isDark) 0.16f else 0.10f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
    }
}

@Composable
private fun SpecSheetRow(label: String, value: String) {
    val palette = LocalMiragePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(text = label, fontSize = 10.sp, color = palette.textMuted)
        Text(
            text = value,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 全屏 5 分类硬件模板编辑器（集成实时活体硅基芯片图谱预览）：
 * 编辑 CPU 核心、集群频率、SoC 型号或 GPU 预设时，顶部芯片微架构实时同步重绘。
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
    val liveSpec = remember(draft, palette.accent) { SiliconDieSpec.fromTemplate(draft, palette.accent) }

    BackHandler {
        if (activeCategory != null) {
            activeCategory = null
        } else {
            onBack()
        }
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
                    CouiTopBarBackButton(
                        onClick = { if (activeCategory != null) activeCategory = null else onBack() }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    IconButton(onClick = { if (activeCategory != null) activeCategory = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.textPrimary)
                    }
                }
                Column {
                    Text(
                        text = activeCategory?.title ?: if (isExisting) "编辑硅基铭牌" else "铸造硅基铭牌",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = draft.name.ifBlank { draft.id },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                ) {
                    // 实时活体硅基芯片预览与基础命名卡
                    item(key = "editor_identity_card") {
                        PrismSurface(accentOverride = liveSpec.brandSpec.primaryColor) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(PrismTokens.InnerShape)
                                            .background(liveSpec.brandSpec.primaryColor.copy(alpha = if (palette.isDark) 0.14f else 0.08f))
                                            .padding(5.dp)
                                    ) {
                                        SiliconDieCanvas(
                                            spec = liveSpec,
                                            modifier = Modifier.fillMaxSize(),
                                            animated = true
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "${liveSpec.brandSpec.familyName} 实时拓扑",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${liveSpec.topologyLabel} 核心 · ${liveSpec.maxFreqGhz} · ${liveSpec.ramGb}GB ${liveSpec.ddrType}",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = liveSpec.brandSpec.primaryColor
                                        )
                                        Text(
                                            text = liveSpec.gpuShort,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                TplField("模板 ID", draft.id, enabled = !isExisting) { draft = draft.copy(id = it) }
                                TplField("模板显示名称", draft.name) { draft = draft.copy(name = it) }

                                if (isExisting) {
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
                    }

                    val customLines = draft.customProps.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .count()

                    val summaries = mapOf(
                        TemplateCategory.SYSTEM to "${draft.brand.ifBlank { "-" }} · ${draft.model.ifBlank { "-" }} · Android ${draft.release.ifBlank { "-" }} (SDK ${draft.sdkInt.ifBlank { "-" }})",
                        TemplateCategory.CPU to "${draft.socModel.ifBlank { draft.board.ifBlank { "-" } }} · ${liveSpec.topologyLabel} 核 · ${String.format(Locale.US, "%.2f", draft.cpuMaxFreq / 1_000_000.0)} GHz",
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

                    items(TemplateCategory.entries, key = { it.name }) { category ->
                        val catAccent = accents[category] ?: palette.accent
                        PrismSurface(
                            accentOverride = catAccent,
                            onClick = { activeCategory = category }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(PrismTokens.ChipShape)
                                        .background(catAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(category.icon, contentDescription = null, tint = catAccent, modifier = Modifier.size(21.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = summaries[category].orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(PrismTokens.BentoGap)
                ) {
                    item(key = "editor_form_${cat.name}") {
                        PrismSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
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
                    itemsIndexed(
                        items = state.hubTemplates,
                        key = { idx, tpl -> "hub_${idx}_${tpl.id.ifBlank { tpl.name }}" }
                    ) { _, tpl ->
                        val dieSpec = remember(tpl, palette.accent) { SiliconDieSpec.fromTemplate(tpl, palette.accent) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PrismTokens.InnerShape)
                                .background(palette.cardElevated)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SiliconDieBadge(spec = dieSpec, size = 38.dp, animated = false)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${tpl.socModel} · ${dieSpec.gpuShort} · ${tpl.ramGb}GB",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onImport(tpl) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("入库", style = MaterialTheme.typography.labelSmall)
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
    var mode by remember { mutableStateOf("share") }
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
            shape = PrismTokens.ChipShape,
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
