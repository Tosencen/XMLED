package com.led.sign.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.led.sign.model.LedConfig
import com.led.sign.model.ScrollDirection
import kotlinx.coroutines.delay

@Composable
fun LedSignView(
    config: LedConfig,
    modifier: Modifier = Modifier,
    isFullScreen: Boolean = false,
) {
    val density = LocalDensity.current
    val textColorArgb = config.textColorCompose().toArgb()
    val bgColor = config.bgColorCompose()

    // 字幕轮播：队列非空且开启时按间隔循环播放
    val rotationItems = remember(config.queue) { config.queue.filter { it.isNotBlank() } }
    var rotationIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(rotationItems, config.rotationEnabled, config.rotationInterval) {
        if (config.rotationEnabled && rotationItems.size > 1) {
            while (true) {
                delay((config.rotationInterval * 1000f).toLong().coerceAtLeast(500L))
                rotationIndex = (rotationIndex + 1) % rotationItems.size
            }
        }
    }
    val currentText = if (config.rotationEnabled && rotationItems.isNotEmpty()) {
        rotationItems[rotationIndex % rotationItems.size]
    } else {
        config.text
    }

    val lines = remember(currentText) { currentText.ifEmpty { " " }.split("\n") }
    val lineCount = lines.size.coerceAtLeast(1)

    // 屏幕可用高度（全屏预览为窗口高度，避免字号写死导致溢出）
    val windowSize = LocalWindowInfo.current.containerSize
    val availableHeight = windowSize.height.toFloat()

    val fontSizePx: Float = with(density) {
        if (isFullScreen) {
            // 用户字号作为相对强度，放大 2 倍；但所有行必须放进屏幕高度的 70%
            val desired = config.fontSize.dp.toPx() * 2f
            val maxByHeight = availableHeight * 0.7f / (lineCount * 1.3f)
            desired.coerceAtMost(maxByHeight).coerceAtLeast(12f)
        } else {
            config.fontSize.dp.toPx()
        }
    }

    val transition = rememberInfiniteTransition(label = "led")

    // 归一化进度 0→1 对应滚动一整个文本周期，避免超大 offset 与超长 duration
    val scrollDuration = (8_000f / config.scrollSpeed.coerceAtLeast(0.1f)).toInt().coerceAtLeast(400)
    // 按需启动动画：居中模式无滚动、闪烁关闭时不跑闪烁，避免常驻空转耗电
    val scrollProgress = if (config.scrollDirection != ScrollDirection.STOP) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(scrollDuration, easing = LinearEasing)),
            label = "scroll",
        ).value
    } else {
        0f
    }

    val alpha = if (config.blinkEnabled) {
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    (500f / config.blinkFrequency.coerceAtLeast(0.1f)).toInt().coerceAtLeast(50),
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "blink",
        ).value
    } else {
        1f
    }
    val brightness = config.brightness.coerceIn(0f, 1f)
    val dotSpacingPx = with(density) { config.dotSpacing.dp.toPx() }.coerceAtLeast(2f)
    val dotRadius = (dotSpacingPx * 0.3f).coerceAtLeast(1f)

    val textPaint = remember(fontSizePx, textColorArgb) {
        Paint().apply {
            color = textColorArgb
            textSize = fontSizePx
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(12f, 0f, 0f, textColorArgb)
        }
    }

    // 每帧 measureText 是浪费：按行预计算宽度，textSize / 颜色变化时才重算
    val lineWidths = remember(lines, fontSizePx, textColorArgb) {
        lines.map { textPaint.measureText(it) }
    }
    val maxLineWidth = lineWidths.maxOrNull() ?: 0f

    // 点阵背景按尺寸/密度/亮度缓存：参数不变时只生成一次，滚动帧直接复用
    val dotPattern = remember(dotSpacingPx, dotRadius, brightness) {
        DotPattern(dotSpacingPx, dotRadius, brightness)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawWithCache {
                val bitmap = dotPattern.bitmapFor(size.width.toInt(), size.height.toInt())
                onDrawBehind {
                    if (bitmap != null) drawImage(bitmap)
                }
            }
    ) {
        withTransform({
            val pivot = Offset(size.width / 2f, size.height / 2f)
            if (config.mirrorHorizontal) scale(-1f, 1f, pivot)
            if (config.mirrorVertical) scale(1f, -1f, pivot)
        }) {
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas

                textPaint.alpha = (alpha * brightness * 255f).toInt().coerceIn(0, 255)

                val lineHeight = fontSizePx * 1.3f
                val startY = (size.height - lines.size * lineHeight) / 2f + lineHeight * 0.8f

                native.save()
                native.clipRect(0f, 0f, size.width, size.height)

                when (config.scrollDirection) {
                    ScrollDirection.STOP -> lines.forEachIndexed { index, line ->
                        if (line.isNotEmpty()) {
                            // 静态模式：文字过宽时临时缩小，保证整行完整显示
                            val textWidth = lineWidths[index]
                            val originalSize = textPaint.textSize
                            if (textWidth > size.width * 0.95f) {
                                textPaint.textSize = originalSize * (size.width * 0.95f / textWidth)
                            }
                            native.drawText(
                                line,
                                (size.width - textPaint.measureText(line)) / 2f,
                                startY + index * lineHeight,
                                textPaint,
                            )
                            textPaint.textSize = originalSize
                        }
                    }

                    ScrollDirection.LEFT -> {
                        val totalWidth = maxLineWidth + 120f
                        lines.forEachIndexed { index, line ->
                            if (line.isNotEmpty()) {
                                var x = size.width - scrollProgress * totalWidth
                                val yPos = startY + index * lineHeight
                                while (x > -totalWidth) {
                                    native.drawText(line, x, yPos, textPaint)
                                    x -= totalWidth
                                }
                            }
                        }
                    }

                    ScrollDirection.RIGHT -> {
                        val totalWidth = maxLineWidth + 120f
                        lines.forEachIndexed { index, line ->
                            if (line.isNotEmpty()) {
                                var x = -lineWidths[index] + scrollProgress * totalWidth
                                val yPos = startY + index * lineHeight
                                while (x < size.width + totalWidth) {
                                    native.drawText(line, x, yPos, textPaint)
                                    x += totalWidth
                                }
                            }
                        }
                    }
                }

                native.restore()
            }
        }
    }
}

/** 点阵背景缓存：同一尺寸只创建一次 Android Bitmap，避免每帧绘制数十万个圆 */
private class DotPattern(
    private val spacing: Float,
    private val radius: Float,
    private val brightness: Float,
) {
    private var cachedWidth = 0
    private var cachedHeight = 0
    private var cachedBitmap: ImageBitmap? = null

    fun bitmapFor(width: Int, height: Int): ImageBitmap? {
        if (width <= 0 || height <= 0) return null
        if (cachedBitmap != null && width == cachedWidth && height == cachedHeight) {
            return cachedBitmap
        }
        val bitmap = android.graphics.Bitmap.createBitmap(
            width, height, android.graphics.Bitmap.Config.ARGB_8888,
        )
        val canvas = android.graphics.Canvas(bitmap)
        val paint = Paint().apply {
            val dotAlpha = (25 * brightness).toInt().coerceIn(0, 255)
            color = android.graphics.Color.argb(dotAlpha, 255, 255, 255)
            style = Paint.Style.FILL
        }
        var y = 0f
        while (y < height) {
            var x = 0f
            while (x < width) {
                canvas.drawCircle(x, y, radius, paint)
                x += spacing
            }
            y += spacing
        }
        cachedWidth = width
        cachedHeight = height
        cachedBitmap = bitmap.asImageBitmap()
        return cachedBitmap
    }
}
