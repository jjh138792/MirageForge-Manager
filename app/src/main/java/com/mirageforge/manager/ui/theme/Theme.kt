package com.mirageforge.manager.ui.theme

import android.app.Activity
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowInsetsControllerCompat
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiDarkTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.mirageforge.manager.data.UiPreferences
import com.mirageforge.manager.ui.coui.CouiCapabilities
import com.mirageforge.manager.ui.coui.CouiShapes
import com.mirageforge.manager.ui.coui.LocalCouiCapabilities
import com.mirageforge.manager.ui.coui.mirageCouiColorScheme
import com.mirageforge.manager.ui.coui.nativeCouiColorScheme
import com.mirageforge.manager.ui.prism.LocalPrismTilt
import com.mirageforge.manager.ui.prism.rememberPrismTiltState
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import java.io.File
import kotlin.math.abs

val LocalColorMode = staticCompositionLocalOf { 0 }
val LocalEnableBlur = staticCompositionLocalOf { true }
val LocalEnableFloatingBottomBar = staticCompositionLocalOf { true }
val LocalEnableFloatingBottomBarBlur = staticCompositionLocalOf { true }

@Composable
@ReadOnlyComposable
fun isInDarkTheme(): Boolean {
    return when (LocalColorMode.current) {
        1, 4 -> false
        2, 5, 6 -> true
        else -> isSystemInDarkTheme()
    }
}

@Immutable
data class MiragePalette(
    val isDark: Boolean,
    val isCoui: Boolean,
    val isMiuix: Boolean,
    val liquidGlassEnabled: Boolean,
    val prismShaderEnabled: Boolean,
    val prismParallaxEnabled: Boolean,
    val blurEnabled: Boolean,
    val hapticEnabled: Boolean,
    val wallpaperEnabled: Boolean,
    val wallpaperPath: String,
    val multiWallpaperEnabled: Boolean,
    val wallpaperHomePath: String,
    val wallpaperAppsPath: String,
    val wallpaperTemplatesPath: String,
    val wallpaperSettingsPath: String,
    val wallpaperBlur: Float,
    val wallpaperDim: Float,
    val wallpaperCardOpacity: Float,
    val wallpaperOpacity: Float,
    val motionPreset: String,
    val motionDamping: Float,
    val motionStiffness: Float,
    val motionDurationMs: Int,
    val canvas: Color,
    val cardBg: Color,
    val cardElevated: Color,
    val divider: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val accentSecondary: Color,
    val heroGreenBg: Color,
    val heroGreenFg: Color,
    val emerald: Color,
    val amber: Color,
    val crimson: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
) {
    val hasAnyWallpaper: Boolean
        get() = wallpaperEnabled && (
            wallpaperPath.isNotBlank() ||
                (multiWallpaperEnabled && (
                    wallpaperHomePath.isNotBlank() ||
                        wallpaperAppsPath.isNotBlank() ||
                        wallpaperTemplatesPath.isNotBlank() ||
                        wallpaperSettingsPath.isNotBlank()
                    ))
            )

    fun activeWallpaperFor(pageKey: String): String {
        if (!wallpaperEnabled) return ""
        if (multiWallpaperEnabled) {
            val pagePath = when (pageKey) {
                "home" -> wallpaperHomePath
                "apps" -> wallpaperAppsPath
                "templates" -> wallpaperTemplatesPath
                "settings" -> wallpaperSettingsPath
                else -> ""
            }
            if (pagePath.isNotBlank()) return pagePath
        }
        return wallpaperPath
    }
}

data class AccentSpec(
    val key: String,
    val label: String,
    val darkPrimary: Color,
    val lightPrimary: Color,
    val secondary: Color
)

val MirageAccents = listOf(
    AccentSpec("blue", "海蔚蓝", Color(0xFF4D94FF), Color(0xFF3482FF), Color(0xFF06B6D4)),
    AccentSpec("indigo", "星靛", Color(0xFF818CF8), Color(0xFF4355B9), Color(0xFF38BDF8)),
    AccentSpec("violet", "幻紫", Color(0xFF9D7BFF), Color(0xFF6F43C0), Color(0xFF38BDF8)),
    AccentSpec("cyan", "青曜", Color(0xFF22D3EE), Color(0xFF006876), Color(0xFF818CF8)),
    AccentSpec("teal", "碧青", Color(0xFF2DD4BF), Color(0xFF006A60), Color(0xFF38BDF8)),
    AccentSpec("emerald", "翡翠", Color(0xFF34D399), Color(0xFF006E1A), Color(0xFF14B8A6)),
    AccentSpec("amber", "琥珀", Color(0xFFFBBF24), Color(0xFF785900), Color(0xFFF472B6)),
    AccentSpec("orange", "暖橙", Color(0xFFFB923C), Color(0xFF8B5000), Color(0xFFF59E0B)),
    AccentSpec("rose", "绯红", Color(0xFFFB7185), Color(0xFFBC004B), Color(0xFFA78BFA)),
    AccentSpec("sakura", "樱粉", Color(0xFFF472B6), Color(0xFF9B404F), Color(0xFFC084FC)),
    AccentSpec("brown", "焦糖棕", Color(0xFFD6A27E), Color(0xFF9A4522), Color(0xFFF59E0B)),
    AccentSpec("ink_wash", "水墨灰", Color(0xFFA1A1AA), Color(0xFF424242), Color(0xFF71717A))
)

fun hslToColor(h: Float, s: Float, l: Float): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val lig = l.coerceIn(0f, 1f)
    val c = (1f - abs(2f * lig - 1f)) * sat
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = lig - c / 2f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color((r1 + m).coerceIn(0f, 1f), (g1 + m).coerceIn(0f, 1f), (b1 + m).coerceIn(0f, 1f))
}

val LocalMiragePalette = staticCompositionLocalOf {
    MiragePalette(
        isDark = false,
        isCoui = true,
        isMiuix = false,
        liquidGlassEnabled = true,
        prismShaderEnabled = true,
        prismParallaxEnabled = true,
        blurEnabled = true,
        hapticEnabled = true,
        wallpaperEnabled = false,
        wallpaperPath = "",
        multiWallpaperEnabled = false,
        wallpaperHomePath = "",
        wallpaperAppsPath = "",
        wallpaperTemplatesPath = "",
        wallpaperSettingsPath = "",
        wallpaperBlur = 4f,
        wallpaperDim = 0.22f,
        wallpaperCardOpacity = 0.22f,
        wallpaperOpacity = 1.0f,
        motionPreset = "smooth",
        motionDamping = 0.76f,
        motionStiffness = 440f,
        motionDurationMs = 220,
        canvas = Color(0xFFF7F7F7),
        cardBg = Color.White,
        cardElevated = Color(0xFFF0F0F2),
        divider = Color(0x14000000),
        glassBorder = Color(0xCCFFFFFF),
        glassHighlight = Color(0xF5FFFFFF),
        accent = Color(0xFF3482FF),
        accentContainer = Color(0xFFE0EEFF),
        onAccentContainer = Color(0xFF1D4ED8),
        accentSecondary = Color(0xFF06B6D4),
        heroGreenBg = Color(0xFFDDFCE4),
        heroGreenFg = Color(0xFF22C55E),
        emerald = Color(0xFF16A34A),
        amber = Color(0xFFD97706),
        crimson = Color(0xFFE11D48),
        textPrimary = Color(0xFF111827),
        textSecondary = Color(0xFF4B5563),
        textMuted = Color(0xFF6B7280)
    )
}

fun resolvePaletteStyle(key: String): PaletteStyle = when (key.lowercase()) {
    "tonal_spot", "tonalspot" -> PaletteStyle.TonalSpot
    "vibrant" -> PaletteStyle.Vibrant
    "expressive" -> PaletteStyle.Expressive
    "neutral" -> PaletteStyle.Neutral
    "monochrome" -> PaletteStyle.Monochrome
    "fidelity" -> PaletteStyle.Fidelity
    "content" -> PaletteStyle.Content
    "rainbow" -> PaletteStyle.Rainbow
    "fruitsalad", "fruit_salad" -> PaletteStyle.FruitSalad
    else -> PaletteStyle.TonalSpot
}

@Composable
fun MirageTheme(
    prefs: UiPreferences,
    content: @Composable (isDark: Boolean) -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val amoled = prefs.amoledPureBlack && isDark
    val isCoui = prefs.uiStyle == "coui"
    val isMiuix = prefs.uiStyle == "miuix"
    val paletteStyle = resolvePaletteStyle(prefs.paletteStyle)
    val colorSpec = if (prefs.colorSpec == "2021") ColorSpec.SpecVersion.SPEC_2021 else ColorSpec.SpecVersion.SPEC_2025
    val contrastLevel = resolveContrastLevel(prefs.colorContrast)
    val hasActiveWallpaper = prefs.wallpaperEnabled && prefs.hasAnyWallpaper()
    val prismTiltState = rememberPrismTiltState(enabled = prefs.prismParallaxEnabled && prefs.liquidGlassEnabled)

    val customFontFamily = remember(prefs.customFontPath) {
        if (prefs.customFontPath.isBlank()) {
            FontFamily.Default
        } else {
            runCatching {
                val f = File(prefs.customFontPath)
                if (f.isFile && f.length() > 0L) FontFamily(Typeface.createFromFile(f)) else FontFamily.Default
            }.getOrDefault(FontFamily.Default)
        }
    }
    val resolvedTypography = remember(customFontFamily) { getTypography(customFontFamily) }

    val seedColor: Color = when {
        prefs.accentColor == "wallpaper" -> Color.Unspecified
        prefs.accentColor == "custom" -> hslToColor(prefs.customHue, prefs.customSaturation, prefs.customLightness)
        else -> {
            val spec = MirageAccents.find { it.key == prefs.accentColor } ?: MirageAccents.first()
            if (isDark) spec.darkPrimary else spec.lightPrimary
        }
    }

    val colorModeInt = when {
        amoled -> 6
        prefs.dynamicColor && prefs.themeMode == "auto" -> 3
        prefs.dynamicColor && prefs.themeMode == "light" -> 4
        prefs.dynamicColor && prefs.themeMode == "dark" -> 5
        prefs.themeMode == "light" -> 1
        prefs.themeMode == "dark" -> 2
        else -> 0
    }

    val m3Scheme: ColorScheme = rememberMirageColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        isAmoled = amoled,
        paletteStyle = paletteStyle,
        colorSpec = colorSpec,
        contrastLevel = contrastLevel
    ).animateAsState()

    val couiUseCustomAccent = prefs.dynamicColor || prefs.accentColor != "blue"
    val couiNativeScheme = if (isCoui && !couiUseCustomAccent) {
        remember(isDark, amoled) { nativeCouiColorScheme(isDark, amoled) }
    } else {
        null
    }
    val pageScheme = couiNativeScheme ?: m3Scheme

    val miuixPaletteStyle = try {
        ThemePaletteStyle.valueOf(paletteStyle.name)
    } catch (_: Exception) {
        ThemePaletteStyle.TonalSpot
    }

    val resolvedKeyColor: Color? = when {
        seedColor != Color.Unspecified -> seedColor
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S ->
            if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
        else -> Color(0xFF3482FF)
    }

    val miuixController = ThemeController(
        colorSchemeMode = when {
            prefs.dynamicColor && prefs.themeMode == "auto" -> ColorSchemeMode.MonetSystem
            prefs.dynamicColor && prefs.themeMode == "light" -> ColorSchemeMode.MonetLight
            prefs.dynamicColor && prefs.themeMode == "dark" -> ColorSchemeMode.MonetDark
            prefs.themeMode == "light" -> ColorSchemeMode.Light
            prefs.themeMode == "dark" -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.System
        },
        keyColor = if (prefs.dynamicColor) resolvedKeyColor else null,
        isDark = isDark,
        paletteStyle = miuixPaletteStyle,
        colorSpec = if (colorSpec.effectiveFor(paletteStyle) == ColorSpec.SpecVersion.SPEC_2025) {
            ThemeColorSpec.Spec2025
        } else {
            ThemeColorSpec.Spec2021
        }
    )

    val (damping, stiffness, durationMs) = when (prefs.motionPreset) {
        "jelly" -> Triple(0.58f, 360f, 290)
        "snappy" -> Triple(0.86f, 640f, 150)
        "reduced" -> Triple(1.0f, 920f, 80)
        else -> Triple(0.76f, 440f, 220)
    }

    LaunchedEffect(isDark) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        runCatching {
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MiuixTheme(controller = miuixController) {
        val miuixScheme = MiuixTheme.colorScheme
        MaterialExpressiveTheme(
            colorScheme = pageScheme,
            motionScheme = MotionScheme.expressive(),
            typography = resolvedTypography,
            shapes = if (isCoui) CouiShapes else androidx.compose.material3.MaterialTheme.shapes
        ) {
            val couiPreset = if (isDark) CouiPresets.Dark else CouiPresets.Light
            val couiResolvedAccent = when {
                couiUseCustomAccent -> m3Scheme.primary
                else -> couiPreset.accentOnSurface
            }

            val bridgedPalette = MiragePalette(
                isDark = isDark,
                isCoui = isCoui,
                isMiuix = isMiuix,
                liquidGlassEnabled = prefs.liquidGlassEnabled,
                prismShaderEnabled = prefs.prismShaderEnabled,
                prismParallaxEnabled = prefs.prismParallaxEnabled,
                blurEnabled = prefs.blurEnabled,
                hapticEnabled = prefs.hapticEnabled,
                wallpaperEnabled = prefs.wallpaperEnabled,
                wallpaperPath = prefs.wallpaperPath,
                multiWallpaperEnabled = prefs.multiWallpaperEnabled,
                wallpaperHomePath = prefs.wallpaperHomePath,
                wallpaperAppsPath = prefs.wallpaperAppsPath,
                wallpaperTemplatesPath = prefs.wallpaperTemplatesPath,
                wallpaperSettingsPath = prefs.wallpaperSettingsPath,
                wallpaperBlur = prefs.wallpaperBlur,
                wallpaperDim = if (prefs.wallpaperDualDim) (if (isDark) prefs.wallpaperNightDim else prefs.wallpaperDayDim) else prefs.wallpaperDim,
                wallpaperCardOpacity = prefs.wallpaperCardOpacity,
                wallpaperOpacity = prefs.wallpaperOpacity,
                motionPreset = prefs.motionPreset,
                motionDamping = damping,
                motionStiffness = stiffness,
                motionDurationMs = durationMs,
                canvas = when {
                    isCoui -> if (amoled) Color.Black else pageScheme.background
                    isMiuix -> when {
                        amoled -> Color.Black
                        prefs.dynamicColor -> miuixScheme.background
                        isDark -> Color.Black
                        else -> Color(0xFFF7F7F7)
                    }
                    else -> if (amoled) Color.Black else m3Scheme.surfaceContainerLow
                },
                cardBg = run {
                    val base = when {
                        isCoui -> if (couiNativeScheme != null) couiPreset.card else pageScheme.surfaceContainer
                        isMiuix -> when {
                            prefs.dynamicColor -> miuixScheme.surfaceContainer
                            isDark -> Color(0xFF1C1C1E)
                            else -> Color.White
                        }
                        else -> m3Scheme.surfaceContainerLowest
                    }
                    if (hasActiveWallpaper) {
                        base.copy(alpha = prefs.wallpaperCardOpacity.coerceIn(0f, 1f))
                    } else {
                        base
                    }
                },
                cardElevated = when {
                    isCoui -> if (couiNativeScheme != null) couiPreset.container else pageScheme.surfaceContainerHigh
                    isMiuix -> when {
                        prefs.dynamicColor -> miuixScheme.surfaceContainerHigh
                        isDark -> Color(0xFF28282C)
                        else -> Color(0xFFF2F2F7)
                    }
                    else -> m3Scheme.surfaceContainerHigh
                },
                divider = if (isDark) Color(0x1CFFFFFF) else Color(0x12000000),
                glassBorder = if (isDark) Color(0x2AFFFFFF) else Color(0xD8FFFFFF),
                glassHighlight = if (isDark) Color(0x55FFFFFF) else Color(0xF5FFFFFF),
                accent = when {
                    isCoui -> couiResolvedAccent
                    isMiuix -> when {
                        prefs.dynamicColor -> miuixScheme.primary
                        resolvedKeyColor != null -> resolvedKeyColor
                        else -> Color(0xFF3482FF)
                    }
                    else -> m3Scheme.primary
                },
                accentContainer = when {
                    isCoui -> couiResolvedAccent.copy(alpha = if (isDark) 0.22f else 0.12f)
                    isMiuix -> when {
                        prefs.dynamicColor -> miuixScheme.primaryContainer
                        resolvedKeyColor != null -> resolvedKeyColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                        isDark -> Color(0xFF162845)
                        else -> Color(0xFFE5F0FF)
                    }
                    else -> m3Scheme.primaryContainer
                },
                onAccentContainer = when {
                    isCoui -> couiResolvedAccent
                    isMiuix -> when {
                        prefs.dynamicColor -> miuixScheme.onPrimaryContainer
                        resolvedKeyColor != null -> resolvedKeyColor
                        isDark -> Color(0xFF8AB8FF)
                        else -> Color(0xFF0A4DA6)
                    }
                    else -> m3Scheme.onPrimaryContainer
                },
                accentSecondary = m3Scheme.tertiary,
                heroGreenBg = if (isDark) Color(0xFF0E2A1C) else Color(0xFFDDFCE4),
                heroGreenFg = if (isDark) Color(0xFF34D399) else Color(0xFF22C55E),
                emerald = if (isDark) Color(0xFF34D399) else Color(0xFF16A34A),
                amber = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                crimson = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
                textPrimary = when {
                    hasActiveWallpaper && prefs.wallpaperLightText -> Color(0xFFF8FAFC)
                    isCoui -> pageScheme.onSurface
                    isMiuix -> miuixScheme.onBackground
                    else -> m3Scheme.onBackground
                },
                textSecondary = when {
                    hasActiveWallpaper && prefs.wallpaperLightText -> Color(0xFFE2E8F0)
                    isCoui -> pageScheme.onSurfaceVariant
                    isMiuix -> miuixScheme.onSurfaceVariantSummary
                    else -> m3Scheme.onSurfaceVariant
                },
                textMuted = when {
                    hasActiveWallpaper && prefs.wallpaperLightText -> Color(0xFFCBD5E1)
                    isCoui -> pageScheme.onSurfaceVariant
                    isMiuix -> miuixScheme.onSurfaceVariantSummary
                    else -> m3Scheme.onSurfaceVariant
                }
            )

            CompositionLocalProvider(
                LocalColorMode provides colorModeInt,
                LocalEnableBlur provides prefs.blurEnabled,
                LocalEnableFloatingBottomBar provides prefs.floatingDock,
                LocalEnableFloatingBottomBarBlur provides prefs.liquidGlassEnabled,
                LocalContentColor provides bridgedPalette.textPrimary,
                LocalMiragePalette provides bridgedPalette,
                LocalPrismTilt provides prismTiltState,
                LocalAppLang provides resolveAppLang(prefs.language)
            ) {
                if (isCoui) {
                    val couiCapabilities = remember(context) { CouiCapabilities.from(context) }
                    val customCouiScheme = remember(m3Scheme, isDark, amoled) {
                        mirageCouiColorScheme(m3Scheme, m3Scheme, isDark, amoled)
                    }
                    ProvideCouiMenuBackdrop { windowSource ->
                        Box(
                            Modifier
                                .fillMaxSize()
                                .then(windowSource)
                                .background(bridgedPalette.canvas)
                        ) {
                            if (couiNativeScheme != null) {
                                CouiTheme(darkTheme = isDark) {
                                    CompositionLocalProvider(
                                        LocalCouiDarkTheme provides isDark,
                                        LocalCouiCapabilities provides couiCapabilities,
                                        LocalCouiContourGlowEnabled provides prefs.liquidGlassEnabled
                                    ) {
                                        content(isDark)
                                    }
                                }
                            } else {
                                CouiTheme(darkTheme = isDark, colorScheme = customCouiScheme) {
                                    CompositionLocalProvider(
                                        LocalCouiDarkTheme provides isDark,
                                        LocalCouiCapabilities provides couiCapabilities,
                                        LocalCouiContourGlowEnabled provides prefs.liquidGlassEnabled
                                    ) {
                                        content(isDark)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    content(isDark)
                }
            }
        }
    }
}
