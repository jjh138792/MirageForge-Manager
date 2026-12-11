package com.mirageforge.manager.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UiPreferences(
    val uiStyle: String = "coui",            // "coui" | "miuix" | "material"
    val themeMode: String = "auto",          // "auto" | "light" | "dark"
    val amoledPureBlack: Boolean = false,
    val dynamicColor: Boolean = false,        // Android 12+ Material You wallpaper extraction
    val paletteStyle: String = "tonal_spot", // "tonal_spot" | "vibrant" | "expressive" | "neutral" | "monochrome"
    val colorSpec: String = "2025",          // "2025" | "2021"
    val accentColor: String = "blue",        // "blue" | "violet" | "cyan" | "emerald" | "rose" | "amber" | "sakura" | "indigo" | "custom"
    val customHue: Float = 217f,
    val customSaturation: Float = 0.85f,
    val customLightness: Float = 0.56f,
    val liquidGlassEnabled: Boolean = true,  // Independent optical glass effect layer
    val glassOpacity: Float = 0.72f,
    val blurEnabled: Boolean = true,
    val floatingDock: Boolean = true,        // Floating frosted pill dock vs classic docked bar
    val motionPreset: String = "smooth",     // "jelly" | "smooth" | "snappy" | "reduced"
    val hapticEnabled: Boolean = true,
    val language: String = "auto",           // "auto" | "zh-CN" | "zh-TW" | "en-US"
    val defaultPropMode: String = "cow",
    val defaultMountNs: Boolean = false,
    val autoRestartOnSave: Boolean = false,
    val customHubUrl: String = ""
)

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
        accentColor = prefs.getString("accent_color", "blue") ?: "blue",
        customHue = prefs.getFloat("custom_hue", 217f).coerceIn(0f, 360f),
        customSaturation = prefs.getFloat("custom_sat", 0.85f).coerceIn(0.2f, 1.0f),
        customLightness = prefs.getFloat("custom_light", 0.56f).coerceIn(0.35f, 0.75f),
        liquidGlassEnabled = prefs.getBoolean("liquid_glass_enabled", true),
        glassOpacity = prefs.getFloat("glass_opacity", 0.72f).coerceIn(0.45f, 0.98f),
        blurEnabled = prefs.getBoolean("blur_enabled", true),
        floatingDock = prefs.getBoolean("floating_dock", true),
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
            .putString("accent_color", next.accentColor)
            .putFloat("custom_hue", next.customHue)
            .putFloat("custom_sat", next.customSaturation)
            .putFloat("custom_light", next.customLightness)
            .putBoolean("liquid_glass_enabled", next.liquidGlassEnabled)
            .putFloat("glass_opacity", next.glassOpacity)
            .putBoolean("blur_enabled", next.blurEnabled)
            .putBoolean("floating_dock", next.floatingDock)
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
