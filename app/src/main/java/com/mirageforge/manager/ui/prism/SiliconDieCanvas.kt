package com.mirageforge.manager.ui.prism

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mirageforge.manager.domain.DeviceTemplate
import com.mirageforge.manager.domain.HostDeviceInfo
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 活体硅基芯片图谱规格模型：统一承载硬件模板与宿主机真实 SoC 拓扑。
 */
@Immutable
data class SiliconDieSpec(
    val brandSpec: SiliconBrandSpec,
    val clusterCounts: List<Int>,
    val totalCores: Int,
    val maxFreqGhz: String,
    val ramGb: Int,
    val ddrType: String,
    val gpuShort: String,
    val hasGpu: Boolean,
    val hasVulkan: Boolean,
    val hasOpenCl: Boolean,
    val refreshRateHz: Int
) {
    val topologyLabel: String
        get() = clusterCounts.joinToString("+")

    companion object {
        fun fromTemplate(tpl: DeviceTemplate, fallbackAccent: Color): SiliconDieSpec {
            val brandSpec = resolveSiliconBrand(
                brand = tpl.brand.ifBlank { tpl.manufacturer },
                socModel = tpl.socModel.ifBlank { tpl.socMachine },
                hardware = tpl.cpuHardware.ifBlank { tpl.hardware },
                fallbackAccent = fallbackAccent
            )
            val cores = tpl.cpuCores.coerceIn(1, 16)
            val clusters = parseCpuClusters(tpl.cpuClusters, cores, brandSpec.defaultTopology)
            val freqGhz = formatFreqGhz(tpl.cpuMaxFreq)
            val gpuText = tpl.glRenderer.ifBlank { tpl.vkDeviceName }.trim()
            return SiliconDieSpec(
                brandSpec = brandSpec,
                clusterCounts = clusters,
                totalCores = clusters.sum(),
                maxFreqGhz = freqGhz,
                ramGb = tpl.ramGb.coerceAtLeast(1),
                ddrType = tpl.ddrType.ifBlank { "LPDDR5X" },
                gpuShort = shortenGpuName(gpuText),
                hasGpu = gpuText.isNotBlank(),
                hasVulkan = tpl.vkDeviceName.isNotBlank() || tpl.vkDriverName.isNotBlank(),
                hasOpenCl = tpl.oclDeviceName.isNotBlank() || tpl.oclComputeUnits > 0,
                refreshRateHz = tpl.maxRefreshRate.coerceIn(60, 240)
            )
        }

        fun fromHost(host: HostDeviceInfo, fallbackAccent: Color): SiliconDieSpec {
            val brandSpec = resolveSiliconBrand(
                brand = host.brand,
                socModel = host.socModel,
                hardware = host.cpuHardware,
                fallbackAccent = fallbackAccent
            )
            val cores = host.cpuCores.takeIf { it > 0 }?.coerceIn(1, 16) ?: 8
            val clusters = parseCpuClusters(host.cpuClusters, cores, brandSpec.defaultTopology)
            val freqGhz = formatFreqGhz(host.cpuMaxFreq)
            return SiliconDieSpec(
                brandSpec = brandSpec,
                clusterCounts = clusters,
                totalCores = clusters.sum(),
                maxFreqGhz = freqGhz,
                ramGb = host.ramGb.takeIf { it > 0 } ?: 8,
                ddrType = "HOST",
                gpuShort = shortenGpuName(host.gpuRenderer),
                hasGpu = host.gpuRenderer.isNotBlank(),
                hasVulkan = true,
                hasOpenCl = false,
                refreshRateHz = 120
            )
        }
    }
}

/**
 * 智能解析 MirageForge 模板与宿主的 CPU 集群配置字符串：
 * - 支持区间频率格式："0-3:1800000;4-6:2800000;7:3300000"（按高频大核在前排序）
 * - 支持简洁拓扑格式："1+3+4"、"2+6"、"1/2/3/4"
 * - 缺省时自动按核心总数或芯片平台默认架构生成真实比例拓扑
 */
fun parseCpuClusters(
    rawClusters: String,
    cpuCores: Int,
    fallbackTopology: List<Int>
): List<Int> {
    val safeCores = cpuCores.coerceIn(1, 16)
    val trimmed = rawClusters.trim()
    if (trimmed.isNotBlank()) {
        // 1) 解析带冒号的区间频率格式 (e.g. 0-3:1800000;4-6:2800000;7:3300000)
        if (trimmed.contains(":")) {
            val parsed = trimmed.split(';', ',', '|')
                .mapNotNull { segment ->
                    val parts = segment.trim().split(':')
                    if (parts.isEmpty()) return@mapNotNull null
                    val rangePart = parts[0].trim()
                    val freq = parts.getOrNull(1)?.trim()?.toLongOrNull() ?: 0L
                    val count = if (rangePart.contains('-')) {
                        val bounds = rangePart.split('-')
                        val start = bounds.getOrNull(0)?.trim()?.toIntOrNull()
                        val end = bounds.getOrNull(1)?.trim()?.toIntOrNull()
                        if (start != null && end != null && end >= start) (end - start + 1) else null
                    } else {
                        if (rangePart.toIntOrNull() != null) 1 else null
                    }
                    if (count != null && count in 1..16) Pair(freq, count) else null
                }
            if (parsed.isNotEmpty()) {
                val sorted = parsed.sortedByDescending { it.first }.map { it.second }
                if (sorted.sum() in 1..16) return sorted
            }
        }

        // 2) 解析简洁数字拓扑格式 (e.g. "1+3+4" or "2+6")
        val simpleNums = trimmed.split('+', '/', ',', ' ', 'x', 'X')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..16 }
        if (simpleNums.isNotEmpty() && simpleNums.sum() in 1..16) {
            return simpleNums
        }
    }

    if (fallbackTopology.isNotEmpty() && fallbackTopology.sum() == safeCores) {
        return fallbackTopology
    }
    return when (safeCores) {
        1 -> listOf(1)
        2 -> listOf(2)
        4 -> listOf(2, 2)
        6 -> listOf(2, 4)
        8 -> listOf(1, 3, 4)
        9 -> listOf(1, 3, 5)
        10 -> listOf(1, 2, 3, 4)
        12 -> listOf(2, 4, 6)
        else -> {
            val prime = if (safeCores >= 8) 2 else 1
            val rest = (safeCores - prime).coerceAtLeast(1)
            val perf = (rest / 2).coerceAtLeast(1)
            val eff = (rest - perf).coerceAtLeast(0)
            listOfNotNull(prime, perf, eff.takeIf { it > 0 })
        }
    }
}

private fun formatFreqGhz(rawKhzOrMhz: Int): String {
    if (rawKhzOrMhz <= 0) return "--"
    val ghz = when {
        rawKhzOrMhz >= 100_000 -> rawKhzOrMhz / 1_000_000f
        rawKhzOrMhz >= 100 -> rawKhzOrMhz / 1_000f
        else -> rawKhzOrMhz.toFloat()
    }
    return String.format(java.util.Locale.US, "%.2f GHz", ghz)
}

private fun shortenGpuName(raw: String): String {
    if (raw.isBlank()) return "GPU"
    return raw
        .replace("(TM)", "", ignoreCase = true)
        .replace("Qualcomm ", "", ignoreCase = true)
        .replace("ARM ", "", ignoreCase = true)
        .trim()
        .take(18)
}

/**
 * 活体硅基芯片微架构图谱画布（Prism 2.0 标志性视觉组件）：
 * - 纯 Compose Canvas 矢量渲染：BGA 外框引脚、大/中/小核硅片集群、L3 互联总线、GPU 着色器阵列
 * - 支持陀螺仪实时倾斜光扫（绘制阶段读取 LocalPrismTilt，零重组）
 * - 支持柔和脉冲呼吸动画（可关闭用于低功耗或静态缩略图）
 */
@Composable
fun SiliconDieCanvas(
    spec: SiliconDieSpec,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    showPins: Boolean = true,
    accentOverride: Color? = null
) {
    val palette = LocalMiragePalette.current
    val tiltState = LocalPrismTilt.current
    val primary = accentOverride ?: spec.brandSpec.primaryColor
    val secondary = if (accentOverride != null) accentOverride.copy(alpha = 0.72f) else spec.brandSpec.secondaryColor
    val isDark = palette.isDark

    val pulsePhase = if (animated) {
        val transition = rememberInfiniteTransition(label = "silicon_die_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        value
    } else {
        0.25f
    }

    val clusters = remember(spec.clusterCounts) {
        spec.clusterCounts.take(4).ifEmpty { listOf(1, 3, 4) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val tilt = tiltState.value
        val pinMargin = if (showPins) min(w, h) * 0.075f else 0f
        val dieLeft = pinMargin
        val dieTop = pinMargin
        val dieW = w - pinMargin * 2f
        val dieH = h - pinMargin * 2f
        val outerCorner = min(dieW, dieH) * 0.16f

        // 1) BGA 封装金属引脚（四周对称刻痕）
        if (showPins) {
            drawPackagePins(
                dieLeft = dieLeft,
                dieTop = dieTop,
                dieW = dieW,
                dieH = dieH,
                pinLen = pinMargin * 0.72f,
                pinColor = if (isDark) primary.copy(alpha = 0.42f) else primary.copy(alpha = 0.36f)
            )
        }

        // 2) 硅基封装衬底（带暗/亮光场渐变）
        val substrateBrush = Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF141822),
                    Color(0xFF0D111A),
                    primary.copy(alpha = 0.18f)
                )
            } else {
                listOf(
                    Color(0xFFF6F8FC),
                    Color(0xFFEBF0F7),
                    primary.copy(alpha = 0.12f)
                )
            },
            start = Offset(dieLeft + tilt.x * dieW * 0.2f, dieTop + tilt.y * dieH * 0.2f),
            end = Offset(dieLeft + dieW, dieTop + dieH)
        )
        drawRoundRect(
            brush = substrateBrush,
            topLeft = Offset(dieLeft, dieTop),
            size = Size(dieW, dieH),
            cornerRadius = CornerRadius(outerCorner, outerCorner)
        )

        // 衬底蚀刻边框
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primary.copy(alpha = if (isDark) 0.72f else 0.56f),
                    secondary.copy(alpha = if (isDark) 0.25f else 0.22f),
                    primary.copy(alpha = if (isDark) 0.55f else 0.40f)
                ),
                start = Offset(dieLeft, dieTop),
                end = Offset(dieLeft + dieW, dieTop + dieH)
            ),
            topLeft = Offset(dieLeft, dieTop),
            size = Size(dieW, dieH),
            cornerRadius = CornerRadius(outerCorner, outerCorner),
            style = Stroke(width = max(1.1f, min(dieW, dieH) * 0.016f))
        )

        // 3) 内部微架构布局区（上方 CPU 集群矩阵 + 中间 L3 互联总线 + 下方 GPU/NPU 模块）
        val innerPad = min(dieW, dieH) * 0.095f
        val contentLeft = dieLeft + innerPad
        val contentTop = dieTop + innerPad
        val contentW = dieW - innerPad * 2f
        val contentH = dieH - innerPad * 2f

        val gap = min(contentW, contentH) * 0.055f
        val cpuZoneH = contentH * 0.56f
        val busH = max(3.5f, contentH * 0.07f)
        val gpuTop = contentTop + cpuZoneH + gap * 1.4f + busH
        val gpuH = (contentTop + contentH - gpuTop).coerceAtLeast(contentH * 0.18f)

        // 3a) CPU 核心集群矩阵（按集群权重分配列宽，大核更宽大醒目）
        val weights = clusters.mapIndexed { idx, count ->
            val tierBoost = when (idx) {
                0 -> 1.45f
                1 -> 1.12f
                else -> 0.92f
            }
            (count.toFloat() * tierBoost).coerceAtLeast(1.2f)
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)
        var cursorX = contentLeft
        val availableClusterW = contentW - gap * (clusters.size - 1).coerceAtLeast(0)

        clusters.forEachIndexed { clusterIdx, coreCount ->
            val clusterW = availableClusterW * (weights[clusterIdx] / totalWeight)
            val cols = when {
                coreCount <= 1 -> 1
                coreCount == 2 -> if (clusterW > cpuZoneH) 2 else 1
                coreCount <= 4 -> 2
                coreCount <= 6 -> 3
                else -> 4
            }
            val rows = ((coreCount + cols - 1) / cols).coerceAtLeast(1)
            val cellGap = max(2f, min(clusterW, cpuZoneH) * 0.08f)
            val cellW = (clusterW - cellGap * (cols - 1)) / cols
            val cellH = (cpuZoneH - cellGap * (rows - 1)) / rows
            val cellCorner = min(cellW, cellH) * 0.22f

            val isPrime = clusterIdx == 0
            val clusterColor = when (clusterIdx) {
                0 -> primary
                1 -> secondary
                else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
            }

            for (i in 0 until coreCount) {
                val r = i / cols
                val c = i % cols
                val x = cursorX + c * (cellW + cellGap)
                val y = contentTop + r * (cellH + cellGap)

                val wave = 0.5f + 0.5f * sin((pulsePhase * 2f * PI + clusterIdx * 1.1 + i * 0.45).toFloat())
                val fillAlpha = when {
                    isPrime -> (if (isDark) 0.34f else 0.22f) + wave * 0.18f
                    clusterIdx == 1 -> (if (isDark) 0.24f else 0.16f) + wave * 0.12f
                    else -> (if (isDark) 0.18f else 0.12f) + wave * 0.08f
                }

                drawRoundRect(
                    color = clusterColor.copy(alpha = fillAlpha.coerceIn(0.08f, 0.72f)),
                    topLeft = Offset(x, y),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(cellCorner, cellCorner)
                )
                drawRoundRect(
                    color = clusterColor.copy(alpha = if (isPrime) 0.85f else 0.48f),
                    topLeft = Offset(x, y),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(cellCorner, cellCorner),
                    style = Stroke(width = max(0.85f, min(cellW, cellH) * 0.055f))
                )

                // 核心内部微蚀刻光点（模拟一级缓存/执行单元）
                val dotR = max(1.1f, min(cellW, cellH) * 0.09f)
                drawCircle(
                    color = clusterColor.copy(alpha = 0.65f + wave * 0.3f),
                    radius = dotR,
                    center = Offset(x + cellW * 0.28f, y + cellH * 0.30f)
                )
            }

            cursorX += clusterW + gap
        }

        // 3b) L3 共享缓存与片上互联总线（带流动脉冲）
        val busY = contentTop + cpuZoneH + gap * 0.7f
        val busCorner = busH * 0.5f
        drawRoundRect(
            color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f),
            topLeft = Offset(contentLeft, busY),
            size = Size(contentW, busH),
            cornerRadius = CornerRadius(busCorner, busCorner)
        )
        val busPulseX = contentLeft + contentW * pulsePhase
        val busPulseW = contentW * 0.32f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, primary.copy(alpha = 0.88f), secondary.copy(alpha = 0.65f), Color.Transparent),
                startX = busPulseX - busPulseW * 0.5f,
                endX = busPulseX + busPulseW * 0.5f
            ),
            topLeft = Offset(contentLeft, busY),
            size = Size(contentW, busH),
            cornerRadius = CornerRadius(busCorner, busCorner)
        )

        // 3c) 底部 GPU 着色器阵列 + NPU/IMC 区块（左右 68:32 分割）
        val gpuBlockW = contentW * 0.66f
        val npuBlockX = contentLeft + gpuBlockW + gap
        val npuBlockW = (contentW - gpuBlockW - gap).coerceAtLeast(8f)
        val blockCorner = min(gpuH, npuBlockW) * 0.24f

        val gpuColor = if (spec.hasGpu) secondary else primary.copy(alpha = 0.6f)
        drawRoundRect(
            color = gpuColor.copy(alpha = if (isDark) 0.18f else 0.13f),
            topLeft = Offset(contentLeft, gpuTop),
            size = Size(gpuBlockW, gpuH),
            cornerRadius = CornerRadius(blockCorner, blockCorner)
        )
        drawRoundRect(
            color = gpuColor.copy(alpha = if (isDark) 0.58f else 0.45f),
            topLeft = Offset(contentLeft, gpuTop),
            size = Size(gpuBlockW, gpuH),
            cornerRadius = CornerRadius(blockCorner, blockCorner),
            style = Stroke(width = 1f)
        )

        // GPU 内部着色器核心网格（6x2 微阵列）
        val shaderPad = min(gpuBlockW, gpuH) * 0.16f
        val shaderCols = 6
        val shaderRows = 2
        val sGap = max(1.5f, shaderPad * 0.42f)
        val sCellW = ((gpuBlockW - shaderPad * 2f - sGap * (shaderCols - 1)) / shaderCols).coerceAtLeast(1.5f)
        val sCellH = ((gpuH - shaderPad * 2f - sGap * (shaderRows - 1)) / shaderRows).coerceAtLeast(1.5f)
        for (r in 0 until shaderRows) {
            for (c in 0 until shaderCols) {
                val activeWave = 0.4f + 0.6f * sin((pulsePhase * 2f * PI + c * 0.55 + r * 0.9).toFloat())
                drawRoundRect(
                    color = gpuColor.copy(alpha = (0.28f + activeWave * 0.46f).coerceIn(0.15f, 0.85f)),
                    topLeft = Offset(
                        contentLeft + shaderPad + c * (sCellW + sGap),
                        gpuTop + shaderPad + r * (sCellH + sGap)
                    ),
                    size = Size(sCellW, sCellH),
                    cornerRadius = CornerRadius(sCellH * 0.25f, sCellH * 0.25f)
                )
            }
        }

        // 右侧 NPU / 内存控制器小模块（若开启 Vulkan/OpenCL 则高亮点亮）
        val npuColor = if (spec.hasOpenCl || spec.hasVulkan) primary else secondary
        drawRoundRect(
            color = npuColor.copy(alpha = if (isDark) 0.20f else 0.14f),
            topLeft = Offset(npuBlockX, gpuTop),
            size = Size(npuBlockW, gpuH),
            cornerRadius = CornerRadius(blockCorner, blockCorner)
        )
        drawRoundRect(
            color = npuColor.copy(alpha = 0.52f),
            topLeft = Offset(npuBlockX, gpuTop),
            size = Size(npuBlockW, gpuH),
            cornerRadius = CornerRadius(blockCorner, blockCorner),
            style = Stroke(width = 1f)
        )
        // 右侧模块角标定位点
        drawCircle(
            color = npuColor.copy(alpha = 0.88f),
            radius = max(1.8f, min(npuBlockW, gpuH) * 0.14f),
            center = Offset(npuBlockX + npuBlockW * 0.5f, gpuTop + gpuH * 0.5f)
        )

        // 4) 陀螺仪随动玻璃斜向扫光（仅在绘制阶段读取 tilt，零重组开销）
        val sheenCenterX = dieLeft + dieW * (0.5f + tilt.x * 0.42f)
        val sheenCenterY = dieTop + dieH * (0.5f + tilt.y * 0.42f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (isDark) 0.12f else 0.28f),
                    Color.Transparent
                ),
                start = Offset(sheenCenterX - dieW * 0.45f, sheenCenterY - dieH * 0.45f),
                end = Offset(sheenCenterX + dieW * 0.45f, sheenCenterY + dieH * 0.45f)
            ),
            topLeft = Offset(dieLeft, dieTop),
            size = Size(dieW, dieH),
            cornerRadius = CornerRadius(outerCorner, outerCorner)
        )
    }
}

private fun DrawScope.drawPackagePins(
    dieLeft: Float,
    dieTop: Float,
    dieW: Float,
    dieH: Float,
    pinLen: Float,
    pinColor: Color
) {
    val pinCount = 6
    val strokeW = max(1.2f, min(dieW, dieH) * 0.022f)
    val startRatio = 0.18f
    val endRatio = 0.82f

    for (i in 0 until pinCount) {
        val t = startRatio + (endRatio - startRatio) * (i.toFloat() / (pinCount - 1).coerceAtLeast(1))
        val px = dieLeft + dieW * t
        val py = dieTop + dieH * t

        // Top & Bottom pins
        drawLine(pinColor, Offset(px, dieTop - pinLen), Offset(px, dieTop), strokeWidth = strokeW)
        drawLine(pinColor, Offset(px, dieTop + dieH), Offset(px, dieTop + dieH + pinLen), strokeWidth = strokeW)
        // Left & Right pins
        drawLine(pinColor, Offset(dieLeft - pinLen, py), Offset(dieLeft, py), strokeWidth = strokeW)
        drawLine(pinColor, Offset(dieLeft + dieW, py), Offset(dieLeft + dieW + pinLen, py), strokeWidth = strokeW)
    }
}

/**
 * 紧凑型硅基芯片徽标（适用于应用机架头部、概览卡片缩略图或模板列表行）。
 */
@Composable
fun SiliconDieBadge(
    spec: SiliconDieSpec,
    size: Dp = 52.dp,
    animated: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size)) {
        SiliconDieCanvas(
            spec = spec,
            modifier = Modifier.fillMaxSize(),
            animated = animated,
            showPins = true,
            accentOverride = accentOverride
        )
    }
}
