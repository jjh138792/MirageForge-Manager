package com.mirageforge.manager.ui.component.coui

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.CouiContour
import com.itos.coui.effect.CouiContourStyle
import com.itos.coui.floatingactionbutton.CouiFabDefaults
import com.itos.coui.floatingactionbutton.Fab
import com.itos.coui.shape.CouiShape
import com.itos.coui.R as CouiR
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiFloatingSurface
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiFloatingSurface
import com.itos.coui.effect.couiNavigationFeedback
import com.itos.coui.effect.rememberCouiSpotlight
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.segmentbutton.CouiSegmentedControlDefaults
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.topappbar.TopAppBarButton
import com.mirageforge.manager.R
import com.mirageforge.manager.ui.components.BottomTabItem
import com.mirageforge.manager.ui.coui.LocalCouiCapabilities
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign

private val BarHeight = 52.dp
private val ItemHeight = 52.dp
private val ItemSpacing = 8.dp
private val BarHorizontalPadding = 8.dp
private val BarHorizontalMargin = 16.dp
private val CouiMenuWindowVerticalMargin = 96.dp

@Composable
fun rememberCouiMenuHeightModifier(): Modifier {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val density = LocalDensity.current
    return remember(windowHeight, density) {
        if (windowHeight <= 0) {
            Modifier
        } else {
            Modifier.heightIn(
                max = with(density) {
                    (windowHeight - CouiMenuWindowVerticalMargin.roundToPx())
                        .coerceAtLeast(0)
                        .toDp()
                },
            )
        }
    }
}

@Composable
fun CouiNextIcon(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(R.drawable.manager_coui_next),
        contentDescription = null,
        modifier = modifier,
        tint = CouiTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun CouiPopupIcon(modifier: Modifier = Modifier, contentDescription: String? = null) {
    Icon(
        painter = painterResource(CouiR.drawable.coui_pop_up_next),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = CouiTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun CouiMoreIcon(contentDescription: String? = null) {
    Icon(
        painter = painterResource(R.drawable.manager_coui_more),
        contentDescription = contentDescription,
    )
}

@Composable
fun CouiTopBarBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: CouiBackdrop? = null,
) {
    CouiTopBarCircleButton(onClick = onClick, modifier = modifier, backdrop = backdrop) {
        Icon(
            painter = painterResource(R.drawable.manager_coui_back),
            contentDescription = "返回",
        )
    }
}

@Composable
fun CouiTopBarCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: CouiBackdrop? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalMiragePalette.current
    val hasWallpaper = palette.hasAnyWallpaper
    val wpAlpha = if (hasWallpaper) palette.wallpaperCardOpacity.coerceIn(0.14f, 0.92f) else 1f

    if (Build.VERSION.SDK_INT >= 34 && backdrop != null && LocalCouiCapabilities.current.topBarButtons) {
        val renderer = remember {
            runCatching { CouiFloatingRenderer.standalone() }.getOrElse { error ->
                Log.w("MirageCouiKit", "Unable to initialize COUI toolbar renderer", error)
                null
            }
        }
        if (renderer != null) {
            val style = CouiTopAppBarButtonDefaults.style(CouiTheme.isDark)
            val opticalStyle = if (!hasWallpaper) style else style.copy(material = { capsule ->
                val material = style.material(capsule)
                material.copy(
                    firstColor = material.firstColor.copy(alpha = material.firstColor.alpha * wpAlpha),
                    secondColor = material.secondColor.copy(alpha = material.secondColor.alpha * wpAlpha),
                )
            })
            TopAppBarButton(
                modifier = modifier,
                onClick = onClick,
                enabled = enabled,
                backdrop = backdrop,
                renderer = renderer,
                style = opticalStyle,
            ) {
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    content()
                }
            }
            return
        }
    }

    val source = remember { MutableInteractionSource() }
    val theme = CouiTheme.colorScheme
    val circleBg = if (hasWallpaper) {
        (if (CouiTheme.isDark) Color(0xFF1E222B) else Color.White).copy(alpha = wpAlpha.coerceIn(0.14f, 0.85f))
    } else {
        theme.container
    }
    val rimBorder = if (hasWallpaper) {
        Modifier.border(0.9.dp, Color.White.copy(alpha = if (CouiTheme.isDark) 0.28f else 0.55f), CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(circleBg)
                .then(rimBorder)
                .couiButtonFeedback(interactionSource = source, enabled = enabled),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) theme.onSurface else theme.onSurface.copy(alpha = 0.38f),
            ) {
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    content()
                }
            }
        }
    }
}

@Composable
fun CouiSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = CouiTheme.isDark,
) {
    if (labels.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    if (Build.VERSION.SDK_INT >= 34 && LocalCouiCapabilities.current.segmentedControl) {
        SegmentedControl(
            modifier = modifier,
            labels = labels,
            selectedIndex = safeIndex,
            onSelected = onSelected,
            dark = dark,
        )
    } else {
        StaticSegmentedBar(labels, safeIndex, onSelected, modifier, dark)
    }
}

@Composable
private fun StaticSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier,
    dark: Boolean,
) {
    val container = CouiSegmentedControlDefaults.containerColor(dark)
    val indicator = CouiSegmentedControlDefaults.indicatorColor(dark)
    val textStyle = rememberCouiTextStyle(CouiTextKind.ItemTitle)
    BoxWithConstraints(
        modifier = modifier
            .height(CouiSegmentedControlDefaults.height)
            .clip(CircleShape)
            .background(container)
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / labels.size
        val offsetX by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "couiSegmentedBarOffset",
        )
        Box(
            Modifier
                .offset(x = offsetX)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(indicator),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
        ) {
            labels.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelected(index) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = textStyle,
                        color = if (selected) {
                            CouiTheme.colorScheme.onSurface
                        } else {
                            CouiTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun CouiFloatingBottomBar(
    tabs: List<BottomTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: CouiBackdrop?,
    floating: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val onSelectTab: (Int) -> Unit = { idx ->
        if (idx != selectedIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onSelect(idx)
        }
    }

    val renderer = remember {
        if (Build.VERSION.SDK_INT >= 34) {
            runCatching { CouiFloatingRenderer.standalone() }
                .onFailure { Log.w("CouiFloatingBar", "Unable to initialize COUI nav renderer", it) }
                .getOrNull()
        } else {
            null
        }
    }

    if (Build.VERSION.SDK_INT >= 34 && floating && backdrop != null && renderer != null) {
        CouiFloatingCapsule(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelectTab,
            backdrop = backdrop,
            renderer = renderer,
            modifier = modifier,
        )
    } else {
        CouiStaticCapsule(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelectTab,
            floating = floating,
            modifier = modifier,
        )
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingCapsule(
    tabs: List<BottomTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: CouiBackdrop,
    renderer: CouiFloatingRenderer,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val density = LocalDensity.current
    val palette = LocalMiragePalette.current
    val hasWallpaper = palette.hasAnyWallpaper
    val wpOpacity = if (hasWallpaper) palette.wallpaperCardOpacity.coerceIn(0.14f, 1f) else 1f
    val style = CouiNavigationBarDefaults.transparentActionStyle(dark)
    val base = style.material
    val material = base.copy(
        index = 1,
        extension = with(density) { 4.dp.roundToPx() },
        firstColor = base.firstColor.copy(alpha = base.firstColor.alpha * wpOpacity),
        secondColor = base.secondColor.copy(alpha = base.secondColor.alpha * wpOpacity),
    )
    val contour = LocalCouiContourGlowEnabled.current
    val shadow = style.shadow.copy(
        color = if (contour) Color(0x2D000000) else style.shadow.color,
        layout = Rect(0f, 0f, 0f, with(density) { 4.9.dp.toPx() }),
        sdf = with(density) { 10.4.dp.toPx() },
        smoothCorner = true,
    )
    val layer = rememberGraphicsLayer()
    val motion = rememberCouiTouchMotion(expanded = true)
    val press = rememberCouiPressMotion()
    val (spotlightInput, drawSpotlight) = rememberCouiSpotlight(
        interactive = true,
        preset = SpotlightPreset.OpaqueSmall2,
        dark = dark,
        color = material.lightColor,
    )
    var bounds by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(
                start = BarHorizontalMargin,
                end = BarHorizontalMargin,
                top = 16.dp,
                bottom = if (WindowInsets.tappableElement.getBottom(density) > 0) 16.dp else 24.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val width = (
            ItemHeight * tabs.size +
                ItemSpacing * (tabs.size - 1) +
                BarHorizontalPadding * 2
            ).coerceAtMost(maxWidth)
        Box(
            modifier = Modifier
                .width(width)
                .height(BarHeight)
                .onSizeChanged { bounds = it }
                .couiFloatingSurface(
                    backdrop = backdrop,
                    renderer = renderer,
                    material = material,
                    shadow = shadow,
                    shape = CouiCapsuleShape,
                    contentLayer = layer,
                    contourGlowEnabled = contour,
                    foregroundComposition = false,
                    beforeContent = null,
                ) {
                    CouiFloatingSurface(
                        bounds = Rect(
                            offset = Offset(motion.translationX.value, motion.translationY.value),
                            size = bounds.toSize(),
                        ),
                        scaleX = motion.scaleX.value + press.scale.value - 1f,
                        scaleY = motion.scaleY.value + press.scale.value - 1f,
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = motion.translationX.value
                        translationY = motion.translationY.value
                        scaleX = motion.scaleX.value + press.scale.value - 1f
                        scaleY = motion.scaleY.value + press.scale.value - 1f
                    }
                    .couiTouchMotion(motion, expanded = true)
                    .couiPressMotion(press)
                    .then(spotlightInput)
                    .drawWithContent { layer.record { this@drawWithContent.drawContent() } }
                    .clip(CouiCapsuleShape)
                    .drawBehind { drawSpotlight?.invoke(this) },
            ) {
                CouiNavRow(
                    tabs = tabs,
                    selectedIndex = selectedIndex,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun CouiStaticCapsule(
    tabs: List<BottomTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    floating: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(
                start = BarHorizontalMargin,
                end = BarHorizontalMargin,
                top = 16.dp,
                bottom = if (WindowInsets.tappableElement.getBottom(density) > 0) 16.dp else 24.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val width = (
            ItemHeight * tabs.size +
                ItemSpacing * (tabs.size - 1) +
                BarHorizontalPadding * 2
            ).coerceAtMost(maxWidth)
        val palette = LocalMiragePalette.current
        val hasWallpaper = palette.hasAnyWallpaper
        val barColor = if (hasWallpaper) {
            CouiTheme.colorScheme.card.copy(alpha = palette.wallpaperCardOpacity.coerceIn(0.16f, 0.94f))
        } else {
            CouiTheme.colorScheme.card
        }
        Surface(
            modifier = Modifier
                .width(width)
                .height(BarHeight)
                .then(
                    if (hasWallpaper) Modifier.border(0.8.dp, Color.White.copy(alpha = if (CouiTheme.isDark) 0.24f else 0.50f), CouiCapsuleShape)
                    else Modifier
                ),
            shape = CouiCapsuleShape,
            color = barColor,
            shadowElevation = if (floating && !hasWallpaper) 8.dp else 0.dp,
        ) {
            CouiNavRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun CouiNavRow(
    tabs: List<BottomTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val selectedColor = CouiTheme.colorScheme.accent
    val unselectedColor = (if (dark) Color.White else Color.Black).copy(alpha = 184f / 255f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var preview by remember { mutableIntStateOf(-1) }
    val latestSelected by rememberUpdatedState(selectedIndex)
    val latestSelect by rememberUpdatedState(onSelect)
    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(BarHeight)
            .selectableGroup()
            .onGloballyPositioned { rowCoordinates = it }
            .pointerInput(tabs.size, rtl) {
                fun indexAt(x: Float): Int {
                    val width = rowCoordinates?.size?.width?.toFloat()?.takeIf { it > 0f } ?: size.width.toFloat()
                    val index = (x * tabs.size / width).toInt().coerceIn(tabs.indices)
                    return if (rtl) tabs.lastIndex - index else index
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset -> preview = indexAt(offset.x) },
                    onDragEnd = {
                        val target = preview
                        preview = -1
                        if (target in tabs.indices && target != latestSelected) {
                            latestSelect(target)
                        }
                    },
                    onDragCancel = { preview = -1 },
                    onHorizontalDrag = { change, _ -> preview = indexAt(change.position.x) },
                )
            }
            .padding(horizontal = BarHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ItemSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            val active = index == (if (preview >= 0) preview else selectedIndex)
            val tint = if (active) selectedColor else unselectedColor
            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(ItemHeight)
                    .selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .couiNavigationFeedback(dark, interactionSource)
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(21.dp),
                    )
                    if (tab.badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 8.dp, y = (-4).dp)
                                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                .clip(CircleShape)
                                .background(CouiTheme.colorScheme.accent)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.badgeCount.toString(),
                                color = CouiTheme.colorScheme.onAccent,
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


val LocalMirageCouiBackdrop = staticCompositionLocalOf<CouiBackdrop?> { null }

/**
 * COUI 17 质感交互按钮：移植自 FinaSU ManagerActionButton
 * 包含：弹簧触控位移缩放 + 实时聚光灯 + API 33+ CouiContour 轮廓光效 + 4.5 对比度守护
 */
@Composable
fun MirageCouiActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    style: CouiButtonStyle = CouiButtonStyle.Secondary,
    colors: CouiButtonColors = when (style) {
        CouiButtonStyle.Primary -> CouiButtonDefaults.primaryColors()
        CouiButtonStyle.Secondary -> CouiButtonDefaults.secondaryColors()
        CouiButtonStyle.Transparent -> CouiButtonDefaults.transparentColors()
    },
    contentPadding: PaddingValues = PaddingValues(horizontal = CouiButtonDefaults.horizontalPadding, vertical = 4.dp),
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val motion = rememberCouiTouchMotion(enabled)
    val press = rememberCouiPressMotion()
    val dark = CouiTheme.isDark
    val (lightInput, drawLight) = rememberCouiSpotlight(
        interactive = enabled,
        preset = when (style) {
            CouiButtonStyle.Primary -> SpotlightPreset.OpaqueMedium1
            CouiButtonStyle.Secondary -> SpotlightPreset.OpaqueMedium2
            CouiButtonStyle.Transparent -> SpotlightPreset.TransparentMedium1
        },
        dark = dark,
    )
    val contourGlow = LocalCouiContourGlowEnabled.current
    val contour = remember(style, contourGlow) {
        if (contourGlow && Build.VERSION.SDK_INT >= 33) {
            CouiContour(style = CouiContourStyle.Button)
        } else {
            null
        }
    }
    val palette = LocalMiragePalette.current
    val hasWallpaper = palette.hasAnyWallpaper
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val rawSurface = if (enabled) colors.surface else colors.disabledSurface
    val surface = if (hasWallpaper && style != CouiButtonStyle.Primary) {
        rawSurface.copy(alpha = (rawSurface.alpha * palette.wallpaperCardOpacity.coerceIn(0.18f, 1f)).coerceIn(0.12f, 1f))
    } else {
        rawSurface
    }
    val foreground = when {
        !enabled -> colors.disabledContent
        style == CouiButtonStyle.Primary && surface.alpha >= 0.99f &&
            mirageContrastRatio(surface, colors.content) < 4.5 -> {
            val onAccent = CouiTheme.colorScheme.onAccent
            when {
                mirageContrastRatio(surface, onAccent) >= 4.5 -> onAccent
                mirageContrastRatio(surface, Color.Black) >= 4.5 -> Color.Black
                else -> Color.White
            }
        }
        else -> colors.content
    }
    Row(
        modifier = modifier
            .defaultMinSize(minWidth = CouiButtonDefaults.minHeight, minHeight = CouiButtonDefaults.minHeight)
            .graphicsLayer {
                scaleX = motion.scaleX.value + press.scale.value - 1f
                scaleY = motion.scaleY.value + press.scale.value - 1f
                translationX = motion.translationX.value
                translationY = motion.translationY.value
            }
            .couiTouchMotion(motion, enabled)
            .couiPressMotion(press, enabled)
            .then(lightInput)
            .clip(CouiButtonDefaults.shape)
            .drawWithContent {
                drawRect(surface)
                if (Build.VERSION.SDK_INT >= 33 && contour != null && size.width > 1f && size.height > 1f) {
                    val alpha = when (style) {
                        CouiButtonStyle.Primary -> if (dark) (if (enabled) .25f else .05f) else .3f
                        CouiButtonStyle.Secondary -> if (dark) (if (enabled) .1f else .03f) else (if (enabled) .8f else .24f)
                        CouiButtonStyle.Transparent -> if (dark) (if (enabled) .15f else .045f) else (if (enabled) .5f else .15f)
                    }
                    val inner = when (style) {
                        CouiButtonStyle.Primary -> if (enabled) .1f else if (dark) .06f else .04f
                        CouiButtonStyle.Secondary -> if (dark) .01f else .05f
                        CouiButtonStyle.Transparent -> .01f
                    }
                    val shader = runCatching {
                        contour.shader(
                            size,
                            density,
                            size.minDimension / 2f,
                            if (size.width == size.height) 2f else 1f,
                            Color.Transparent,
                            inner,
                            alpha,
                            1f,
                            (if (style == CouiButtonStyle.Primary) 2.5f else 3f) * density,
                        )
                    }.getOrNull()
                    if (shader != null) {
                        paint.shader = shader
                        drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
                    }
                }
                drawContent()
                drawLight?.invoke(this)
            }
            .couiButtonFeedback(dark, source, enabled)
            .combinedClickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) {
            content()
        }
    }
}

/**
 * COUI 17 悬浮动作按钮：移植自 FinaSU ManagerFloatingActionButton
 * API 34+ 自动启用 CouiFloatingRenderer 光学前景折射；API 31-33 平滑降级。
 */
@Composable
fun MirageCouiFab(
    onClick: () -> Unit,
    expanded: Boolean,
    icon: @Composable () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    backdrop: CouiBackdrop? = null,
    size: Dp = 48.dp,
) {
    val labelStart = 48.dp
    val labelEnd = 16.dp
    val labelLayout = rememberTextMeasurer().measure(
        label,
        style = MaterialTheme.typography.labelLarge,
        overflow = TextOverflow.Clip,
        softWrap = false,
        maxLines = 1,
    )
    val labelWidth = with(LocalDensity.current) { labelLayout.size.width.toDp() }
    val width by animateDpAsState(
        targetValue = if (expanded) labelStart + labelWidth + labelEnd else size,
        label = "COUI FAB width",
    )
    val shape = remember(size) { CouiShape(size / 2, cornerWeight = 2f) }
    val buttonModifier = modifier.width(width).height(size)

    val content: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().semantics { contentDescription = label }) {
            Box(
                Modifier.width(56.dp).fillMaxHeight().clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) { icon() }
            CouiFabLabel(labelLayout, Modifier.fillMaxSize().padding(start = labelStart, end = labelEnd))
        }
    }

    if (Build.VERSION.SDK_INT >= 34 && backdrop != null) {
        val renderer = remember {
            runCatching { CouiFloatingRenderer.standalone() }.getOrElse { error ->
                Log.w("MirageCouiFab", "Unable to initialize COUI FAB renderer", error)
                null
            }
        }
        if (renderer != null) {
            Fab(
                modifier = buttonModifier,
                backdrop = backdrop,
                renderer = renderer,
                onClick = onClick,
                shape = shape,
                foregroundComposition = true,
                content = content,
            )
            return
        }
    }

    val source = remember { MutableInteractionSource() }
    Box(
        modifier = buttonModifier
            .clip(shape)
            .background(CouiTheme.colorScheme.controlAccent)
            .couiButtonFeedback(interactionSource = source)
            .clickable(source, null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides CouiFabDefaults.contentColor, content = content)
    }
}

@Composable
private fun CouiFabLabel(layout: TextLayoutResult, modifier: Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier.clipToBounds()) {
        val start = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - layout.size.width
        drawText(layout, color = color, topLeft = Offset(start, (size.height - layout.size.height) / 2f))
    }
}

/**
 * 统一弹性越界滚动：COUI 17 模式下启用原生 ColorOS 阻尼回弹，其他流派保持默认。
 */
@Composable
fun rememberMirageOverscrollEffect(): OverscrollEffect? {
    val palette = LocalMiragePalette.current
    return if (palette.isCoui) rememberCouiOverscrollEffect() else rememberOverscrollEffect()
}

/**
 * COUI 17 悬浮胶囊提示条：移植自 FinaSU CouiSnackBarHost
 */
@Composable
fun CouiSnackBarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val data = hostState.currentSnackbarData
    var message by remember { mutableStateOf("") }
    var actionLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(data) {
        if (data == null) return@LaunchedEffect
        message = data.visuals.message
        actionLabel = data.visuals.actionLabel
    }
    val colors = CouiTheme.colorScheme
    AnimatedVisibility(
        visible = data != null,
        modifier = modifier.fillMaxWidth(),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .widthIn(max = 480.dp)
                    .clip(CouiPageDefaults.shape)
                    .background(colors.onSurface)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = message,
                    style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                    color = colors.surface,
                    modifier = Modifier.weight(1f, fill = false),
                )
                actionLabel?.let { label ->
                    Text(
                        text = label,
                        style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                        color = colors.controlAccent,
                        modifier = Modifier.clickable { data?.performAction() },
                    )
                }
            }
        }
    }
}

/**
 * COUI 17 极简线性加载条：移植自 FinaSU CouiLinearProgressIndicator
 */
@Composable
fun CouiLinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    trackColor: Color = CouiTheme.colorScheme.container,
) {
    val transition = rememberInfiniteTransition(label = "couiLinearProgress")
    val shift by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
        ),
        label = "couiLinearProgressShift",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)
        val segment = size.width * 0.3f
        clipRect {
            drawRoundRect(
                color = color,
                topLeft = Offset(x = shift * size.width, y = 0f),
                size = Size(width = segment, height = size.height),
                cornerRadius = radius,
            )
        }
    }
}

private fun mirageContrastRatio(bg: Color, fg: Color): Double {
    val l1 = bg.luminance().toDouble()
    val l2 = fg.luminance().toDouble()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

/**
 * 借鉴 FinaSU WallpaperSearchField / COUI SearchBar 的轻量胶囊搜索栏
 */
@Composable
fun MirageSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMiragePalette.current
    val shape = when {
        palette.isCoui -> CouiPageDefaults.shape
        palette.isMiuix -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(28.dp)
    }
    val surfaceColor = if (palette.isCoui) {
        val base = CouiPageDefaults.themeColors(CouiTheme.isDark).card
        if (palette.hasAnyWallpaper) {
            base.copy(alpha = palette.wallpaperCardOpacity.coerceIn(0.10f, 1f))
        } else {
            base
        }
    } else {
        palette.cardBg
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(46.dp)
            .clip(shape)
            .background(surfaceColor)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(19.dp),
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.Search) else MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val textFieldState = rememberTextFieldState(initialText = query)
            LaunchedEffect(query) {
                if (textFieldState.text.toString() != query) {
                    textFieldState.setTextAndPlaceCursorAtEnd(query)
                }
            }
            LaunchedEffect(textFieldState) {
                snapshotFlow { textFieldState.text.toString() }.collect { latest ->
                    if (latest != query) onQueryChange(latest)
                }
            }
            BasicTextField(
                state = textFieldState,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = (if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.Search) else MaterialTheme.typography.bodyMedium)
                    .copy(color = palette.textPrimary),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.14f))
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "清空",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * 借鉴 FinaSU ManagerEmptyState 的空状态占位视图
 */
@Composable
fun MirageEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val palette = LocalMiragePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.ItemTitle) else MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = if (palette.isCoui) rememberCouiTextStyle(CouiTextKind.ItemSummary) else MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(6.dp))
            action()
        }
    }
}
