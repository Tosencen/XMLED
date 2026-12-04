package com.led.sign.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.led.sign.ui.theme.hct.Cam
import com.led.sign.ui.theme.hct.HctSolver

/**
 * Material 3 规范的 HCT 色调调色板。
 * 固定色相与色度，按 tone (0..100) 生成感知均匀的颜色。
 */
class TonalPalette private constructor(
    private val hue: Double,
    private val chroma: Double,
) {
    private val cache = mutableMapOf<Int, Color>()

    fun tone(tone: Int): Color = cache.getOrPut(tone) {
        Color(HctSolver.solveToInt(hue, chroma, tone.toDouble()))
    }

    companion object {
        fun fromInt(argb: Int): TonalPalette {
            val cam = Cam.fromInt(argb)
            return TonalPalette(cam.hue.toDouble(), cam.chroma.toDouble())
        }

        fun of(hue: Double, chroma: Double): TonalPalette = TonalPalette(hue, chroma)
    }
}

/** MD3 的 5 组调色板 + error */
data class Palettes(
    val primary: TonalPalette,
    val secondary: TonalPalette,
    val tertiary: TonalPalette,
    val neutral: TonalPalette,
    val neutralVariant: TonalPalette,
    val error: TonalPalette,
) {
    companion object {
        fun fromSeed(seed: Color): Palettes {
            // 必须用 Compose 官方的 toArgb()：手写 (a shl 24) or (r shl 16) ... 会因
            // shl/or 同为中缀函数且左结合而算错，导致部分种子色 hue 偏移、色板串色。
            val cam = Cam.fromInt(seed.toArgb())
            val hue = cam.hue.toDouble()
            val chroma = cam.chroma.toDouble()
            return Palettes(
                primary = TonalPalette.of(hue, chroma.coerceAtLeast(36.0)),
                secondary = TonalPalette.of(hue, 16.0),
                tertiary = TonalPalette.of((hue + 60.0) % 360.0, 24.0),
                neutral = TonalPalette.of(hue, 6.0),
                neutralVariant = TonalPalette.of(hue, 8.0),
                error = TonalPalette.of(25.0, 84.0),
            )
        }
    }
}

/**
 * 按 MD3 scheme 的 tone 映射生成 ColorScheme。
 * contrastLevel: 0 = 标准, 0.5 = 中对比, 1 = 高对比。
 */
fun colorSchemeFromSeed(
    seed: Color,
    darkTheme: Boolean,
    contrastLevel: Float = 0f,
): ColorScheme {
    val p = Palettes.fromSeed(seed)
    val level = contrastLevel.coerceIn(0f, 1f)

    /**
     * on* / outline 系列的颜色选择。
     * standard = 标准对比度下的 tone，high = 高对比度（level >= 1f）下的 tone。
     */
    fun onTone(standard: Int, high: Int): Int = if (level >= 1f) high else standard

    val base = if (darkTheme) darkColorScheme() else lightColorScheme()

    return if (darkTheme) {
        base.copy(
            primary = p.primary.tone(80),
            onPrimary = p.primary.tone(onTone(20, 0)),
            primaryContainer = p.primary.tone(30),
            onPrimaryContainer = p.primary.tone(onTone(90, 100)),
            secondary = p.secondary.tone(80),
            onSecondary = p.secondary.tone(onTone(20, 0)),
            secondaryContainer = p.secondary.tone(30),
            onSecondaryContainer = p.secondary.tone(onTone(90, 100)),
            tertiary = p.tertiary.tone(80),
            onTertiary = p.tertiary.tone(onTone(20, 0)),
            tertiaryContainer = p.tertiary.tone(30),
            onTertiaryContainer = p.tertiary.tone(onTone(90, 100)),
            error = p.error.tone(80),
            onError = p.error.tone(onTone(20, 0)),
            errorContainer = p.error.tone(30),
            onErrorContainer = p.error.tone(onTone(90, 100)),
            background = p.neutral.tone(if (level >= 1f) 0 else 6),
            onBackground = p.neutral.tone(onTone(90, 100)),
            surface = p.neutral.tone(if (level >= 1f) 0 else 6),
            onSurface = p.neutral.tone(onTone(90, 100)),
            surfaceVariant = p.neutralVariant.tone(30),
            onSurfaceVariant = p.neutralVariant.tone(onTone(80, 100)),
            outline = p.neutralVariant.tone(
                if (level >= 1f) 90 else if (level >= 0.5f) 80 else 60
            ),
            outlineVariant = p.neutralVariant.tone(30),
            surfaceContainerLowest = p.neutral.tone(4),
            surfaceContainerLow = p.neutral.tone(10),
            surfaceContainer = p.neutral.tone(12),
            surfaceContainerHigh = p.neutral.tone(17),
            surfaceContainerHighest = p.neutral.tone(22),
            surfaceDim = p.neutral.tone(6),
            surfaceBright = p.neutral.tone(24),
            inverseSurface = p.neutral.tone(90),
            inverseOnSurface = p.neutral.tone(20),
            inversePrimary = p.primary.tone(40),
            surfaceTint = p.primary.tone(80),
            scrim = Color.Black,
            primaryFixed = p.primary.tone(90),
            primaryFixedDim = p.primary.tone(80),
            onPrimaryFixed = p.primary.tone(10),
            onPrimaryFixedVariant = p.primary.tone(30),
            secondaryFixed = p.secondary.tone(90),
            secondaryFixedDim = p.secondary.tone(80),
            onSecondaryFixed = p.secondary.tone(10),
            onSecondaryFixedVariant = p.secondary.tone(30),
            tertiaryFixed = p.tertiary.tone(90),
            tertiaryFixedDim = p.tertiary.tone(80),
            onTertiaryFixed = p.tertiary.tone(10),
            onTertiaryFixedVariant = p.tertiary.tone(30),
        )
    } else {
        base.copy(
            primary = p.primary.tone(40),
            onPrimary = p.primary.tone(onTone(100, 100)),
            primaryContainer = p.primary.tone(90),
            onPrimaryContainer = p.primary.tone(onTone(10, 0)),
            secondary = p.secondary.tone(40),
            onSecondary = p.secondary.tone(onTone(100, 100)),
            secondaryContainer = p.secondary.tone(90),
            onSecondaryContainer = p.secondary.tone(onTone(10, 0)),
            tertiary = p.tertiary.tone(40),
            onTertiary = p.tertiary.tone(onTone(100, 100)),
            tertiaryContainer = p.tertiary.tone(90),
            onTertiaryContainer = p.tertiary.tone(onTone(10, 0)),
            error = p.error.tone(40),
            onError = p.error.tone(onTone(100, 100)),
            errorContainer = p.error.tone(90),
            onErrorContainer = p.error.tone(onTone(10, 0)),
            background = p.neutral.tone(if (level >= 1f) 100 else 98),
            onBackground = p.neutral.tone(onTone(10, 0)),
            surface = p.neutral.tone(if (level >= 1f) 100 else 98),
            onSurface = p.neutral.tone(onTone(10, 0)),
            surfaceVariant = p.neutralVariant.tone(90),
            onSurfaceVariant = p.neutralVariant.tone(onTone(30, 0)),
            outline = p.neutralVariant.tone(
                if (level >= 1f) 0 else if (level >= 0.5f) 30 else 50
            ),
            outlineVariant = p.neutralVariant.tone(80),
            surfaceContainerLowest = p.neutral.tone(100),
            surfaceContainerLow = p.neutral.tone(96),
            surfaceContainer = p.neutral.tone(94),
            surfaceContainerHigh = p.neutral.tone(92),
            surfaceContainerHighest = p.neutral.tone(90),
            surfaceDim = p.neutral.tone(87),
            surfaceBright = p.neutral.tone(98),
            inverseSurface = p.neutral.tone(20),
            inverseOnSurface = p.neutral.tone(95),
            inversePrimary = p.primary.tone(80),
            surfaceTint = p.primary.tone(40),
            scrim = Color.Black,
            primaryFixed = p.primary.tone(90),
            primaryFixedDim = p.primary.tone(80),
            onPrimaryFixed = p.primary.tone(10),
            onPrimaryFixedVariant = p.primary.tone(30),
            secondaryFixed = p.secondary.tone(90),
            secondaryFixedDim = p.secondary.tone(80),
            onSecondaryFixed = p.secondary.tone(10),
            onSecondaryFixedVariant = p.secondary.tone(30),
            tertiaryFixed = p.tertiary.tone(90),
            tertiaryFixedDim = p.tertiary.tone(80),
            onTertiaryFixed = p.tertiary.tone(10),
            onTertiaryFixedVariant = p.tertiary.tone(30),
        )
    }
}
