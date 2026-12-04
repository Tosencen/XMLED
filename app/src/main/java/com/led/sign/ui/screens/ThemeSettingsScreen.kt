package com.led.sign.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.led.sign.R
import com.led.sign.ui.components.DiagonalMixedThemePreview
import com.led.sign.ui.components.ThemePreviewPanel
import com.led.sign.ui.components.ThemeSwatch
import com.led.sign.ui.theme.ContrastLevels
import com.led.sign.ui.theme.SeedColors
import com.led.sign.ui.theme.contrastLevelLabel

/** 外观模式：浅色 / 深色 / 跟随系统 */
enum class AppearanceMode { LIGHT, DARK, AUTO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsScreen(
    darkTheme: Boolean,
    followSystem: Boolean,
    seedColor: Color,
    contrastLevel: Float,
    dynamicColor: Boolean,
    onSeedColorChange: (Color) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onContrastLevelChange: (Float) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onFollowSystemChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val mode = when {
        followSystem -> AppearanceMode.AUTO
        darkTheme -> AppearanceMode.DARK
        else -> AppearanceMode.LIGHT
    }
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLowest

    // 系统返回键应回到主界面，而不是直接退出应用
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.theme_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = containerColor,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        containerColor = containerColor,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 外观模式：微缩 App 预览卡片
            SettingsGroup(stringResource(R.string.appearance)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    AppearanceMode.entries.forEach { option ->
                        AppearanceOption(
                            mode = option,
                            selected = mode == option,
                            seedColor = seedColor,
                            contrastLevel = contrastLevel,
                            onClick = {
                                when (option) {
                                    AppearanceMode.LIGHT -> {
                                        onDarkThemeChange(false)
                                    }
                                    AppearanceMode.DARK -> {
                                        onDarkThemeChange(true)
                                    }
                                    AppearanceMode.AUTO -> onFollowSystemChange(true)
                                }
                            },
                        )
                    }
                }
            }

            // 主题设置：动态颜色 + 对比度级别
            SettingsGroup(stringResource(R.string.theme_settings)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 0.dp,
                ) {
                    Column {
                        SettingsSwitchItem(
                            title = stringResource(R.string.dynamic_color),
                            description = stringResource(R.string.dynamic_color_hint),
                            checked = dynamicColor,
                            onCheckedChange = onDynamicColorChange,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        )
                        ContrastLevelSection(
                            contrastLevel = contrastLevel,
                            enabled = !dynamicColor,
                            onContrastLevelChange = onContrastLevelChange,
                        )
                    }
                }
            }

            // 主题配色：FlowRow + ColorButton
            Box(modifier = Modifier.alpha(if (dynamicColor) 0.5f else 1f)) {
                SettingsGroup(stringResource(R.string.theme_color)) {
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SeedColors.forEach { seed ->
                            ThemeSwatch(
                                color = seed.color,
                                nameRes = seed.nameRes,
                                selected = seed.color == seedColor,
                                enabled = !dynamicColor,
                                onClick = { onSeedColorChange(seed.color) },
                                modifier = Modifier.padding(4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 对比度级别：三档 SegmentedButton，仅保留这一处入口，避免与开关互相覆盖 */
@Composable
private fun ContrastLevelSection(
    contrastLevel: Float,
    enabled: Boolean,
    onContrastLevelChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.contrast_level),
            style = MaterialTheme.typography.titleSmall,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        )
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ContrastLevels.forEachIndexed { index, level ->
                SegmentedButton(
                    selected = contrastLevel == level,
                    onClick = { onContrastLevelChange(level) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, ContrastLevels.size),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(contrastLevelLabel(level))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.contrast_level_hint),
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(vertical = 8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        content()
    }
}

@Composable
private fun AppearanceOption(
    mode: AppearanceMode,
    selected: Boolean,
    seedColor: Color,
    contrastLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val previewModifier = Modifier
            .size(96.dp, 146.dp)
            .then(
                if (selected) {
                    Modifier.background(
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(14.dp),
                    ).padding(2.dp)
                } else {
                    Modifier
                },
            )
        Box(modifier = previewModifier) {
            when (mode) {
                AppearanceMode.LIGHT -> ThemePreviewPanel(seedColor, false, contrastLevel, Modifier.fillMaxSize())
                AppearanceMode.DARK -> ThemePreviewPanel(seedColor, true, contrastLevel, Modifier.fillMaxSize())
                AppearanceMode.AUTO -> DiagonalMixedThemePreview(seedColor, contrastLevel, Modifier.fillMaxSize())
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onClick, modifier = Modifier.size(48.dp))
            Text(
                text = when (mode) {
                    AppearanceMode.LIGHT -> stringResource(R.string.light)
                    AppearanceMode.DARK -> stringResource(R.string.dark)
                    AppearanceMode.AUTO -> stringResource(R.string.follow_system)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val switchInteractionSource = remember { MutableInteractionSource() }
    val listInteractionSource = remember { MutableInteractionSource() }

    val handleChange = { newValue: Boolean ->
        if (enabled) onCheckedChange(newValue)
    }

    ListItem(
        supportingContent = {
            Text(
                description,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                },
            )
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = handleChange,
                enabled = enabled,
                interactionSource = switchInteractionSource,
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                interactionSource = listInteractionSource,
                indication = null,
                onClick = { handleChange(!checked) },
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        content = {
            Text(
                title,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
        },
    )
}
