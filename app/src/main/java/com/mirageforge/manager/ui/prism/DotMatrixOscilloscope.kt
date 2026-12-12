package com.mirageforge.manager.ui.prism

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class OscilloscopeSeverity {
    NORMAL,
    OK,
    WARN,
    ERROR
}

@Immutable
data class OscilloscopeSample(
    val value: Float, // 0f..1f
    val severity: OscilloscopeSeverity = OscilloscopeSeverity.NORMAL
)

/**
 * Nothing OS 3.0 风格点阵 LED 实时示波器：
 * - 纯 Compose Canvas 渲染，支持多列 LED 点阵波形、峰值发光帽与右侧实时扫描脉冲
 * - 自动适配暗色/浅色与自定义壁纸透叠对比度
 * - 适用于概览页实时硬件遥测（CPU/RAM 心跳）与幻境探针页（事件延迟/拦截频率）
 */
@Composable
fun DotMatrixOscilloscope(
    samples: List<OscilloscopeSample>,
    modifier: Modifier = Modifier,
    columns: Int = 28,
    rows: Int = 7,
    accentOverride: Color? = null,
    liveScanning: Boolean = true,
    glowEnabled: Boolean = true
) {
    val palette = LocalMiragePalette.current
    val isDark = palette.isDark
    val normalColor = accentOverride ?: palette.accent
    val okColor = palette.emerald
    val warnColor = palette.amber
    val errColor = palette.crimson

    val scanPhase = if (liveScanning) {
        val transition = rememberInfiniteTransition(label = "dot_matrix_scan")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scan"
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f || columns <= 0 || rows <= 0) return@Canvas

        val stepX = w / columns
        val stepY = h / rows
        val dotRadius = min(stepX, stepY) * 0.30f
        val inactiveColor = if (isDark) {
            Color.White.copy(alpha = 0.11f)
        } else {
            Color.Black.copy(alpha = 0.085f)
        }

        // 将输入样本右对齐铺入 columns 槽位（左侧不足处保持待机底纹）
        val visibleSamples = if (samples.size >= columns) {
            samples.takeLast(columns)
        } else {
            List(columns - samples.size) { null } + samples
        }

        val scanCol = if (liveScanning) (scanPhase * columns).toInt().coerceIn(0, columns - 1) else -1

        for (col in 0 until columns) {
            val sample = visibleSamples[col]
            val cx = stepX * (col + 0.5f)
            val litRows = if (sample != null) {
                val clamped = sample.value.coerceIn(0f, 1f)
                if (clamped <= 0.01f) 0 else (clamped * rows).roundToInt().coerceIn(1, rows)
            } else {
                0
            }

            val colColor = when (sample?.severity) {
                OscilloscopeSeverity.OK -> okColor
                OscilloscopeSeverity.WARN -> warnColor
                OscilloscopeSeverity.ERROR -> errColor
                else -> normalColor
            }

            val isHead = col == columns - 1 && sample != null
            val isScanTrail = liveScanning && col == scanCol

            for (row in 0 until rows) {
                // row = 0 在底部，row = rows - 1 在顶部
                val cy = h - stepY * (row + 0.5f)
                val isLit = row < litRows
                val isPeak = isLit && row == litRows - 1

                if (!isLit) {
                    val idleAlpha = if (isScanTrail) {
                        if (isDark) 0.22f else 0.16f
                    } else {
                        inactiveColor.alpha
                    }
                    drawCircle(
                        color = if (isScanTrail) normalColor.copy(alpha = idleAlpha) else inactiveColor,
                        radius = dotRadius * 0.84f,
                        center = Offset(cx, cy)
                    )
                } else {
                    val heightRatio = (row + 1f) / rows.toFloat()
                    val headPulse = if (isHead && liveScanning) {
                        0.78f + 0.22f * sin(scanPhase * 2f * PI).toFloat()
                    } else {
                        1f
                    }
                    val dotAlpha = when {
                        isPeak -> (0.94f * headPulse).coerceIn(0.6f, 1f)
                        else -> (0.36f + heightRatio * 0.44f).coerceIn(0.28f, 0.86f)
                    }

                    if (glowEnabled && isPeak) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    colColor.copy(alpha = if (isDark) 0.42f else 0.26f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = dotRadius * 2.8f
                            ),
                            radius = dotRadius * 2.8f,
                            center = Offset(cx, cy)
                        )
                    }

                    drawCircle(
                        color = colColor.copy(alpha = dotAlpha),
                        radius = if (isPeak) dotRadius * 1.06f else dotRadius * 0.92f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

/**
 * 水平单排点阵 LED 计量条（替代传统扁平进度条，用于 CPU 频率、内存占用、电量与阶段耗时）：
 * - 默认 24 颗物理 LED 点阵，按 progress (0f..1f) 逐颗点亮并附带末端高光脉冲
 */
@Composable
fun DotMatrixBarMeter(
    progress: Float,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(10.dp),
    dots: Int = 24,
    activeColor: Color? = null,
    warningThreshold: Float = 0.85f
) {
    val palette = LocalMiragePalette.current
    val isDark = palette.isDark
    val clamped = progress.coerceIn(0f, 1f)
    val resolvedColor = activeColor ?: when {
        clamped >= warningThreshold -> palette.amber
        else -> palette.accent
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f || dots <= 0) return@Canvas

        val stepX = w / dots
        val radius = min(stepX * 0.32f, h * 0.42f)
        val cy = h * 0.5f
        val litCount = (clamped * dots).roundToInt().coerceIn(0, dots)
        val unlitColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.09f)

        for (i in 0 until dots) {
            val cx = stepX * (i + 0.5f)
            if (i < litCount) {
                val isTip = i == litCount - 1
                val alpha = if (isTip) 1f else (0.58f + 0.36f * (i.toFloat() / dots.toFloat()))
                if (isTip) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(resolvedColor.copy(alpha = 0.38f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 2.4f
                        ),
                        radius = radius * 2.4f,
                        center = Offset(cx, cy)
                    )
                }
                drawCircle(
                    color = resolvedColor.copy(alpha = alpha.coerceIn(0.4f, 1f)),
                    radius = if (isTip) radius * 1.08f else radius * 0.92f,
                    center = Offset(cx, cy)
                )
            } else {
                drawCircle(
                    color = unlitColor,
                    radius = radius * 0.78f,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

/**
 * 便捷重载：直接从 Float 序列构建点阵示波器（如实时 CPU/内存百分比历史）。
 */
@Composable
fun DotMatrixSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(44.dp),
    columns: Int = 24,
    rows: Int = 6,
    accentOverride: Color? = null,
    warnAt: Float = 0.80f,
    errorAt: Float = 0.92f,
    liveScanning: Boolean = true
) {
    val samples = values.map { raw ->
        val v = raw.coerceIn(0f, 1f)
        val sev = when {
            v >= errorAt -> OscilloscopeSeverity.ERROR
            v >= warnAt -> OscilloscopeSeverity.WARN
            else -> OscilloscopeSeverity.NORMAL
        }
        OscilloscopeSample(value = v, severity = sev)
    }
    DotMatrixOscilloscope(
        samples = samples,
        modifier = modifier,
        columns = columns,
        rows = rows,
        accentOverride = accentOverride,
        liveScanning = liveScanning
    )
}
