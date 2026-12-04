package com.led.sign.model

import android.os.Parcelable
import androidx.compose.ui.graphics.Color
import kotlinx.parcelize.Parcelize

enum class ScrollDirection {
    LEFT, RIGHT, STOP
}

@Parcelize
data class LedConfig(
    val text: String = DEFAULT_TEXT,
    val textColor: Int = DEFAULT_TEXT_COLOR,
    val bgColor: Int = DEFAULT_BG_COLOR,
    val fontSize: Float = DEFAULT_FONT_SIZE,
    val scrollSpeed: Float = DEFAULT_SCROLL_SPEED,
    val scrollDirection: ScrollDirection = DEFAULT_SCROLL_DIRECTION,
    val blinkEnabled: Boolean = DEFAULT_BLINK_ENABLED,
    val blinkFrequency: Float = DEFAULT_BLINK_FREQUENCY,
    /** 字幕队列：多行轮播时按顺序循环播放 */
    val queue: List<String> = emptyList(),
    /** 是否自动轮播字幕队列 */
    val rotationEnabled: Boolean = DEFAULT_ROTATION_ENABLED,
    /** 轮播间隔（秒） */
    val rotationInterval: Float = DEFAULT_ROTATION_INTERVAL,
    /** 点阵间距（dp），越小点越密 */
    val dotSpacing: Float = DEFAULT_DOT_SPACING,
    /** LED 亮度（0~1） */
    val brightness: Float = DEFAULT_BRIGHTNESS,
    /** 水平镜像（LED 屏物理装反时使用） */
    val mirrorHorizontal: Boolean = DEFAULT_MIRROR_HORIZONTAL,
    /** 垂直镜像 */
    val mirrorVertical: Boolean = DEFAULT_MIRROR_VERTICAL,
) : Parcelable {
    fun textColorCompose(): Color = Color(textColor)
    fun bgColorCompose(): Color = Color(bgColor)

    companion object {
        const val DEFAULT_TEXT = "Hello LED!"
        val DEFAULT_TEXT_COLOR = 0xFF00FF00.toInt()
        val DEFAULT_BG_COLOR = 0xFF1A1A2E.toInt()
        const val DEFAULT_FONT_SIZE = 48f
        const val DEFAULT_SCROLL_SPEED = 1f
        val DEFAULT_SCROLL_DIRECTION = ScrollDirection.LEFT
        const val DEFAULT_BLINK_ENABLED = false
        const val DEFAULT_BLINK_FREQUENCY = 1f
        const val DEFAULT_ROTATION_ENABLED = false
        const val DEFAULT_ROTATION_INTERVAL = 5f
        const val DEFAULT_DOT_SPACING = 2.5f
        const val DEFAULT_BRIGHTNESS = 1f
        const val DEFAULT_MIRROR_HORIZONTAL = false
        const val DEFAULT_MIRROR_VERTICAL = false
    }
}
