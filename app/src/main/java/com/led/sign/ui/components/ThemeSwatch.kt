package com.led.sign.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.led.sign.R
import com.led.sign.ui.theme.hct.Cam
import com.led.sign.ui.theme.hct.HctSolver

/**
 * 主题色块按钮。
 * 方形圆角容器 + 圆形主色 + 左下浅色/右下深色块 + 动画选中态。
 * 三色调由 HCT 色彩空间按固定 tone (80/90/60) 生成，保证感知均匀；
 * 色相与色度直接取自种子色本身，与全局主题色板完全一致。
 */
@Composable
fun ThemeSwatch(
    color: Color,
    @StringRes nameRes: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.5f
    val containerSize by animateDpAsState(if (selected) 28.dp else 0.dp)
    val iconSize by animateDpAsState(if (selected) 16.dp else 0.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val name = stringResource(R.string.select_theme_color, stringResource(nameRes))

    val cam = remember(color) { Cam.fromInt(color.toArgb()) }
    val hue = cam.hue.toDouble()
    val chroma = cam.chroma.toDouble().coerceAtLeast(36.0)
    val main = remember(hue, chroma) { Color(HctSolver.solveToInt(hue, chroma, 80.0)) }
    val light = remember(hue, chroma) { Color(HctSolver.solveToInt(hue, chroma, 90.0)) }
    val dark = remember(hue, chroma) { Color(HctSolver.solveToInt(hue, chroma, 60.0)) }

    Surface(
        modifier = modifier
            .sizeIn(maxHeight = 80.dp, maxWidth = 80.dp, minHeight = 64.dp, minWidth = 64.dp)
            .aspectRatio(1f)
            .alpha(alpha)
            .semantics { contentDescription = name }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(main),
            ) {
                Surface(
                    color = light,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomStart).size(24.dp),
                ) {}
                Surface(
                    color = dark,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomEnd).size(24.dp),
                ) {}
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(containerSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(iconSize),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}
