package com.mirageforge.manager.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.theme.CouiTheme
import com.itos.coui.slider.Slider as CouiSlider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.mirageforge.manager.domain.FlightStageSummary
import com.mirageforge.manager.ui.component.coui.CouiNextIcon
import com.mirageforge.manager.ui.component.coui.CouiPopupIcon
import com.mirageforge.manager.ui.component.coui.CouiSegmentedBar
import com.mirageforge.manager.ui.component.coui.CouiTopBarBackButton
import com.mirageforge.manager.ui.component.coui.rememberCouiMenuHeightModifier
import com.mirageforge.manager.ui.component.material.OffsetAnchoredExpressiveMenu
import com.mirageforge.manager.ui.component.material.trackPressPosition
import com.mirageforge.manager.ui.prism.LocalPrismTilt
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SliderState
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.itos.coui.button.CouiButtonStyle
import com.mirageforge.manager.ui.component.coui.MirageCouiActionButton
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BottomTabItem(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Clean Large Display Page Header adapting to COUI / Miuix / Material.
 */
@Composable
fun LargePageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = if (onBack != null) 12.dp else 20.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 10.dp
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (onBack != null) {
                    if (palette.isCoui) {
                        CouiTopBarBackButton(onClick = onBack)
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.textPrimary)
                        }
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

/**
 * Subtle ambient mesh backdrop ONLY when liquidGlassEnabled is on in Material mode.
 */
@Composable
fun MirageCanvasBackdrop(pageKey: String = "home") {
    val palette = LocalMiragePalette.current
    val tiltState = LocalPrismTilt.current
    val parallaxActive = palette.prismParallaxEnabled && palette.liquidGlassEnabled
    val resolvedPath = palette.activeWallpaperFor(pageKey)
    if (palette.wallpaperEnabled && resolvedPath.isNotBlank()) {
        val wpBitmap by produceState<ImageBitmap?>(initialValue = null, resolvedPath) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(resolvedPath)
                    if (!file.exists()) return@runCatching null
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    val maxDim = maxOf(opts.outWidth, opts.outHeight)
                    val sample = if (maxDim > 2160) (maxDim / 1080).coerceAtLeast(1) else 1
                    BitmapFactory.decodeFile(
                        file.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )?.asImageBitmap()
                }.getOrNull()
            }
        }
        val bitmap = wpBitmap
        if (bitmap != null) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = palette.wallpaperOpacity.coerceIn(0.15f, 1f),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (parallaxActive) {
                                val t = tiltState.value
                                scaleX = 1.07f
                                scaleY = 1.07f
                                translationX = -t.x * 16.dp.toPx()
                                translationY = -t.y * 16.dp.toPx()
                            }
                        }
                        .then(
                            if (palette.wallpaperBlur > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(palette.wallpaperBlur.dp)
                            } else {
                                Modifier
                            }
                        )
                )
                if (palette.wallpaperDim > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = palette.wallpaperDim.coerceIn(0f, 0.9f)))
                    )
                }
            }
            return
        }
    }
    if (!palette.liquidGlassEnabled || palette.isMiuix || palette.isCoui) {
        Box(modifier = Modifier.fillMaxSize().background(palette.canvas))
        return
    }
    val blurMod = if (palette.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(28.dp)
    } else {
        Modifier
    }
    Canvas(modifier = Modifier.fillMaxSize().then(blurMod)) {
        drawRect(color = palette.canvas)
        val alpha = if (palette.isDark) 0.14f else 0.10f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(palette.accent.copy(alpha = alpha), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.15f, size.height * 0.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(palette.accentSecondary.copy(alpha = alpha * 0.8f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.45f),
                radius = size.width * 0.60f
            ),
            radius = size.width * 0.60f,
            center = Offset(size.width * 0.88f, size.height * 0.45f)
        )
    }
}


fun Modifier.miragePressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "miragePressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun GroupCategoryLabel(text: String) {
    val palette = LocalMiragePalette.current
    Text(
        text = text,
        style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.GroupTitle) else MaterialTheme.typography.labelMedium,
        color = when {
            palette.isCoui -> CouiTheme.colorScheme.onSurfaceVariant
            palette.isMiuix -> palette.textMuted
            else -> palette.accent
        },
        modifier = Modifier.padding(
            start = if (palette.isCoui) 24.dp else 20.dp,
            top = 12.dp,
            bottom = 6.dp
        )
    )
}

/**
 * Three-style Card Container:
 * - COUI: FinaSU CouiPageDefaults.shape squircle card on COUI canvas
 * - Miuix: clean 18dp solid card
 * - Material 3 Expressive: 24dp card with optional liquid glass rim
 */
@Composable
fun MirageGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMiragePalette.current
    val shape = when {
        palette.isCoui -> CouiPageDefaults.shape
        palette.isMiuix -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(24.dp)
    }
    val bgColor = if (palette.isCoui) {
        val base = CouiPageDefaults.themeColors(CouiTheme.isDark).card
        if (palette.hasAnyWallpaper) {
            base.copy(alpha = palette.wallpaperCardOpacity.coerceIn(0f, 1f))
        } else {
            base
        }
    } else {
        palette.cardBg
    }
    val borderMod = when {
        palette.hasAnyWallpaper && palette.liquidGlassEnabled -> {
            val rimTop = if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.45f)
            val rimMid = Color.Transparent
            val rimBot = palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
            Modifier.border(
                width = 0.75.dp,
                brush = Brush.linearGradient(listOf(rimTop, rimMid, rimBot)),
                shape = shape
            )
        }
        !palette.isMiuix && !palette.isCoui && palette.liquidGlassEnabled -> {
            Modifier.border(
                1.dp,
                Brush.verticalGradient(listOf(palette.glassHighlight, palette.glassBorder)),
                shape
            )
        }
        else -> Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .animateContentSize(spring(dampingRatio = palette.motionDamping, stiffness = palette.motionStiffness)),
        content = content
    )
}

/**
 * Reusable Prismatic Bento Card for asymmetric dashboard grids (no outer horizontal margin).
 */
@Composable
fun MirageBentoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMiragePalette.current
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val shape = when {
        palette.isCoui -> CouiPageDefaults.shape
        palette.isMiuix -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(24.dp)
    }
    val bgColor = if (palette.isCoui) {
        val base = CouiPageDefaults.themeColors(CouiTheme.isDark).card
        if (palette.hasAnyWallpaper) base.copy(alpha = palette.wallpaperCardOpacity.coerceIn(0f, 1f)) else base
    } else {
        palette.cardBg
    }
    val borderMod = when {
        palette.hasAnyWallpaper && palette.liquidGlassEnabled -> {
            val rimTop = if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.45f)
            val rimBot = palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
            Modifier.border(0.75.dp, Brush.linearGradient(listOf(rimTop, Color.Transparent, rimBot)), shape)
        }
        !palette.isMiuix && !palette.isCoui && palette.liquidGlassEnabled -> {
            Modifier.border(1.dp, Brush.verticalGradient(listOf(palette.glassHighlight, palette.glassBorder)), shape)
        }
        else -> Modifier
    }
    val clickMod = if (onClick != null) {
        Modifier
            .miragePressScale(source, pressedScale = 0.97f)
            .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source, list = true) else Modifier)
            .clickable(
                interactionSource = source,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    } else Modifier

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .then(clickMod),
        content = content
    )
}

/**
 * Three-style Switch:
 * - COUI: FinaSU CouiSwitch with CouiSwitchDefaults & drag-toggle
 * - Miuix: vibrant HyperOS pill switch
 * - Material 3: official M3 Switch with checkmark icon
 */
@Composable
fun AdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMiragePalette.current
    val haptics = LocalHapticFeedback.current

    when {
        palette.isCoui -> {
            val scheme = CouiTheme.colorScheme
            val switchColors = CouiSwitchDefaults.colors(scheme.controlAccent, CouiTheme.isDark)
            CouiSwitch(
                checked = checked,
                onCheckedChange = {
                    if (palette.hapticEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    }
                    onCheckedChange(it)
                },
                onDragCheckedChange = onCheckedChange,
                colors = switchColors,
            )
        }
        palette.isMiuix -> {
            val trackColor by animateColorAsState(
                targetValue = if (checked) palette.accent else if (palette.isDark) Color(0xFF39393D) else Color(0xFFE0E0E5),
                animationSpec = tween(200),
                label = "miuixTrack"
            )
            val thumbOffset by animateDpAsState(
                targetValue = if (checked) 22.dp else 3.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                label = "miuixThumb"
            )
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .height(29.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (palette.hapticEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onCheckedChange(!checked)
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(23.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
        else -> {
            Switch(
                checked = checked,
                onCheckedChange = {
                    if (palette.hapticEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onCheckedChange(it)
                },
                thumbContent = if (checked) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else null
            )
        }
    }
}

@Composable
fun PreferenceRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailingText: String? = null,
    isDropdown: Boolean = false,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalMiragePalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val feedbackMod = if (palette.isCoui && onClick != null) {
        Modifier.couiButtonFeedback(interactionSource = interactionSource, list = true)
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(feedbackMod)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null && !palette.isMiuix) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.ItemTitle) else MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.ItemSummary) else MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.ItemValue) else MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
        }
        when {
            isDropdown && palette.isCoui -> {
                Spacer(modifier = Modifier.width(4.dp))
                CouiPopupIcon()
            }
            isDropdown && palette.isMiuix -> {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.UnfoldMore,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            showChevron && palette.isCoui -> {
                Spacer(modifier = Modifier.width(4.dp))
                CouiNextIcon()
            }
            showChevron -> {
                Spacer(modifier = Modifier.width(4.dp))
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

/**
 * Anchored Dropdown Preference Row:
 * - COUI: FinaSU CouiMenu with couiMenuAnchor & CouiPopupIcon
 * - Miuix / Material: OffsetAnchoredExpressiveMenu
 */
@Composable
fun AdaptiveDropdownRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val palette = LocalMiragePalette.current
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    val selectedIndex = options.indexOfFirst { it.first == selectedKey }.coerceAtLeast(0)
    val selectedLabel = options.getOrNull(selectedIndex)?.second.orEmpty()

    if (palette.isCoui) {
        val anchor = rememberCouiMenuAnchor()
        Box(modifier = Modifier.couiMenuAnchor(anchor)) {
            PreferenceRow(
                title = title,
                subtitle = subtitle,
                icon = icon,
                trailingText = selectedLabel,
                isDropdown = true,
                showChevron = false,
                onClick = {
                    if (palette.hapticEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    }
                    if (options.isNotEmpty()) anchor.open { expanded = true }
                }
            )
            CouiMenu(
                anchor = anchor,
                modifier = Modifier.widthIn(min = 192.dp).then(rememberCouiMenuHeightModifier()),
                expanded = expanded,
                onDismissRequest = { expanded = false },
                items = options.mapIndexed { index, (_, label) ->
                    CouiMenuItem(
                        value = index,
                        text = label,
                        selected = index == selectedIndex,
                        icon = if (index == selectedIndex) Icons.Filled.Check else null,
                    )
                },
                onItemClick = { item ->
                    options.getOrNull(item.value)?.let { (key, _) ->
                        if (palette.hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        }
                        onSelect(key)
                    }
                    expanded = false
                },
            )
        }
        return
    }

    var anchorOffset by remember { mutableStateOf(IntOffset.Zero) }
    Box(modifier = Modifier.trackPressPosition { anchorOffset = it.round() }) {
        PreferenceRow(
            title = title,
            subtitle = subtitle,
            icon = icon,
            trailingText = selectedLabel,
            isDropdown = true,
            showChevron = !palette.isMiuix,
            onClick = {
                if (palette.hapticEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                }
                expanded = true
            }
        )
        OffsetAnchoredExpressiveMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchorOffset = anchorOffset
        ) {
            options.forEachIndexed { index, (key, label) ->
                SelectableDropdownMenuItem(
                    text = { Text(label) },
                    selected = key == selectedKey,
                    onClick = {
                        if (palette.hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        }
                        onSelect(key)
                        expanded = false
                    },
                    shapes = MenuDefaults.itemShape(index = index, count = options.size),
                    selectedLeadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(MenuDefaults.LeadingIconSize)
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun PreferenceSwitchRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMiragePalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val feedbackMod = if (palette.isCoui) {
        Modifier.couiButtonFeedback(interactionSource = interactionSource, list = true)
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(feedbackMod)
            .clickable(
                interactionSource = interactionSource,
                indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null && !palette.isMiuix) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
        }
        AdaptiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun GroupDivider() {
    val palette = LocalMiragePalette.current
    if (palette.isCoui) {
        CouiDivider(startIndent = 18.dp)
    } else {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 18.dp),
            thickness = 0.6.dp,
            color = palette.divider
        )
    }
}

@Composable
fun DualStyleHeroStatusCard(
    active: Boolean,
    title: String,
    subtitle: String,
    badgeText: String,
    onClick: () -> Unit
) {
    val palette = LocalMiragePalette.current
    if (palette.isMiuix || palette.isCoui) {
        val hasWallpaper = palette.hasAnyWallpaper
        val baseBg = if (active) palette.heroGreenBg else palette.amber.copy(alpha = 0.16f)
        val bg = if (hasWallpaper) {
            baseBg.copy(alpha = (baseBg.alpha * palette.wallpaperCardOpacity).coerceIn(0f, 0.90f))
        } else {
            baseBg
        }
        val fg = if (active) palette.heroGreenFg else palette.amber
        val shape = if (palette.isCoui) CouiPageDefaults.shape else RoundedCornerShape(20.dp)
        val source = remember { MutableInteractionSource() }
        val motion = rememberCouiTouchMotion(palette.isCoui)
        val press = rememberCouiPressMotion()
        val motionMod = if (palette.isCoui) {
            Modifier
                .graphicsLayer {
                    scaleX = motion.scaleX.value + press.scale.value - 1f
                    scaleY = motion.scaleY.value + press.scale.value - 1f
                    translationX = motion.translationX.value
                    translationY = motion.translationY.value
                }
                .couiTouchMotion(motion, true)
                .couiPressMotion(press, true)
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .then(motionMod)
                .clip(shape)
                .background(bg)
                .then(if (palette.isCoui) Modifier.couiButtonFeedback(interactionSource = source) else Modifier)
                .clickable(
                    interactionSource = source,
                    indication = if (palette.isCoui) null else androidx.compose.foundation.LocalIndication.current,
                    onClick = onClick
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (hasWallpaper) fg.copy(alpha = 0.90f) else fg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (palette.isDark) Color(0xFF101318) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2
                    )
                    if (badgeText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = fg
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (active) palette.accentContainer else palette.amber.copy(alpha = 0.16f))
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (active) palette.onAccentContainer else palette.amber),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.cardBg,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun DualStyleBottomBar(
    tabs: List<BottomTabItem>,
    selectedIndex: Int,
    floatingPill: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiragePalette.current
    val haptics = LocalHapticFeedback.current

    if (palette.isMiuix || floatingPill) {
        val pillShape = RoundedCornerShape(36.dp)
        val bgColor = if (palette.isDark) {
            Color(if (palette.liquidGlassEnabled) 0xD81D1D22 else 0xF51C1C1E)
        } else {
            Color(if (palette.liquidGlassEnabled) 0xEBFFFFFF else 0xFAFFFFFF)
        }
        val borderBrush = Brush.verticalGradient(
            if (palette.isDark) {
                listOf(Color(0x45FFFFFF), Color(0x14FFFFFF))
            } else {
                listOf(Color(0xFFFFFFFF), Color(0x18000000))
            }
        )

        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = pillShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.14f)
                    )
                    .clip(pillShape)
                    .background(bgColor)
                    .border(1.dp, borderBrush, pillShape)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val count = tabs.size.coerceAtLeast(1)
                    val slotW = maxWidth / count
                    val offsetX by animateDpAsState(
                        targetValue = slotW * selectedIndex,
                        animationSpec = spring(dampingRatio = palette.motionDamping, stiffness = palette.motionStiffness),
                        label = "pillGlide"
                    )

                    Box(
                        modifier = Modifier
                            .offset(x = offsetX)
                            .width(slotW)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                if (palette.isDark) Color(0x28FFFFFF) else Color(0xFFEAECEF)
                            )
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = idx == selectedIndex
                            val scale by animateFloatAsState(
                                targetValue = if (selected) 1.05f else 0.96f,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
                                label = "sc_$idx"
                            )
                            val tint by animateColorAsState(
                                targetValue = if (selected) palette.accent else palette.textPrimary,
                                animationSpec = tween(180),
                                label = "tn_$idx"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(30.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (!selected) {
                                            if (palette.hapticEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onSelect(idx)
                                        }
                                    }
                                    .graphicsLayer { scaleX = scale; scaleY = scale },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (tab.badgeCount > 0) {
                                            Badge(
                                                containerColor = if (idx == 2) palette.crimson else palette.accent,
                                                contentColor = Color.White
                                            ) {
                                                Text(tab.badgeCount.toString(), fontSize = 9.sp)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.accent else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        NavigationBar(
            modifier = modifier,
            containerColor = palette.cardBg,
            tonalElevation = 2.dp
        ) {
            tabs.forEachIndexed { idx, tab ->
                val selected = idx == selectedIndex
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            if (palette.hapticEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(idx)
                        }
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (tab.badgeCount > 0) {
                                    Badge(
                                        containerColor = if (idx == 2) palette.crimson else palette.accent,
                                        contentColor = Color.White
                                    ) {
                                        Text(tab.badgeCount.toString(), fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(tab.icon, contentDescription = tab.label)
                        }
                    },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = palette.onAccentContainer,
                        selectedTextColor = palette.textPrimary,
                        indicatorColor = palette.accentContainer,
                        unselectedIconColor = palette.textSecondary,
                        unselectedTextColor = palette.textSecondary
                    )
                )
            }
        }
    }
}

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMiragePalette.current
    val shape = when {
        palette.isCoui -> CouiPageDefaults.shape
        palette.isMiuix -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(22.dp)
    }
    val defaultBg = if (palette.isCoui) {
        val base = CouiPageDefaults.themeColors(CouiTheme.isDark).card
        if (palette.hasAnyWallpaper) {
            base.copy(alpha = palette.wallpaperCardOpacity.coerceIn(0f, 1f))
        } else base
    } else palette.cardBg
    val borderMod = if (borderColor != null) {
        Modifier.border(1.dp, borderColor, shape)
    } else if (!palette.isMiuix && !palette.isCoui && palette.liquidGlassEnabled) {
        Modifier.border(1.dp, Brush.verticalGradient(listOf(palette.glassHighlight, palette.glassBorder)), shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor ?: defaultBg)
            .then(borderMod)
            .animateContentSize(spring(dampingRatio = palette.motionDamping, stiffness = palette.motionStiffness))
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun LiquidPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalMiragePalette.current
    if (palette.isCoui) {
        MirageCouiActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            style = CouiButtonStyle.Primary,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val fg = LocalContentColor.current
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(text, color = fg, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    val haptic = LocalHapticFeedback.current
    val shape = if (palette.isMiuix) RoundedCornerShape(14.dp) else RoundedCornerShape(18.dp)
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .miragePressScale(source, enabled)
            .clip(shape)
            .background(if (enabled) palette.accent else palette.textMuted.copy(alpha = 0.4f))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                onClick = {
                    if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MirageSecondaryButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalMiragePalette.current
    if (palette.isCoui) {
        MirageCouiActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            style = CouiButtonStyle.Secondary,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) {
            val fg = LocalContentColor.current
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(text, color = fg, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        val haptic = LocalHapticFeedback.current
        val source = remember { MutableInteractionSource() }
        OutlinedButton(
            onClick = {
                if (palette.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            modifier = modifier.miragePressScale(source, enabled),
            enabled = enabled,
            interactionSource = source,
            shape = RoundedCornerShape(if (palette.isMiuix) 12.dp else 18.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun MirageSliderRow(
    title: String,
    subtitle: String? = null,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent
            )
        }
        val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
        if (palette.isCoui) {
            CouiSlider(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                value = clamped,
                onValueChange = onValueChange,
                valueRange = valueRange,
                dark = CouiTheme.isDark,
            )
        } else {
            val sliderState = remember(valueRange) {
                SliderState(value = clamped, trackRange = valueRange)
            }
            LaunchedEffect(clamped) {
                if (kotlin.math.abs(sliderState.value - clamped) > 0.0001f) {
                    sliderState.value = clamped
                }
            }
            Slider(
                state = sliderState,
                onValueChange = { next ->
                    sliderState.value = next
                    onValueChange(next)
                },
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent
                )
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
    pulsing: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(label, color = color, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SectionHeader(
    tag: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalMiragePalette.current
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (trailing != null) trailing()
    }
}

@Composable
fun PipelineSixCellBar(stages: List<FlightStageSummary>, modifier: Modifier = Modifier) {
    val palette = LocalMiragePalette.current
    val displayStages = if (stages.isNotEmpty()) stages.take(6) else listOf(
        FlightStageSummary(phase = "1", label = "配置", status = "pending"),
        FlightStageSummary(phase = "2", label = "属性", status = "pending"),
        FlightStageSummary(phase = "3", label = "VFS", status = "pending"),
        FlightStageSummary(phase = "4", label = "GPU", status = "pending"),
        FlightStageSummary(phase = "5", label = "Java", status = "pending"),
        FlightStageSummary(phase = "6", label = "收敛", status = "pending")
    )

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        displayStages.forEach { st ->
            val color = when (st.status.lowercase()) {
                "ok", "pass" -> palette.emerald
                "warn", "degraded" -> palette.amber
                "err", "fail", "error" -> palette.crimson
                "info" -> palette.accent
                else -> palette.textMuted
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.13f))
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = st.label.ifBlank { st.phase }.take(5),
                    color = color,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SegmentedOptionRow(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiragePalette.current
    val selectedIndex = options.indexOfFirst { it.first == selectedKey }.coerceAtLeast(0)

    if (palette.isCoui && options.isNotEmpty()) {
        CouiSegmentedBar(
            labels = options.map { it.second },
            selectedIndex = selectedIndex,
            onSelected = { idx ->
                options.getOrNull(idx)?.let { onSelect(it.first) }
            },
            modifier = modifier.fillMaxWidth(),
            dark = palette.isDark,
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardElevated)
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val slotW = maxWidth / count
        val offset by animateDpAsState(
            targetValue = slotW * selectedIndex,
            animationSpec = spring(dampingRatio = palette.motionDamping, stiffness = palette.motionStiffness),
            label = "segOff"
        )
        Box(
            modifier = Modifier
                .offset(x = offset)
                .width(slotW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(9.dp))
                .background(palette.cardBg)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { (key, label) ->
                val selected = key == selectedKey
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelect(key) }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) palette.accent else palette.textSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
