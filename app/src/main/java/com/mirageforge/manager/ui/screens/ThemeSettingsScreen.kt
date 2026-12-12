package com.mirageforge.manager.ui.screens

import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.mirageforge.manager.data.UiPreferences
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import com.mirageforge.manager.ui.components.GroupCategoryLabel
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.MirageSliderRow
import com.mirageforge.manager.ui.components.PreferenceRow
import com.mirageforge.manager.ui.components.PreferenceSwitchRow
import com.mirageforge.manager.ui.components.SegmentedOptionRow
import com.mirageforge.manager.ui.theme.FptThemeCodec
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr
import com.mirageforge.manager.ui.theme.MirageAccents
import com.mirageforge.manager.ui.theme.hslToColor
import com.mirageforge.manager.ui.theme.rememberMirageColorScheme
import com.mirageforge.manager.ui.theme.resolveContrastLevel
import com.mirageforge.manager.ui.theme.resolvePaletteStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val PaletteStyleOptions = listOf(
    "tonal_spot" to "TonalSpot",
    "vibrant" to "Vibrant",
    "expressive" to "Expressive",
    "neutral" to "Neutral",
    "monochrome" to "Monochrome",
    "fidelity" to "Fidelity",
    "content" to "Content",
    "rainbow" to "Rainbow",
    "fruitsalad" to "FruitSalad"
)

@Composable
fun ThemeSettingsScreen(
    prefs: UiPreferences,
    onBack: () -> Unit,
    onUpdatePrefs: ((UiPreferences) -> UiPreferences) -> Unit
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingWallpaperSlot by remember { mutableStateOf("main") }

    val pickWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val slot = pendingWallpaperSlot
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val prefix = "custom_wallpaper_${slot}_"
                        val dest = File(context.filesDir, "${prefix}${System.currentTimeMillis()}.jpg")
                        context.filesDir.listFiles()?.filter {
                            it.name.startsWith(prefix) && it.name != dest.name
                        }?.forEach { it.delete() }
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        dest.absolutePath
                    }.getOrNull()
                }
                if (!savedPath.isNullOrBlank()) {
                    val autoHsl = if (slot == "main" && prefs.wallpaperAutoColor) {
                        withContext(Dispatchers.IO) { extractDominantHsl(savedPath) }
                    } else null
                    onUpdatePrefs { cur ->
                        val withWp = when (slot) {
                            "home" -> cur.copy(wallpaperEnabled = true, multiWallpaperEnabled = true, wallpaperHomePath = savedPath)
                            "apps" -> cur.copy(wallpaperEnabled = true, multiWallpaperEnabled = true, wallpaperAppsPath = savedPath)
                            "templates" -> cur.copy(wallpaperEnabled = true, multiWallpaperEnabled = true, wallpaperTemplatesPath = savedPath)
                            "settings" -> cur.copy(wallpaperEnabled = true, multiWallpaperEnabled = true, wallpaperSettingsPath = savedPath)
                            else -> cur.copy(wallpaperEnabled = true, wallpaperPath = savedPath)
                        }
                        if (autoHsl != null) {
                            withWp.copy(
                                dynamicColor = true,
                                accentColor = "custom",
                                customHue = autoHsl[0],
                                customSaturation = autoHsl[1].coerceIn(0.35f, 0.95f),
                                customLightness = autoHsl[2].coerceIn(0.42f, 0.65f)
                            )
                        } else {
                            withWp
                        }
                    }
                }
            }
        }
    }

    val pickFontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedFont = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(context.filesDir, "custom_font_${System.currentTimeMillis()}.ttf")
                        context.filesDir.listFiles()?.filter {
                            it.name.startsWith("custom_font_") && it.name != dest.name
                        }?.forEach { it.delete() }
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        // Validate typeface before applying
                        android.graphics.Typeface.createFromFile(dest)
                        dest.absolutePath
                    }.getOrNull()
                }
                if (!savedFont.isNullOrBlank()) {
                    onUpdatePrefs { it.copy(customFontPath = savedFont) }
                    Toast.makeText(context, "已应用自定义字体", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "字体文件无效，请选择 .ttf 或 .otf 字体", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importFptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = FptThemeCodec.importFpt(context, uri, prefs)
                res.onSuccess { imported ->
                    onUpdatePrefs { imported.prefs }
                    Toast.makeText(context, "已导入 FinaSU 主题：${imported.themeName}", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, "导入失败：${err.message ?: "无效的 .fpt 文件"}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val exportFptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = FptThemeCodec.exportFpt(context, uri, prefs, "MirageForge-FinaSU-Theme")
                res.onSuccess {
                    Toast.makeText(context, "已导出兼容 FinaSU 的 .fpt 主题包", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, "导出失败：${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val isCoui = palette.isCoui
    val isMiuix = palette.isMiuix
    val isDark = palette.isDark
    val isAmoled = prefs.amoledPureBlack && isDark
    val showAmoled = prefs.themeMode == "dark" || (prefs.themeMode == "auto" && isDark)
    val paletteStyle = resolvePaletteStyle(prefs.paletteStyle)
    val colorSpec = if (prefs.colorSpec == "2021") ColorSpec.SpecVersion.SPEC_2021 else ColorSpec.SpecVersion.SPEC_2025
    val contrastLevel = resolveContrastLevel(prefs.colorContrast)
    val hasAnyWp = prefs.hasAnyWallpaper()

    LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            LargePageHeader(
                title = "主题设置",
                subtitle = when {
                    isCoui -> "COUI 17 · FinaSU 完整视觉与主题引擎"
                    isMiuix -> "Miuix · HyperOS 配色与材质"
                    else -> "Material 3 Expressive 调色板引擎"
                },
                onBack = onBack
            )
        }

        // 1. Live Miniature Phone Mockup Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                MiragePhonePreviewCard(
                    uiStyle = prefs.uiStyle,
                    floatingDock = prefs.floatingDock,
                    paletteStyleName = paletteStyle.name,
                    colorSpecName = colorSpec.name
                )
            }
        }

        // 1.5 UI Skin Selector (COUI 17 / Miuix / Material)
        item { GroupCategoryLabel("界面流派 (UI Skin)") }
        item {
            MirageGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SegmentedOptionRow(
                        options = listOf("coui" to "COUI 17", "miuix" to "Miuix", "material" to "Material"),
                        selectedKey = prefs.uiStyle,
                        onSelect = { style: String ->
                            onUpdatePrefs { it.copy(uiStyle = style, floatingDock = style == "coui" || style == "miuix") }
                        }
                    )
                }
            }
        }

        // 2. Material Mode: Seed Color Swatches
        if (!isMiuix && !isCoui) {
            item { GroupCategoryLabel("强调色种子 (Seed Color)") }
            item {
                SeedColorSwatchStrip(
                    prefs = prefs,
                    isDark = isDark,
                    isAmoled = isAmoled,
                    paletteStyle = paletteStyle,
                    colorSpec = colorSpec,
                    contrastLevel = contrastLevel,
                    onUpdatePrefs = onUpdatePrefs
                )
            }
            item {
                AnimatedVisibility(visible = prefs.accentColor == "custom") {
                    MirageGroupCard(modifier = Modifier.padding(top = 10.dp)) {
                        CustomHslSeedEditor(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                    }
                }
            }
        }

        // 3. Appearance Mode (System / Light / Dark) + AMOLED Pure Black
        item { GroupCategoryLabel("外观模式") }
        item {
            MirageGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SegmentedOptionRow(
                        options = listOf("auto" to "跟随系统", "light" to "浅色", "dark" to "深色"),
                        selectedKey = prefs.themeMode,
                        onSelect = { m: String -> onUpdatePrefs { it.copy(themeMode = m) } }
                    )
                }
                AnimatedVisibility(visible = showAmoled) {
                    Column {
                        GroupDivider()
                        PreferenceSwitchRow(
                            title = "AMOLED 纯黑模式",
                            subtitle = "深色模式下使用 #000000 极致纯黑背景",
                            checked = prefs.amoledPureBlack,
                            onCheckedChange = { v -> onUpdatePrefs { it.copy(amoledPureBlack = v) } }
                        )
                    }
                }
            }
        }

        // 4. Color Engine Section (Monet / Seed Color / PaletteStyle / ColorSpec / ColorContrast)
        if (isCoui || isMiuix) {
            item { GroupCategoryLabel(if (isCoui) "COUI Monet 动态配色" else "Miuix Monet 动态配色") }
            item {
                MirageGroupCard {
                    PreferenceSwitchRow(
                        title = "启用 Monet 动态配色",
                        subtitle = if (isCoui) "关闭时使用 COUI 17 原生预设色调；开启后解锁 12 色种子、调色板算法与对比度" else "关闭时保持 HyperOS 纯净中性灰；开启后解锁种子色、调色板风格与对比度",
                        checked = prefs.dynamicColor,
                        onCheckedChange = { v -> onUpdatePrefs { it.copy(dynamicColor = v) } }
                    )
                    AnimatedVisibility(visible = prefs.dynamicColor) {
                        Column {
                            GroupDivider()
                            Column(
                                modifier = Modifier.padding(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "强调色种子 (Seed Color)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                SeedColorSwatchStrip(
                                    prefs = prefs,
                                    isDark = isDark,
                                    isAmoled = isAmoled,
                                    paletteStyle = paletteStyle,
                                    colorSpec = colorSpec,
                                    contrastLevel = contrastLevel,
                                    onUpdatePrefs = onUpdatePrefs
                                )
                                AnimatedVisibility(visible = prefs.accentColor == "custom") {
                                    CustomHslSeedEditor(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                                }
                            }
                            GroupDivider()
                            PaletteAndSpecControls(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                        }
                    }
                }
            }
        } else {
            item { GroupCategoryLabel("Material 调色板算法、规范与对比度") }
            item {
                MirageGroupCard {
                    PaletteAndSpecControls(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                }
            }
        }

        // 5. Style-Exclusive Visuals & Bottom Bar
        item {
            GroupCategoryLabel(
                when {
                    isCoui -> "COUI 17 光学胶囊与底栏"
                    isMiuix -> "Miuix 专属材质与底栏"
                    else -> "Material 专属质感与底栏"
                }
            )
        }
        item {
            MirageGroupCard {
                PreferenceSwitchRow(
                    title = if (isCoui) "COUI 悬浮光学胶囊底栏" else "悬浮液态玻璃底栏",
                    subtitle = when {
                        isCoui -> "Android 14+ 启用 COUI 实时光学折射胶囊；支持横向滑动切页"
                        isMiuix -> "HyperOS 悬浮药丸底栏（关闭切换为经典底栏）"
                        else -> "在 Material 风格下也可开启悬浮液态玻璃底栏"
                    },
                    checked = prefs.floatingDock,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(floatingDock = v) } }
                )

                if (isMiuix) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        GroupDivider()
                        PreferenceSwitchRow(
                            title = "Miuix 实时背景毛玻璃模糊",
                            subtitle = "Android 13+ 顶栏与浮层实时模糊渲染",
                            checked = prefs.blurEnabled,
                            onCheckedChange = { v -> onUpdatePrefs { it.copy(blurEnabled = v) } }
                        )
                    }
                    AnimatedVisibility(visible = prefs.floatingDock && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Column {
                            GroupDivider()
                            PreferenceSwitchRow(
                                title = "底栏液态玻璃光学折射",
                                subtitle = "为悬浮底栏启用 AGSL 透镜折射与高光描边",
                                checked = prefs.liquidGlassEnabled,
                                onCheckedChange = { v -> onUpdatePrefs { it.copy(liquidGlassEnabled = v) } }
                            )
                        }
                    }
                } else if (isCoui) {
                    GroupDivider()
                    PreferenceSwitchRow(
                        title = "COUI 17 轮廓高光与光学聚光灯",
                        subtitle = "Android 13+ 为按钮与交互控件启用动态轮廓光晕与按压聚光",
                        checked = prefs.liquidGlassEnabled,
                        onCheckedChange = { v -> onUpdatePrefs { it.copy(liquidGlassEnabled = v) } }
                    )
                } else {
                    GroupDivider()
                    PreferenceSwitchRow(
                        title = "Material 液态玻璃光学质感层",
                        subtitle = "为 Material 卡片叠加半透明高光描边与背景柔光球",
                        checked = prefs.liquidGlassEnabled,
                        onCheckedChange = { v -> onUpdatePrefs { it.copy(liquidGlassEnabled = v) } }
                    )
                }
                GroupDivider()
                PreferenceSwitchRow(
                    title = tr("Prism 2.0 AGSL 棱镜切边与触点光波", "Prism 2.0 AGSL Chromatic Rim & Touch Ripple"),
                    subtitle = tr("Android 13+ 实时色散切边与触点涟漪，低版本自动降级渐变描边", "Android 13+ live shader refraction; graceful gradient fallback on older OS"),
                    checked = prefs.prismShaderEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(prismShaderEnabled = v) } }
                )
                GroupDivider()
                PreferenceSwitchRow(
                    title = tr("陀螺仪空间微视差", "Gyroscope Spatial Micro-Parallax"),
                    subtitle = tr("30Hz 低通滤波随动壁纸景深与玻璃高光，息屏自动休眠零待机功耗", "30Hz low-pass wallpaper depth & specular sheen; auto-sleeps on screen off"),
                    checked = prefs.prismParallaxEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(prismParallaxEnabled = v) } }
                )
            }
        }

        // 5.5 Custom Wallpaper, Multi-Page Backgrounds & Layering (100% aligned with FinaSU WallpaperCoui)
        item { GroupCategoryLabel(tr("自定义壁纸与多页面背景", "Custom Wallpaper & Multi-Page Layers")) }
        item {
            MirageGroupCard {
                PreferenceSwitchRow(
                    title = tr("启用自定义应用壁纸", "Enable Custom App Wallpaper"),
                    subtitle = if (isCoui) "开启后悬浮胶囊与按钮将实时折射壁纸背景" else "为管理器全局背景铺设自定义图片与景深",
                    icon = Icons.Rounded.Wallpaper,
                    checked = prefs.wallpaperEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(wallpaperEnabled = v) } }
                )
                AnimatedVisibility(visible = prefs.wallpaperEnabled) {
                    Column {
                        GroupDivider()
                        PreferenceRow(
                            title = if (prefs.wallpaperPath.isNotBlank()) "更换全局默认壁纸" else "选择全局默认壁纸",
                            subtitle = if (prefs.wallpaperPath.isNotBlank()) "已应用本地壁纸" else "从相册或文件管理器选取图片",
                            icon = Icons.Rounded.Image,
                            onClick = {
                                pendingWallpaperSlot = "main"
                                pickWallpaperLauncher.launch("image/*")
                            }
                        )
                        GroupDivider()
                        PreferenceSwitchRow(
                            title = "多页面独立壁纸",
                            subtitle = "为概览、应用、模板、设置四个主页面分别指定独立背景图",
                            checked = prefs.multiWallpaperEnabled,
                            onCheckedChange = { v -> onUpdatePrefs { it.copy(multiWallpaperEnabled = v) } }
                        )
                        AnimatedVisibility(visible = prefs.multiWallpaperEnabled) {
                            Column {
                                GroupDivider()
                                PreferenceRow(
                                    title = "概览页独立壁纸",
                                    subtitle = if (prefs.wallpaperHomePath.isNotBlank()) "已设置独立壁纸（点击更换）" else "未设置（回退全局壁纸）",
                                    showChevron = true,
                                    onClick = {
                                        pendingWallpaperSlot = "home"
                                        pickWallpaperLauncher.launch("image/*")
                                    }
                                )
                                GroupDivider()
                                PreferenceRow(
                                    title = "应用页独立壁纸",
                                    subtitle = if (prefs.wallpaperAppsPath.isNotBlank()) "已设置独立壁纸（点击更换）" else "未设置（回退全局壁纸）",
                                    showChevron = true,
                                    onClick = {
                                        pendingWallpaperSlot = "apps"
                                        pickWallpaperLauncher.launch("image/*")
                                    }
                                )
                                GroupDivider()
                                PreferenceRow(
                                    title = "模板页独立壁纸",
                                    subtitle = if (prefs.wallpaperTemplatesPath.isNotBlank()) "已设置独立壁纸（点击更换）" else "未设置（回退全局壁纸）",
                                    showChevron = true,
                                    onClick = {
                                        pendingWallpaperSlot = "templates"
                                        pickWallpaperLauncher.launch("image/*")
                                    }
                                )
                                GroupDivider()
                                PreferenceRow(
                                    title = "设置页独立壁纸",
                                    subtitle = if (prefs.wallpaperSettingsPath.isNotBlank()) "已设置独立壁纸（点击更换）" else "未设置（回退全局壁纸）",
                                    showChevron = true,
                                    onClick = {
                                        pendingWallpaperSlot = "settings"
                                        pickWallpaperLauncher.launch("image/*")
                                    }
                                )
                            }
                        }

                        if (hasAnyWp) {
                            GroupDivider()
                            PreferenceSwitchRow(
                                title = "自动从壁纸提取强调色",
                                subtitle = "开启或更换壁纸时自动采样主色调并生成 Monet 配色",
                                icon = Icons.Rounded.Colorize,
                                checked = prefs.wallpaperAutoColor,
                                onCheckedChange = { v ->
                                    onUpdatePrefs { it.copy(wallpaperAutoColor = v) }
                                    val srcPath = prefs.wallpaperPath.ifBlank { prefs.wallpaperHomePath }
                                    if (v && srcPath.isNotBlank()) {
                                        scope.launch {
                                            val hsl = withContext(Dispatchers.IO) { extractDominantHsl(srcPath) }
                                            if (hsl != null) {
                                                onUpdatePrefs {
                                                    it.copy(
                                                        dynamicColor = true,
                                                        accentColor = "custom",
                                                        customHue = hsl[0],
                                                        customSaturation = hsl[1].coerceIn(0.35f, 0.95f),
                                                        customLightness = hsl[2].coerceIn(0.42f, 0.65f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                            GroupDivider()
                            MirageSliderRow(
                                title = "壁纸不透明度",
                                subtitle = "调节壁纸图像相对于画布底色的可见度",
                                value = prefs.wallpaperOpacity,
                                valueRange = 0.15f..1.0f,
                                valueText = "${(prefs.wallpaperOpacity * 100).roundToInt()}%",
                                onValueChange = { v -> onUpdatePrefs { it.copy(wallpaperOpacity = v) } }
                            )
                            GroupDivider()
                            MirageSliderRow(
                                title = "壁纸模糊强度",
                                subtitle = "Android 12+ 实时高斯模糊半径",
                                value = prefs.wallpaperBlur,
                                valueRange = 0f..40f,
                                valueText = "${prefs.wallpaperBlur.roundToInt()} dp",
                                onValueChange = { v -> onUpdatePrefs { it.copy(wallpaperBlur = v) } }
                            )
                            GroupDivider()
                            PreferenceSwitchRow(
                                title = "昼夜双暗角独立调节",
                                subtitle = "分别设置浅色与深色模式下的壁纸暗角遮罩",
                                checked = prefs.wallpaperDualDim,
                                onCheckedChange = { v -> onUpdatePrefs { it.copy(wallpaperDualDim = v) } }
                            )
                            if (prefs.wallpaperDualDim) {
                                GroupDivider()
                                MirageSliderRow(
                                    title = "白天暗角遮罩",
                                    value = prefs.wallpaperDayDim,
                                    valueRange = 0f..0.85f,
                                    valueText = "${(prefs.wallpaperDayDim * 100).roundToInt()}%",
                                    onValueChange = { v -> onUpdatePrefs { it.copy(wallpaperDayDim = v) } }
                                )
                                GroupDivider()
                                MirageSliderRow(
                                    title = "夜间暗角遮罩",
                                    value = prefs.wallpaperNightDim,
                                    valueRange = 0f..0.85f,
                                    valueText = "${(prefs.wallpaperNightDim * 100).roundToInt()}%",
                                    onValueChange = { v -> onUpdatePrefs { it.copy(wallpaperNightDim = v) } }
                                )
                            } else {
                                GroupDivider()
                                MirageSliderRow(
                                    title = "壁纸暗角遮罩",
                                    subtitle = "确保文字与图标清晰可读",
                                    value = prefs.wallpaperDim,
                                    valueRange = 0f..0.85f,
                                    valueText = "${(prefs.wallpaperDim * 100).roundToInt()}%",
                                    onValueChange = { v -> onUpdatePrefs { it.copy(wallpaperDim = v) } }
                                )
                            }
                            GroupDivider()
                            MirageSliderRow(
                                title = "卡片表面不透明度",
                                subtitle = "调至 0% 可实现 FinaSU 风格全透明无边框通透视觉",
                                value = prefs.wallpaperCardOpacity,
                                valueRange = 0.0f..1.0f,
                                valueText = "${(prefs.wallpaperCardOpacity * 100).roundToInt()}%",
                                onValueChange = { v -> onUpdatePrefs { it.copy(wallpaperCardOpacity = v) } }
                            )
                            GroupDivider()
                            PreferenceSwitchRow(
                                title = "壁纸浅色高对比文字",
                                subtitle = "浅色模式下使用深色或动漫壁纸时，强制显示 FinaSU 风格通透白字",
                                icon = Icons.Rounded.TextFormat,
                                checked = prefs.wallpaperLightText,
                                onCheckedChange = { v -> onUpdatePrefs { it.copy(wallpaperLightText = v) } }
                            )
                            GroupDivider()
                            PreferenceRow(
                                title = "清除全部自定义壁纸",
                                subtitle = "移除全局及各页面背景图并恢复纯色画布",
                                icon = Icons.Rounded.Delete,
                                onClick = {
                                    listOf(
                                        prefs.wallpaperPath,
                                        prefs.wallpaperHomePath,
                                        prefs.wallpaperAppsPath,
                                        prefs.wallpaperTemplatesPath,
                                        prefs.wallpaperSettingsPath
                                    ).filter { it.isNotBlank() }.forEach { p -> runCatching { File(p).delete() } }
                                    onUpdatePrefs {
                                        it.copy(
                                            wallpaperEnabled = false,
                                            wallpaperPath = "",
                                            multiWallpaperEnabled = false,
                                            wallpaperHomePath = "",
                                            wallpaperAppsPath = "",
                                            wallpaperTemplatesPath = "",
                                            wallpaperSettingsPath = ""
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5.7 Custom Font (.ttf / .otf — borrowed from FinaSU FontConfig)
        item { GroupCategoryLabel("自定义应用字体") }
        item {
            MirageGroupCard {
                PreferenceRow(
                    title = if (prefs.customFontPath.isNotBlank()) "更换自定义字体 (.ttf / .otf)" else "选择自定义字体 (.ttf / .otf)",
                    subtitle = if (prefs.customFontPath.isNotBlank()) {
                        "当前已加载：${File(prefs.customFontPath).name}"
                    } else {
                        "默认跟随系统字体，支持导入本地 TTF / OTF 字体并随 .fpt 主题包导出"
                    },
                    icon = Icons.Rounded.FontDownload,
                    showChevron = true,
                    onClick = { pickFontLauncher.launch(arrayOf("*/*")) }
                )
                if (prefs.customFontPath.isNotBlank()) {
                    GroupDivider()
                    PreferenceRow(
                        title = "恢复系统默认字体",
                        subtitle = "清除当前自定义字体文件",
                        icon = Icons.Rounded.Delete,
                        onClick = {
                            runCatching { File(prefs.customFontPath).delete() }
                            onUpdatePrefs { it.copy(customFontPath = "") }
                        }
                    )
                }
            }
        }

        // 5.8 FinaSU .fpt Theme Package Compatibility & Presets
        item { GroupCategoryLabel("FinaSU 主题包 (.fpt) 与快捷方案") }
        item {
            MirageGroupCard {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr("一键视觉方案", "One-Tap Visual Presets"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "preset_glass") {
                            FilterChip(
                                selected = prefs.uiStyle == "coui" && prefs.wallpaperCardOpacity <= 0.25f,
                                onClick = {
                                    onUpdatePrefs {
                                        it.copy(
                                            uiStyle = "coui",
                                            floatingDock = true,
                                            liquidGlassEnabled = true,
                                            prismShaderEnabled = true,
                                            prismParallaxEnabled = true,
                                            wallpaperBlur = 4f,
                                            wallpaperDim = 0.22f,
                                            wallpaperCardOpacity = 0.16f,
                                            wallpaperLightText = it.wallpaperEnabled
                                        )
                                    }
                                },
                                label = { Text("FinaSU 通透玻璃", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        item(key = "preset_cyber") {
                            FilterChip(
                                selected = prefs.themeMode == "dark" && prefs.accentColor == "violet",
                                onClick = {
                                    onUpdatePrefs {
                                        it.copy(
                                            uiStyle = "coui",
                                            themeMode = "dark",
                                            dynamicColor = true,
                                            accentColor = "violet",
                                            paletteStyle = "vibrant",
                                            wallpaperCardOpacity = 0.20f
                                        )
                                    }
                                },
                                label = { Text("暗夜赛博紫", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        item(key = "preset_sakura") {
                            FilterChip(
                                selected = prefs.accentColor == "sakura",
                                onClick = {
                                    onUpdatePrefs {
                                        it.copy(
                                            uiStyle = "coui",
                                            dynamicColor = true,
                                            accentColor = "sakura",
                                            paletteStyle = "expressive",
                                            wallpaperBlur = 6f,
                                            wallpaperCardOpacity = 0.22f
                                        )
                                    }
                                },
                                label = { Text("樱花微醺", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        item(key = "preset_amoled") {
                            FilterChip(
                                selected = prefs.amoledPureBlack && prefs.themeMode == "dark",
                                onClick = {
                                    onUpdatePrefs {
                                        it.copy(
                                            themeMode = "dark",
                                            amoledPureBlack = true,
                                            wallpaperEnabled = false
                                        )
                                    }
                                },
                                label = { Text("AMOLED 纯黑", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                GroupDivider()
                PreferenceRow(
                    title = "导入 FinaSU 主题包 (.fpt)",
                    subtitle = "100% 兼容 FinaSU 加密 .fpt、.zip 与 .json（含多页壁纸、字体与全部配色）",
                    icon = Icons.Rounded.FileUpload,
                    showChevron = true,
                    onClick = { importFptLauncher.launch(arrayOf("*/*")) }
                )
                GroupDivider()
                PreferenceRow(
                    title = "导出当前主题为 .fpt",
                    subtitle = "打包当前配色、对比度、首页布局、多页壁纸与字体为通用 .fpt 文件",
                    icon = Icons.Rounded.FileDownload,
                    showChevron = true,
                    onClick = { exportFptLauncher.launch("MirageForge-Theme.fpt") }
                )
            }
        }

        // 6. Motion & Haptics
        item { GroupCategoryLabel("交互与动效") }
        item {
            MirageGroupCard {
                PreferenceSwitchRow(
                    title = "全局触觉振动反馈",
                    subtitle = "开关与底栏切换时提供线性马达反馈",
                    checked = prefs.hapticEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticEnabled = v) } }
                )
                GroupDivider()
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("过渡动效阻尼曲线", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    SegmentedOptionRow(
                        options = listOf("jelly" to "Q弹", "smooth" to "标准", "snappy" to "极速", "reduced" to "减弱"),
                        selectedKey = prefs.motionPreset,
                        onSelect = { p: String -> onUpdatePrefs { it.copy(motionPreset = p) } }
                    )
                }
            }
        }

        // 7. Home Display Layout, Privacy & Reset (borrowed from FinaSU HomeDisplaySettings)
        item { GroupCategoryLabel("首页布局定制与重置") }
        item {
            MirageGroupCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("首页架构风格", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    SegmentedOptionRow(
                        options = listOf("studio" to "幻境工作台", "list" to "FinaSU 监控流", "grid" to "大字驾驶舱"),
                        selectedKey = prefs.statsLayout,
                        onSelect = { layout: String -> onUpdatePrefs { it.copy(statsLayout = layout) } }
                    )
                }
                GroupDivider()
                PreferenceSwitchRow(
                    title = "显示首页实时系统监控",
                    subtitle = "在概览页展示 CPU 温度、内存占用、各核集群频率与电量进度条",
                    checked = prefs.showSystemMonitor,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showSystemMonitor = v) } }
                )
                GroupDivider()
                PreferenceSwitchRow(
                    title = "隐藏首页状态卡运行模式标签",
                    subtitle = "隐藏顶部状态卡底部的 UDS RPC / PID 徽章，界面更简洁",
                    checked = prefs.hideHeroBadge,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideHeroBadge = v) } }
                )
                GroupDivider()
                PreferenceSwitchRow(
                    title = "首页敏感信息脱敏",
                    subtitle = "隐藏内核版本与 Root / Zygisk 环境详情，方便安全截图分享",
                    icon = Icons.Rounded.VisibilityOff,
                    checked = prefs.hideOverviewSensitive,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideOverviewSensitive = v) } }
                )
                GroupDivider()
                PreferenceRow(
                    title = "恢复默认外观、壁纸与字体设置",
                    subtitle = "重置界面流派、配色种子、首页布局、动效、壁纸与字体为默认值",
                    icon = Icons.Rounded.RestartAlt,
                    onClick = {
                        listOf(
                            prefs.wallpaperPath,
                            prefs.wallpaperHomePath,
                            prefs.wallpaperAppsPath,
                            prefs.wallpaperTemplatesPath,
                            prefs.wallpaperSettingsPath,
                            prefs.customFontPath
                        ).filter { it.isNotBlank() }.forEach { p -> runCatching { File(p).delete() } }
                        onUpdatePrefs {
                            UiPreferences(
                                language = it.language,
                                defaultPropMode = it.defaultPropMode,
                                defaultMountNs = it.defaultMountNs,
                                autoRestartOnSave = it.autoRestartOnSave,
                                customHubUrl = it.customHubUrl
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MiragePhonePreviewCard(
    uiStyle: String,
    floatingDock: Boolean,
    paletteStyleName: String,
    colorSpecName: String
) {
    val isCoui = uiStyle == "coui"
    val isMiuix = uiStyle == "miuix"
    val palette = LocalMiragePalette.current
    Surface(
        modifier = Modifier
            .width(164.dp)
            .aspectRatio(9f / 15.5f),
        shape = RoundedCornerShape(22.dp),
        color = palette.canvas,
        border = BorderStroke(1.2.dp, palette.divider),
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "MirageForge",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isMiuix || isCoui) palette.heroGreenBg else palette.accentContainer)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = when { isCoui -> "COUI 17"; isMiuix -> "Miuix"; else -> "Material" },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMiuix || isCoui) palette.heroGreenFg else palette.onAccentContainer
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardBg)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(palette.textMuted.copy(alpha = 0.35f))
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "$paletteStyleName · $colorSpecName",
                        fontSize = 7.5.sp,
                        color = palette.textMuted,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(if (floatingDock) 26.dp else 24.dp))
            }

            if (floatingDock) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg.copy(alpha = 0.92f))
                        .border(0.8.dp, palette.glassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.textMuted.copy(alpha = 0.4f)))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.textMuted.copy(alpha = 0.4f)))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.textMuted.copy(alpha = 0.4f)))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(palette.cardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accentContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = palette.onAccentContainer, modifier = Modifier.size(11.dp))
                        }
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.textMuted.copy(alpha = 0.4f)))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.textMuted.copy(alpha = 0.4f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun SeedColorSwatchStrip(
    prefs: UiPreferences,
    isDark: Boolean,
    isAmoled: Boolean,
    paletteStyle: PaletteStyle,
    colorSpec: ColorSpec.SpecVersion,
    contrastLevel: Double,
    onUpdatePrefs: ((UiPreferences) -> UiPreferences) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item(key = "swatch_wallpaper") {
                SeedColorSwatchCard(
                    label = "壁纸",
                    seedColor = Color.Unspecified,
                    isSelected = prefs.accentColor == "wallpaper",
                    isDark = isDark,
                    isAmoled = isAmoled,
                    paletteStyle = paletteStyle,
                    colorSpec = colorSpec,
                    contrastLevel = contrastLevel,
                    isWallpaper = true,
                    onClick = { onUpdatePrefs { it.copy(accentColor = "wallpaper") } }
                )
            }
        }

        itemsIndexed(MirageAccents, key = { idx, item -> "${idx}_${item.key}" }) { _, spec ->
            val seed = if (isDark) spec.darkPrimary else spec.lightPrimary
            SeedColorSwatchCard(
                label = spec.label,
                seedColor = seed,
                isSelected = prefs.accentColor == spec.key,
                isDark = isDark,
                isAmoled = isAmoled,
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
                contrastLevel = contrastLevel,
                onClick = { onUpdatePrefs { it.copy(accentColor = spec.key) } }
            )
        }

        item(key = "swatch_custom") {
            val isCustom = prefs.accentColor == "custom"
            val customSeed = hslToColor(prefs.customHue, prefs.customSaturation, prefs.customLightness)
            val palette = LocalMiragePalette.current
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onUpdatePrefs { it.copy(accentColor = "custom") } }
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardElevated,
                    border = if (isCustom) BorderStroke(2.dp, palette.accent) else null,
                    modifier = Modifier.size(66.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCustom) Brush.linearGradient(listOf(customSeed, customSeed.copy(alpha = 0.65f)))
                                    else Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "自定义",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCustom) palette.accent else palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun SeedColorSwatchCard(
    label: String,
    seedColor: Color,
    isSelected: Boolean,
    isDark: Boolean,
    isAmoled: Boolean,
    paletteStyle: PaletteStyle,
    colorSpec: ColorSpec.SpecVersion,
    contrastLevel: Double,
    isWallpaper: Boolean = false,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val palette = LocalMiragePalette.current
    val previewScheme = rememberMirageColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        isAmoled = isAmoled,
        paletteStyle = paletteStyle,
        colorSpec = colorSpec,
        contrastLevel = contrastLevel
    )
    val scale by animateFloatAsState(targetValue = if (isSelected) 1.08f else 1.0f, label = "swatchScale")

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = {
                if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onClick()
            },
            shape = RoundedCornerShape(20.dp),
            color = previewScheme.surfaceContainer,
            modifier = Modifier.size(66.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    drawArc(
                        color = previewScheme.primaryContainer,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                    drawArc(
                        color = previewScheme.tertiaryContainer,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                }

                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn() + scaleIn(initialScale = 0.8f),
                        exit = fadeOut() + scaleOut(targetScale = 0.8f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .border(2.dp, previewScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(previewScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = previewScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(visible = !isSelected && isWallpaper) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = previewScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) palette.accent else palette.textMuted
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CustomHslSeedEditor(
    prefs: UiPreferences,
    onUpdatePrefs: ((UiPreferences) -> UiPreferences) -> Unit
) {
    val palette = LocalMiragePalette.current
    val preview = hslToColor(prefs.customHue, prefs.customSaturation, prefs.customLightness)
    val hex = String.format(
        "#%02X%02X%02X",
        (preview.red * 255).roundToInt().coerceIn(0, 255),
        (preview.green * 255).roundToInt().coerceIn(0, 255),
        (preview.blue * 255).roundToInt().coerceIn(0, 255)
    )
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("色相 (Hue): ${prefs.customHue.roundToInt()}°", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Text(hex, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = preview)
        }
        Slider(
            value = prefs.customHue,
            onValueChange = { h -> onUpdatePrefs { it.copy(customHue = h) } },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview)
        )
        Text("饱和度: ${(prefs.customSaturation * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        Slider(
            value = prefs.customSaturation,
            onValueChange = { s -> onUpdatePrefs { it.copy(customSaturation = s) } },
            valueRange = 0.2f..1.0f,
            colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview)
        )
        Text("亮度: ${(prefs.customLightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        Slider(
            value = prefs.customLightness,
            onValueChange = { l -> onUpdatePrefs { it.copy(customLightness = l) } },
            valueRange = 0.35f..0.75f,
            colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview)
        )
    }
}

@Composable
private fun PaletteAndSpecControls(
    prefs: UiPreferences,
    onUpdatePrefs: ((UiPreferences) -> UiPreferences) -> Unit
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("调色板风格 (PaletteStyle)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(PaletteStyleOptions, key = { _, pair -> pair.first }) { _, (key, label) ->
                FilterChip(
                    selected = prefs.paletteStyle == key,
                    onClick = { onUpdatePrefs { it.copy(paletteStyle = key) } },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text("色彩算法规范 (ColorSpec)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        SegmentedOptionRow(
            options = listOf(
                "2025" to "SPEC_2025（新版）",
                "2021" to "SPEC_2021（经典）"
            ),
            selectedKey = prefs.colorSpec,
            onSelect = { spec: String -> onUpdatePrefs { it.copy(colorSpec = spec) } }
        )

        Spacer(modifier = Modifier.height(2.dp))
        Text("色彩对比度 (Color Contrast)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        SegmentedOptionRow(
            options = listOf(
                "standard" to "标准",
                "medium" to "中等",
                "high" to "高对比"
            ),
            selectedKey = prefs.colorContrast,
            onSelect = { c: String -> onUpdatePrefs { it.copy(colorContrast = c) } }
        )
    }
}

private fun extractDominantHsl(path: String): FloatArray? = runCatching {
    val file = File(path)
    if (!file.exists()) return null
    val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
    val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L
    val stepX = (bmp.width / 24).coerceAtLeast(1)
    val stepY = (bmp.height / 24).coerceAtLeast(1)
    var y = 0
    while (y < bmp.height) {
        var x = 0
        while (x < bmp.width) {
            val px = bmp.getPixel(x, y)
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            val weight = if (maxC - minC > 24 && maxC > 35 && minC < 225) 3L else 1L
            rSum += r * weight
            gSum += g * weight
            bSum += b * weight
            count += weight
            x += stepX
        }
        y += stepY
    }
    bmp.recycle()
    if (count == 0L) return null
    val outHsl = FloatArray(3)
    ColorUtils.RGBToHSL((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt(), outHsl)
    outHsl
}.getOrNull()
