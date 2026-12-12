package com.mirageforge.manager.ui.prism

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.theme.CouiTheme
import com.mirageforge.manager.ui.components.miragePressScale
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import kotlinx.coroutines.launch

/**
 * Prism 2.0 统一光学玻璃容器原语：
 * - 支持全宽卡片 (horizontalMargin = 16.dp) 与非对称 Bento 瓦片 (horizontalMargin = 0.dp)
 * - 自动联动壁纸不透明度 (wallpaperCardOpacity)、AGSL 棱镜色散切边与触点起源光场波纹
 * - 严格遵守同心圆角几何 (默认 28.dp) 与 COUI/Miuix/Material 三流派原生底色融合
 */
@Composable
fun PrismSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PrismTokens.OuterRadius,
    horizontalMargin: Dp = PrismTokens.ScreenHorizontalGutter,
    accentOverride: Color? = null,
    animateSize: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMiragePalette.current
    val tiltState = LocalPrismTilt.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val touchPos = remember { mutableStateOf(Offset.Zero) }
    val rippleAnim = remember { Animatable(0f) }

    val shape = RoundedCornerShape(cornerRadius)
    val baseBg = if (palette.isCoui) {
        val base = CouiPageDefaults.themeColors(CouiTheme.isDark).card
        if (palette.hasAnyWallpaper) base.copy(alpha = palette.wallpaperCardOpacity.coerceIn(0f, 1f)) else base
    } else {
        palette.cardBg
    }

    val rimStrength = when {
        !palette.liquidGlassEnabled -> 0f
        palette.hasAnyWallpaper -> 1.0f
        palette.isDark -> 0.55f
        else -> 0.25f
    }

    val touchCaptureMod = if (onClick != null && palette.prismShaderEnabled && palette.liquidGlassEnabled) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touchPos.value = down.position
                scope.launch {
                    rippleAnim.snapTo(0.02f)
                    rippleAnim.animateTo(1f, animationSpec = PrismTokens.RippleSpring)
                    rippleAnim.snapTo(0f)
                }
            }
        }
    } else {
        Modifier
    }

    val clickMod = if (onClick != null) {
        Modifier
            .miragePressScale(interactionSource, pressedScale = 0.975f)
            .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = interactionSource, list = true) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(if (horizontalMargin > 0.dp) Modifier.padding(horizontal = horizontalMargin) else Modifier)
            .clip(shape)
            .background(baseBg)
            .prismOpticalRim(
                cornerRadius = cornerRadius,
                accentColor = accentOverride ?: palette.accent,
                isDark = palette.isDark,
                shaderEnabled = palette.prismShaderEnabled,
                rimStrength = rimStrength,
                tiltState = tiltState,
                touchPosition = touchPos,
                touchProgress = rippleAnim.asState()
            )
            .then(touchCaptureMod)
            .then(clickMod)
            .then(
                if (animateSize) {
                    Modifier.animateContentSize(
                        spring(dampingRatio = palette.motionDamping, stiffness = palette.motionStiffness)
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

/**
 * 非对称 Bento 玻璃瓦片（无外侧水平留白，专用于 6:4 / 双栏空间网格）。
 */
@Composable
fun PrismBentoTile(
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    PrismSurface(
        modifier = modifier,
        cornerRadius = PrismTokens.OuterRadius,
        horizontalMargin = 0.dp,
        accentOverride = accentOverride,
        animateSize = false,
        onClick = onClick,
        content = content
    )
}

/**
 * 同心光学胶囊按钮（用于卡片内部快捷操作栏，严格服从壁纸透叠与触感反馈）。
 */
@Composable
fun PrismPillAction(
    label: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    accentOverride: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiragePalette.current
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val activeColor = accentOverride ?: palette.accent
    val bg = if (highlighted) {
        activeColor.copy(alpha = if (palette.isDark) 0.26f else 0.15f)
    } else {
        palette.textPrimary.copy(alpha = if (palette.isDark) 0.09f else 0.06f)
    }
    val fg = if (highlighted) activeColor else palette.textPrimary

    Row(
        modifier = modifier
            .miragePressScale(source, pressedScale = 0.95f)
            .clip(CircleShape)
            .background(bg)
            .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source) else Modifier)
            .clickable(
                interactionSource = source,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
