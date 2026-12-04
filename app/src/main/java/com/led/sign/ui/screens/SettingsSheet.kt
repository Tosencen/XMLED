package com.led.sign.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.led.sign.BuildConfig
import com.led.sign.R
import com.led.sign.data.AppSettings
import com.led.sign.data.ConfigTransfer
import com.led.sign.model.LedConfig
import com.led.sign.model.ScrollDirection
import com.led.sign.ui.components.LabeledSlider
import com.led.sign.ui.theme.BgColors
import com.led.sign.ui.theme.TextColors
import com.led.sign.ui.theme.onColor
import com.led.sign.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    config: LedConfig,
    settings: AppSettings,
    showEmoji: Boolean,
    onConfigChange: (LedConfig) -> Unit,
    onShowEmojiChange: (Boolean) -> Unit,
    onImport: (LedConfig, AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    // 用 Activity 的 lifecycleScope：关闭底部弹窗不会中断导入 / 更新下载
    val scope = LocalLifecycleOwner.current.lifecycleScope
    var isChecking by remember { mutableStateOf(false) }
    var updateMessage by remember { mutableStateOf("") }
    var transferMessage by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("无法写入文件")
                    stream.use { it.write(ConfigTransfer.toJson(config, settings).toByteArray()) }
                }
            }
            transferMessage = if (result.isSuccess) {
                context.getString(R.string.export_success)
            } else {
                context.getString(R.string.export_failed, result.exceptionOrNull()?.message.orEmpty())
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("无法读取文件")
                    val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
                    ConfigTransfer.fromJson(text) ?: error("配置格式不正确")
                }
            }
            result.fold(
                onSuccess = { (newConfig, newSettings) ->
                    onImport(newConfig, newSettings)
                    transferMessage = context.getString(R.string.import_success)
                },
                onFailure = {
                    transferMessage = context.getString(R.string.import_failed, it.message.orEmpty())
                },
            )
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            SectionTitle(stringResource(R.string.scroll_settings))

            Text(stringResource(R.string.scroll_direction), style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ScrollDirection.entries.forEachIndexed { index, direction ->
                    SegmentedButton(
                        selected = config.scrollDirection == direction,
                        onClick = { onConfigChange(config.copy(scrollDirection = direction)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ScrollDirection.entries.size,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(direction.label())
                    }
                }
            }

            LabeledSlider(
                label = stringResource(R.string.scroll_speed),
                value = config.scrollSpeed,
                valueText = stringResource(R.string.speed_value, config.scrollSpeed),
                onValueChange = { onConfigChange(config.copy(scrollSpeed = it)) },
                valueRange = 0.5f..10f,
                steps = 18,
            )

            ListItem(
                leadingContent = {
                    Icon(Icons.Filled.FlashOn, contentDescription = null)
                },
                trailingContent = {
                    Switch(
                        checked = config.blinkEnabled,
                        onCheckedChange = { onConfigChange(config.copy(blinkEnabled = it)) },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                content = { Text(stringResource(R.string.blink)) },
            )

            if (config.blinkEnabled) {
                LabeledSlider(
                    label = stringResource(R.string.blink_frequency),
                    value = config.blinkFrequency,
                    valueText = stringResource(R.string.frequency_value, config.blinkFrequency),
                    onValueChange = { onConfigChange(config.copy(blinkFrequency = it)) },
                    valueRange = 0.2f..5f,
                    steps = 23,
                )
            }

            HorizontalDivider()
            SectionTitle(stringResource(R.string.font_settings))

            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = {
                        onConfigChange(config.copy(fontSize = (config.fontSize - 4f).coerceAtLeast(16f)))
                    },
                    enabled = config.fontSize > 16f,
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease_font))
                }
                LabeledSlider(
                    label = stringResource(R.string.font_size),
                    value = config.fontSize,
                    valueText = stringResource(R.string.font_size_value, config.fontSize.toInt()),
                    onValueChange = { onConfigChange(config.copy(fontSize = it)) },
                    valueRange = 16f..200f,
                    steps = 45,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                FilledTonalIconButton(
                    onClick = {
                        onConfigChange(config.copy(fontSize = (config.fontSize + 4f).coerceAtMost(200f)))
                    },
                    enabled = config.fontSize < 200f,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase_font))
                }
            }

            HorizontalDivider()
            SectionTitle(stringResource(R.string.color_settings))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = config.bgColorCompose()),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = config.text.ifEmpty { stringResource(R.string.led_preview) },
                        color = config.textColorCompose(),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Text(stringResource(R.string.text_color), style = MaterialTheme.typography.labelLarge)
            ColorPicker(
                colors = TextColors,
                selected = config.textColor,
                labelRes = R.string.select_text_color,
                onSelect = { onConfigChange(config.copy(textColor = it)) },
            )

            Text(stringResource(R.string.background_color), style = MaterialTheme.typography.labelLarge)
            ColorPicker(
                colors = BgColors,
                selected = config.bgColor,
                labelRes = R.string.select_background_color,
                onSelect = { onConfigChange(config.copy(bgColor = it)) },
            )

            HorizontalDivider()
            SectionTitle(stringResource(R.string.rotation_settings))

            ListItem(
                leadingContent = {
                    Icon(Icons.Filled.FlashOn, contentDescription = null)
                },
                trailingContent = {
                    Switch(
                        checked = config.rotationEnabled,
                        onCheckedChange = { onConfigChange(config.copy(rotationEnabled = it)) },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                content = { Text(stringResource(R.string.rotation_enable)) },
            )

            if (config.rotationEnabled) {
                LabeledSlider(
                    label = stringResource(R.string.rotation_interval),
                    value = config.rotationInterval,
                    valueText = stringResource(R.string.seconds_value, config.rotationInterval),
                    onValueChange = { onConfigChange(config.copy(rotationInterval = it)) },
                    valueRange = 1f..60f,
                    steps = 58,
                )
            }

            SubtitleQueueEditor(
                config = config,
                onConfigChange = onConfigChange,
            )

            HorizontalDivider()
            SectionTitle(stringResource(R.string.display_settings))

            LabeledSlider(
                label = stringResource(R.string.brightness),
                value = config.brightness,
                valueText = stringResource(R.string.percent_value, (config.brightness * 100).toInt()),
                onValueChange = { onConfigChange(config.copy(brightness = it)) },
                valueRange = 0.1f..1f,
                steps = 8,
            )

            LabeledSlider(
                label = stringResource(R.string.dot_spacing),
                value = config.dotSpacing,
                valueText = stringResource(R.string.dot_spacing_value, config.dotSpacing),
                onValueChange = { onConfigChange(config.copy(dotSpacing = it)) },
                valueRange = 1f..10f,
                steps = 8,
            )

            ListItem(
                leadingContent = {
                    Icon(Icons.Filled.Flip, contentDescription = null)
                },
                trailingContent = {
                    Switch(
                        checked = config.mirrorHorizontal,
                        onCheckedChange = { onConfigChange(config.copy(mirrorHorizontal = it)) },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                content = { Text(stringResource(R.string.mirror_horizontal)) },
            )

            ListItem(
                leadingContent = {
                    Icon(Icons.Filled.Flip, contentDescription = null)
                },
                trailingContent = {
                    Switch(
                        checked = config.mirrorVertical,
                        onCheckedChange = { onConfigChange(config.copy(mirrorVertical = it)) },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                content = { Text(stringResource(R.string.mirror_vertical)) },
            )

            HorizontalDivider()

            ListItem(
                leadingContent = {
                    Icon(Icons.Filled.EmojiEmotions, contentDescription = null)
                },
                trailingContent = {
                    Switch(checked = showEmoji, onCheckedChange = onShowEmojiChange)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                content = { Text(stringResource(R.string.show_emoji_shortcuts)) },
            )

            HorizontalDivider()
            SectionTitle(stringResource(R.string.import_export))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        exportLauncher.launch("xmled-config.json")
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.export_config))
                }
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.import_config))
                }
            }

            if (transferMessage.isNotEmpty()) {
                Text(
                    transferMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.version_info, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/Tosencen/XMLED"),
                        )
                        context.startActivity(intent)
                    },
                ) {
                    Text(stringResource(R.string.github))
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (isChecking) return@Button
                        isChecking = true
                        updateMessage = ""
                        scope.launch {
                            val result = UpdateChecker.checkUpdate()
                            val update = result.getOrNull()
                            when {
                                result.isFailure -> updateMessage = context.getString(
                                    R.string.update_check_failed,
                                    result.exceptionOrNull()?.message.orEmpty(),
                                )
                                update == null -> updateMessage = context.getString(R.string.update_latest)
                                else -> {
                                    if (!UpdateChecker.ensureInstallPermission(context)) {
                                        // 已拉起"安装未知应用"设置页，授权后需重新检查更新
                                        updateMessage =
                                            context.getString(R.string.update_need_permission)
                                    } else {
                                        updateMessage =
                                            context.getString(R.string.update_found, update.version)
                                        val downloadResult =
                                            UpdateChecker.downloadAndInstall(context, update.downloadUrl)
                                        downloadResult.exceptionOrNull()?.let { error ->
                                            updateMessage = context.getString(
                                                R.string.update_download_failed,
                                                error.message.orEmpty(),
                                            )
                                        }
                                    }
                                }
                            }
                            isChecking = false
                        }
                    },
                    enabled = !isChecking,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.check_update))
                }

                if (updateMessage.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        updateMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** 字幕队列编辑器：一行一条字幕，编辑时保留原始文本以便正常换行输入 */
@Composable
private fun SubtitleQueueEditor(
    config: LedConfig,
    onConfigChange: (LedConfig) -> Unit,
) {
    var editedText by remember { mutableStateOf<String?>(null) }
    val rawText = editedText ?: config.queue.joinToString("\n")
    val queue = remember(rawText) {
        rawText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    LaunchedEffect(queue) {
        if (queue != config.queue) {
            onConfigChange(config.copy(queue = queue))
        }
    }
    OutlinedTextField(
        value = rawText,
        onValueChange = { editedText = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.subtitle_queue)) },
        placeholder = { Text(stringResource(R.string.subtitle_queue_hint)) },
        supportingText = {
            Text(stringResource(R.string.queue_count, queue.size))
        },
        minLines = 2,
        maxLines = 5,
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun ScrollDirection.label(): String = when (this) {
    ScrollDirection.LEFT -> stringResource(R.string.scroll_left)
    ScrollDirection.RIGHT -> stringResource(R.string.scroll_right)
    ScrollDirection.STOP -> stringResource(R.string.scroll_stop)
}

@Composable
private fun ColorPicker(
    colors: List<Color>,
    selected: Int,
    @StringRes labelRes: Int,
    onSelect: (Int) -> Unit,
) {
    val label = stringResource(labelRes)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(colors) { color ->
            val argb = color.toArgb()
            val isSelected = argb == selected
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = label },
                shape = CircleShape,
                color = color,
                onClick = { onSelect(argb) },
                border = if (isSelected) {
                    BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = color.onColor(),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
