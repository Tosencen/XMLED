package com.led.sign.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.led.sign.R

/**
 * 应用内可选的 MD3 种子色（seed color），取自 Material 官方 tonal palette 标准色。
 * 名称统一走字符串资源，便于无障碍朗读与后续国际化。
 */
data class SeedColor(
    val color: Color,
    @StringRes val nameRes: Int,
)

val SeedColors = listOf(
    SeedColor(Color(0xFF006D3E), R.string.seed_green),
    SeedColor(Color(0xFF0061A4), R.string.seed_blue),
    SeedColor(Color(0xFF904D00), R.string.seed_orange),
    SeedColor(Color(0xFFBA1A1A), R.string.seed_red),
    SeedColor(Color(0xFF6750A4), R.string.seed_purple),
    SeedColor(Color(0xFF006A6A), R.string.seed_teal),
    SeedColor(Color(0xFF3F5AA9), R.string.seed_indigo),
    SeedColor(Color(0xFF8C4D1A), R.string.seed_brown),
    SeedColor(Color(0xFF386A20), R.string.seed_jade),
    SeedColor(Color(0xFF8B4586), R.string.seed_magenta),
    SeedColor(Color(0xFF006590), R.string.seed_sky),
    SeedColor(Color(0xFF7D5700), R.string.seed_gold),
)

/** 取种子色对应的名称资源 id */
fun seedNameRes(color: Color): Int =
    SeedColors.firstOrNull { it.color == color }?.nameRes ?: R.string.seed_green

val TextColors = listOf(
    Color(0xFFFF0000), Color(0xFF00FF00), Color(0xFF0000FF),
    Color(0xFFFFFF00), Color(0xFFFF00FF), Color(0xFF00FFFF),
    Color(0xFFFFFFFF), Color(0xFFFF8C00), Color(0xFFFF69B4),
    Color(0xFF7B68EE), Color(0xFF808080),
)

val BgColors = listOf(
    Color(0xFF000000), Color(0xFF1A1A2E), Color(0xFF16213E),
    Color(0xFF0F3460), Color(0xFF533483), Color(0xFFE94560),
    Color(0xFF2D2D2D), Color(0xFFF5F5F5), Color(0xFF0D7377),
    Color(0xFF14BDAC), Color(0xFF4A148C),
)

val LedDefaultText = Color(0xFF00FF00)
val LedDefaultBg = Color(0xFF1A1A2E)

/** 对比度级别：0 = 标准, 0.5 = 中, 1 = 高 */
val ContrastLevels = listOf(0f, 0.5f, 1f)

fun contrastLevelLabel(level: Float): String = when (level) {
    1f -> "高"
    0.5f -> "中"
    else -> "标准"
}

/** 依据 WCAG 相对亮度为色块选择可读前景色 */
private fun Color.relativeLuminance(): Float {
    fun channel(c: Float) = if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

private fun Float.pow(exponent: Float): Float = Math.pow(this.toDouble(), exponent.toDouble()).toFloat()

/** 返回在当前色块上保证可读的前景色 */
fun Color.onColor(): Color = if (relativeLuminance() > 0.18f) Color.Black else Color.White
