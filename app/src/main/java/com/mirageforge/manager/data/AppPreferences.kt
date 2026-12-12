package com.mirageforge.manager.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UiPreferences(
    val uiStyle: String = "coui",            // "coui" | "miuix" | "material"
    val themeMode: String = "auto",          // "auto" | "light" | "dark"
    val amoledPureBlack: Boolean = false,
    val dynamicColor: Boolean = false,        // Android 12+ Material You / Monet dynamic color
    val paletteStyle: String = "tonal_spot", // "tonal_spot" | "vibrant" | "expressive" | "neutral" | "monochrome" | "fidelity" | "content" | "rainbow" | "fruitsalad"
    val colorSpec: String = "2025",          // "2025" | "2021"
    val colorContrast: String = "standard",  // "standard" (0.0) | "medium" (0.5) | "high" (1.0)
    val accentColor: String = "blue",        // Named preset | "wallpaper" | "custom"
    val customHue: Float = 217f,
    val customSaturation: Float = 0.85f,
    val customLightness: Float = 0.56f,
    val liquidGlassEnabled: Boolean = true,  // Independent optical glass / COUI contour glow effect layer
    val prismShaderEnabled: Boolean = true,  // Android 13+ AGSL prism chromatic rim & touch light ripple
    val prismParallaxEnabled: Boolean = true,// 30Hz gyroscope micro-parallax for wallpaper & glass rim
    val glassOpacity: Float = 0.72f,
    val blurEnabled: Boolean = true,
    val floatingDock: Boolean = true,        // Floating frosted pill dock vs classic docked bar
    val wallpaperEnabled: Boolean = false,
    val wallpaperPath: String = "",
    val multiWallpaperEnabled: Boolean = false,
    val wallpaperHomePath: String = "",
    val wallpaperAppsPath: String = "",
    val wallpaperTemplatesPath: String = "",
    val wallpaperSettingsPath: String = "",
    val wallpaperAutoColor: Boolean = false,
    val wallpaperBlur: Float = 4f,
    val wallpaperDim: Float = 0.22f,
    val wallpaperCardOpacity: Float = 0.22f,
    val wallpaperOpacity: Float = 1.0f,
    val wallpaperDualDim: Boolean = false,
    val wallpaperDayDim: Float = 0.18f,
    val wallpaperNightDim: Float = 0.36f,
    val wallpaperLightText: Boolean = false,
    val customFontPath: String = "",
    val statsLayout: String = "studio",      // "studio" (Mirage original) | "list" (FinaSU) | "grid" (cockpit)
    val showSystemMonitor: Boolean = true,
    val hideHeroBadge: Boolean = false,
    val hideOverviewSensitive: Boolean = false,
    val motionPreset: String = "smooth",     // "jelly" | "smooth" | "snappy" | "reduced"
    val hapticEnabled: Boolean = true,
    val language: String = "auto",           // "auto" | "zh-CN" | "zh-TW" | "en-US"
    val defaultPropMode: String = "cow",
    val defaultMountNs: Boolean = false,
    val autoRestartOnSave: Boolean = false,
    val customHubUrl: String = ""
) {
    fun hasAnyWallpaper(): Boolean =
        wallpaperPath.isNotBlank() ||
            (multiWallpaperEnabled && (
                wallpaperHomePath.isNotBlank() ||
                    wallpaperAppsPath.isNotBlank() ||
                    wallpaperTemplatesPath.isNotBlank() ||
                    wallpaperSettingsPath.isNotBlank()
                ))
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("mirage_manager_prefs_v3", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<UiPreferences> = _state.asStateFlow()

    private fun read(): UiPreferences = UiPreferences(
        uiStyle = prefs.getString("ui_style", "coui") ?: "coui",
        themeMode = prefs.getString("theme_mode", "auto") ?: "auto",
        amoledPureBlack = prefs.getBoolean("amoled_pure_black", false),
        dynamicColor = prefs.getBoolean("dynamic_color", false),
        paletteStyle = prefs.getString("palette_style", "tonal_spot") ?: "tonal_spot",
        colorSpec = prefs.getString("color_spec", "2025") ?: "2025",
        colorContrast = prefs.getString("color_contrast", "standard") ?: "standard",
        accentColor = prefs.getString("accent_color", "blue") ?: "blue",
        customHue = prefs.getFloat("custom_hue", 217f).coerceIn(0f, 360f),
        customSaturation = prefs.getFloat("custom_sat", 0.85f).coerceIn(0.2f, 1.0f),
        customLightness = prefs.getFloat("custom_light", 0.56f).coerceIn(0.35f, 0.75f),
        liquidGlassEnabled = prefs.getBoolean("liquid_glass_enabled", true),
        prismShaderEnabled = prefs.getBoolean("prism_shader_enabled", true),
        prismParallaxEnabled = prefs.getBoolean("prism_parallax_enabled", true),
        glassOpacity = prefs.getFloat("glass_opacity", 0.72f).coerceIn(0.45f, 0.98f),
        blurEnabled = prefs.getBoolean("blur_enabled", true),
        floatingDock = prefs.getBoolean("floating_dock", true),
        wallpaperEnabled = prefs.getBoolean("wallpaper_enabled", false),
        wallpaperPath = prefs.getString("wallpaper_path", "") ?: "",
        multiWallpaperEnabled = prefs.getBoolean("multi_wallpaper_enabled", false),
        wallpaperHomePath = prefs.getString("wallpaper_home_path", "") ?: "",
        wallpaperAppsPath = prefs.getString("wallpaper_apps_path", "") ?: "",
        wallpaperTemplatesPath = prefs.getString("wallpaper_templates_path", "") ?: "",
        wallpaperSettingsPath = prefs.getString("wallpaper_settings_path", "") ?: "",
        wallpaperAutoColor = prefs.getBoolean("wallpaper_auto_color", false),
        wallpaperBlur = prefs.getFloat("wallpaper_blur", 4f).coerceIn(0f, 40f),
        wallpaperDim = prefs.getFloat("wallpaper_dim", 0.22f).coerceIn(0f, 0.85f),
        wallpaperCardOpacity = prefs.getFloat("wallpaper_card_opacity", 0.22f).coerceIn(0.0f, 1.0f),
        wallpaperOpacity = prefs.getFloat("wallpaper_opacity", 1.0f).coerceIn(0.15f, 1.0f),
        wallpaperDualDim = prefs.getBoolean("wallpaper_dual_dim", false),
        wallpaperDayDim = prefs.getFloat("wallpaper_day_dim", 0.18f).coerceIn(0f, 0.85f),
        wallpaperNightDim = prefs.getFloat("wallpaper_night_dim", 0.36f).coerceIn(0f, 0.85f),
        wallpaperLightText = prefs.getBoolean("wallpaper_light_text", false),
        customFontPath = prefs.getString("custom_font_path", "") ?: "",
        statsLayout = prefs.getString("stats_layout", "studio") ?: "studio",
        showSystemMonitor = prefs.getBoolean("show_system_monitor", true),
        hideHeroBadge = prefs.getBoolean("hide_hero_badge", false),
        hideOverviewSensitive = prefs.getBoolean("hide_overview_sensitive", false),
        motionPreset = prefs.getString("motion_preset", "smooth") ?: "smooth",
        hapticEnabled = prefs.getBoolean("haptic_enabled", true),
        language = prefs.getString("language", "auto") ?: "auto",
        defaultPropMode = prefs.getString("default_prop_mode", "cow") ?: "cow",
        defaultMountNs = prefs.getBoolean("default_mount_ns", false),
        autoRestartOnSave = prefs.getBoolean("auto_restart_on_save", false),
        customHubUrl = prefs.getString("custom_hub_url", "") ?: ""
    )

    fun update(transform: (UiPreferences) -> UiPreferences) {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit()
            .putString("ui_style", next.uiStyle)
            .putString("theme_mode", next.themeMode)
            .putBoolean("amoled_pure_black", next.amoledPureBlack)
            .putBoolean("dynamic_color", next.dynamicColor)
            .putString("palette_style", next.paletteStyle)
            .putString("color_spec", next.colorSpec)
            .putString("color_contrast", next.colorContrast)
            .putString("accent_color", next.accentColor)
            .putFloat("custom_hue", next.customHue)
            .putFloat("custom_sat", next.customSaturation)
            .putFloat("custom_light", next.customLightness)
            .putBoolean("liquid_glass_enabled", next.liquidGlassEnabled)
            .putBoolean("prism_shader_enabled", next.prismShaderEnabled)
            .putBoolean("prism_parallax_enabled", next.prismParallaxEnabled)
            .putFloat("glass_opacity", next.glassOpacity)
            .putBoolean("blur_enabled", next.blurEnabled)
            .putBoolean("floating_dock", next.floatingDock)
            .putBoolean("wallpaper_enabled", next.wallpaperEnabled)
            .putString("wallpaper_path", next.wallpaperPath)
            .putBoolean("multi_wallpaper_enabled", next.multiWallpaperEnabled)
            .putString("wallpaper_home_path", next.wallpaperHomePath)
            .putString("wallpaper_apps_path", next.wallpaperAppsPath)
            .putString("wallpaper_templates_path", next.wallpaperTemplatesPath)
            .putString("wallpaper_settings_path", next.wallpaperSettingsPath)
            .putBoolean("wallpaper_auto_color", next.wallpaperAutoColor)
            .putFloat("wallpaper_blur", next.wallpaperBlur)
            .putFloat("wallpaper_dim", next.wallpaperDim)
            .putFloat("wallpaper_card_opacity", next.wallpaperCardOpacity)
            .putFloat("wallpaper_opacity", next.wallpaperOpacity)
            .putBoolean("wallpaper_dual_dim", next.wallpaperDualDim)
            .putFloat("wallpaper_day_dim", next.wallpaperDayDim)
            .putFloat("wallpaper_night_dim", next.wallpaperNightDim)
            .putBoolean("wallpaper_light_text", next.wallpaperLightText)
            .putString("custom_font_path", next.customFontPath)
            .putString("stats_layout", next.statsLayout)
            .putBoolean("show_system_monitor", next.showSystemMonitor)
            .putBoolean("hide_hero_badge", next.hideHeroBadge)
            .putBoolean("hide_overview_sensitive", next.hideOverviewSensitive)
            .putString("motion_preset", next.motionPreset)
            .putBoolean("haptic_enabled", next.hapticEnabled)
            .putString("language", next.language)
            .putString("default_prop_mode", next.defaultPropMode)
            .putBoolean("default_mount_ns", next.defaultMountNs)
            .putBoolean("auto_restart_on_save", next.autoRestartOnSave)
            .putString("custom_hub_url", next.customHubUrl)
            .apply()
    }
}
