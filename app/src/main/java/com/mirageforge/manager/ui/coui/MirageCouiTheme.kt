package com.mirageforge.manager.ui.coui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

val CouiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class CouiCapabilities(
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val windowBackdrop: Boolean = false,
    val opaqueCanvas: Boolean = true,
    val lowRamDevice: Boolean = false,
) {
    val runtimeShader: Boolean get() = sdkInt >= 33
    val floatingSurfaces: Boolean get() = sdkInt >= 34
    val blurSurfaces: Boolean get() = runtimeShader && opaqueCanvas
    val windowMaterial: Boolean get() = runtimeShader && windowBackdrop
    val contourGlow: Boolean get() = runtimeShader
    val conicProgress: Boolean get() = runtimeShader
    val nativeNavBar: Boolean get() = floatingSurfaces
    val fab: Boolean get() = floatingSurfaces
    val topBarButtons: Boolean get() = floatingSurfaces
    val topBarSearch: Boolean get() = floatingSurfaces
    val segmentedControl: Boolean get() = floatingSurfaces
    val chipTab: Boolean get() = floatingSurfaces
    val shadows: Boolean get() = floatingSurfaces

    companion object {
        fun from(context: Context, windowBackdrop: Boolean = true, opaqueCanvas: Boolean = true): CouiCapabilities =
            CouiCapabilities(
                windowBackdrop = windowBackdrop,
                opaqueCanvas = opaqueCanvas,
                lowRamDevice = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true,
            )
    }
}

val LocalCouiCapabilities = staticCompositionLocalOf { CouiCapabilities() }

fun mirageCardStep(scheme: ColorScheme, dark: Boolean, amoled: Boolean): Color = when {
    amoled -> Color.White.copy(alpha = 0.06f).compositeOver(scheme.background)
    dark -> scheme.surfaceContainerHigh
    else -> scheme.surfaceContainer
}

fun mirageCouiColorScheme(
    scheme: ColorScheme,
    accentScheme: ColorScheme = scheme,
    dark: Boolean,
    amoled: Boolean,
): CouiColorScheme = CouiColorScheme(
    accent = accentScheme.primary,
    onAccent = accentScheme.onPrimary,
    surface = scheme.surface,
    container = scheme.surfaceContainerHigh,
    onSurface = scheme.onSurface,
    onSurfaceVariant = scheme.onSurfaceVariant,
    outlineVariant = scheme.outlineVariant,
    accentOnSurface = accentScheme.primary,
    menuSurface = scheme.surfaceContainerHigh,
    checkboxAccent = accentScheme.primary,
    menuCheckboxAccent = accentScheme.primary,
    background = if (dark && amoled) Color.Black else scheme.background,
    card = mirageCardStep(scheme, dark, amoled),
    controlAccentOverride = accentScheme.primary,
)

fun nativeCouiColorScheme(dark: Boolean, amoled: Boolean): ColorScheme {
    val colors = if (dark) CouiPresets.Dark else CouiPresets.Light
    val inverse = if (dark) CouiPresets.Light else CouiPresets.Dark
    val card = colors.card.compositeOver(colors.background)
    val accentContainer = colors.accent.copy(alpha = 0.12f).compositeOver(card)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val errorColor = CouiDialogDefaults.colors(dark).destructive
    val scheme = base.withCouiSurfaces(dark, amoled).copy(
        primary = colors.accentOnSurface,
        onPrimary = colors.onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = colors.onSurface,
        inversePrimary = inverse.accentOnSurface,
        secondary = colors.onSurfaceVariant,
        onSecondary = colors.surface,
        tertiary = colors.accentOnSurface,
        onTertiary = colors.onAccent,
        tertiaryContainer = accentContainer,
        onTertiaryContainer = colors.onSurface,
        primaryFixed = accentContainer,
        primaryFixedDim = colors.accent,
        onPrimaryFixed = colors.onSurface,
        onPrimaryFixedVariant = colors.onSurfaceVariant,
        secondaryFixed = colors.container,
        secondaryFixedDim = card,
        onSecondaryFixed = colors.onSurface,
        onSecondaryFixedVariant = colors.onSurfaceVariant,
        tertiaryFixed = accentContainer,
        tertiaryFixedDim = colors.accent,
        onTertiaryFixed = colors.onSurface,
        onTertiaryFixedVariant = colors.onSurfaceVariant,
        error = errorColor,
        onError = Color.White,
        errorContainer = errorColor.copy(alpha = 0.12f).compositeOver(card),
        onErrorContainer = errorColor,
    )
    if (!dark || !amoled) return scheme
    return scheme.copy(
        background = Color.Black,
        onBackground = colors.onSurface,
        surface = colors.surface,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = card,
        surfaceContainer = card,
    )
}

private fun ColorScheme.withCouiSurfaces(dark: Boolean, amoled: Boolean): ColorScheme {
    val colors = if (dark) CouiPresets.Dark else CouiPresets.Light
    val inverse = if (dark) CouiPresets.Light else CouiPresets.Dark
    val card = colors.card.compositeOver(colors.background)
    val errorColor = CouiDialogDefaults.colors(dark).destructive
    return copy(
        secondaryContainer = colors.container,
        onSecondaryContainer = colors.onSurface,
        background = if (dark && amoled) Color.Black else colors.background,
        onBackground = colors.onSurface,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.container,
        onSurfaceVariant = colors.onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = inverse.surface,
        inverseOnSurface = inverse.onSurface,
        error = errorColor,
        onError = Color.White,
        errorContainer = errorColor.copy(alpha = 0.12f).compositeOver(card),
        onErrorContainer = errorColor,
        outline = colors.onSurfaceVariant,
        outlineVariant = colors.outlineVariant,
        surfaceDim = if (dark && amoled) Color.Black else colors.background,
        surfaceBright = card,
        surfaceContainerLowest = if (dark && amoled) Color.Black else colors.background,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = colors.surface,
        surfaceContainerHighest = colors.container,
    )
}
