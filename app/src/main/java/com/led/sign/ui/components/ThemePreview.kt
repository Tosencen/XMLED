package com.led.sign.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.led.sign.ui.theme.colorSchemeFromSeed

/**
 * 微缩 App 界面预览：用真实 MD3 配色渲染一个迷你界面缩略图。
 * 让用户在切换外观模式前就能直观看到浅色/深色的实际效果。
 */
@Composable
fun ThemePreviewPanel(
    seedColor: Color,
    isDark: Boolean,
    contrastLevel: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val scheme = colorSchemeFromSeed(seedColor, isDark, contrastLevel)
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.background, RoundedCornerShape(9.dp)),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.padding(5.dp).fillMaxWidth().weight(1f),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                ) {
                    Row {
                        Box(
                            Modifier.width(18.dp).height(32.dp).background(
                                scheme.primary,
                                RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp),
                            ),
                        )
                        Box(Modifier.width(18.dp).height(32.dp).background(scheme.tertiary))
                        Box(
                            Modifier.width(18.dp).height(32.dp).background(
                                scheme.secondary,
                                RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp),
                            ),
                        )
                    }
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Box(Modifier.width(56.dp).height(8.dp).background(scheme.primaryContainer, CircleShape))
                        Box(Modifier.width(42.dp).height(8.dp).background(scheme.secondaryContainer, CircleShape))
                        Box(Modifier.width(72.dp).height(8.dp).background(scheme.tertiaryContainer, CircleShape))
                    }
                }
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .background(scheme.surfaceContainer, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.size(18.dp).background(scheme.primary, CircleShape))
                    Box(Modifier.weight(1f).height(18.dp).background(scheme.primaryContainer, CircleShape))
                }
            }
        }
    }
}

/** 对角混合预览：左上一半浅色，右下一半深色，用于"跟随系统"选项 */
@Composable
fun DiagonalMixedThemePreview(
    seedColor: Color,
    contrastLevel: Float = 0f,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        ThemePreviewPanel(
            seedColor,
            isDark = false,
            contrastLevel,
            Modifier.fillMaxSize().clip(TopLeftDiagonalShape),
        )
        ThemePreviewPanel(
            seedColor,
            isDark = true,
            contrastLevel,
            Modifier.fillMaxSize().clip(BottomRightDiagonalShape),
        )
    }
}

private object TopLeftDiagonalShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(0f, size.height)
                close()
            },
        )
}

private object BottomRightDiagonalShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(
            Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            },
        )
}
