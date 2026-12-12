package com.mirageforge.manager.ui.prism

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * MirageForge Prism 2.0 空间几何与物理动效常量体系：
 * - 严格遵循同心圆角定律：R_inner = max(8dp, R_outer - padding)
 * - 统一三组弹簧物理阻尼曲线（按压回弹 / 空间变形 / 底栏退避）
 * - 芯片平台品牌色标自动解析（Snapdragon / Dimensity / Tensor / Apple / Gaming / Exynos）
 */
object PrismTokens {
    val OuterRadius: Dp = 28.dp
    val CardPadding: Dp = 12.dp
    val InnerRadius: Dp = 16.dp
    val ChipRadius: Dp = 12.dp
    val BentoGap: Dp = 12.dp
    val ScreenHorizontalGutter: Dp = 16.dp
    val HeaderBaselinePadding: Dp = 24.dp

    val OuterShape = RoundedCornerShape(OuterRadius)
    val InnerShape = RoundedCornerShape(InnerRadius)
    val ChipShape = RoundedCornerShape(ChipRadius)

    fun concentricRadius(outer: Dp = OuterRadius, inset: Dp = CardPadding): Dp =
        (outer - inset).coerceAtLeast(8.dp)

    fun concentricShape(outer: Dp = OuterRadius, inset: Dp = CardPadding): RoundedCornerShape =
        RoundedCornerShape(concentricRadius(outer, inset))

    val PressSpring: SpringSpec<Float> = spring(dampingRatio = 0.68f, stiffness = 520f)
    val MorphSpring: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 380f)
    val DockSpring: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 460f)
    val RippleSpring: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 420f)
}

@Immutable
data class SiliconBrandSpec(
    val code: String,
    val familyName: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val defaultTopology: List<Int> // e.g. [1, 3, 4] for Prime + Perf + Eff
)

/**
 * 根据模板或宿主的品牌、型号与 SoC 字符串，自动匹配硅基芯片微架构色标与默认集群拓扑。
 */
fun resolveSiliconBrand(
    brand: String,
    socModel: String,
    hardware: String,
    fallbackAccent: Color
): SiliconBrandSpec {
    val hay = "$brand $socModel $hardware".lowercase()
    return when {
        hay.contains("snapdragon") || hay.contains("sm8") || hay.contains("sm7") || hay.contains("qcom") || hay.contains("oryon") ->
            SiliconBrandSpec(
                code = "SD",
                familyName = "Snapdragon",
                primaryColor = Color(0xFFE11D48),
                secondaryColor = Color(0xFFFB7185),
                defaultTopology = if (hay.contains("8750") || hay.contains("elite")) listOf(2, 6) else listOf(1, 3, 4)
            )

        hay.contains("dimensity") || hay.contains("mt6") || hay.contains("mediatek") ->
            SiliconBrandSpec(
                code = "DM",
                familyName = "Dimensity",
                primaryColor = Color(0xFF0284C7),
                secondaryColor = Color(0xFF38BDF8),
                defaultTopology = listOf(1, 3, 4)
            )

        hay.contains("tensor") || hay.contains("gs101") || hay.contains("gs201") || hay.contains("zuma") || hay.contains("pixel") || hay.contains("google") ->
            SiliconBrandSpec(
                code = "GS",
                familyName = "Tensor",
                primaryColor = Color(0xFF059669),
                secondaryColor = Color(0xFF34D399),
                defaultTopology = listOf(1, 3, 4)
            )

        hay.contains("apple") || hay.contains("iphone") || hay.contains("a18") || hay.contains("a17") || hay.contains("a19") ->
            SiliconBrandSpec(
                code = "AP",
                familyName = "Apple Silicon",
                primaryColor = Color(0xFF64748B),
                secondaryColor = Color(0xFF94A3B8),
                defaultTopology = listOf(2, 4)
            )

        hay.contains("rog") || hay.contains("redmagic") || hay.contains("nubia") || hay.contains("blackshark") ->
            SiliconBrandSpec(
                code = "GM",
                familyName = "Gaming Core",
                primaryColor = Color(0xFFD97706),
                secondaryColor = Color(0xFFFBBF24),
                defaultTopology = listOf(1, 3, 4)
            )

        hay.contains("exynos") || hay.contains("s5e") || hay.contains("samsung") ->
            SiliconBrandSpec(
                code = "EX",
                familyName = "Exynos",
                primaryColor = Color(0xFF4F46E5),
                secondaryColor = Color(0xFF818CF8),
                defaultTopology = listOf(1, 2, 3, 4)
            )

        hay.contains("kirin") || hay.contains("hisilicon") || hay.contains("huawei") ->
            SiliconBrandSpec(
                code = "KR",
                familyName = "Kirin",
                primaryColor = Color(0xFFDC2626),
                secondaryColor = Color(0xFFF87171),
                defaultTopology = listOf(1, 3, 4)
            )

        else ->
            SiliconBrandSpec(
                code = brand.trim().take(2).uppercase().ifBlank { "MF" },
                familyName = "Mirage Core",
                primaryColor = fallbackAccent,
                secondaryColor = fallbackAccent.copy(alpha = 0.72f),
                defaultTopology = listOf(1, 3, 4)
            )
    }
}
