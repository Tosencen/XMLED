package com.led.sign.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.led.sign.R
import com.led.sign.data.AppSettings
import com.led.sign.model.LedConfig
import com.led.sign.ui.components.LedSignView
import com.led.sign.ui.state.MainUiState

private val EmojiList = listOf(
    "🎉", "✨", "❤️", "🔥", "💯", "⭐", "🎵", "🌟",
    "👍", "👋", "🚀", "💡", "🎯", "💪", "😊", "🎄",
    "😎", "🎶", "🎤", "📱", "💻", "🎮", "🌈", "⚡",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    onConfigChange: (LedConfig) -> Unit,
    onShowEmojiChange: (Boolean) -> Unit,
    onImportConfig: (LedConfig, AppSettings) -> Unit,
    onNavigateToTheme: () -> Unit,
) {
    val context = LocalContext.current
    val config = state.config
    var showSettings by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    // 为悬浮底栏留出空间，避免内容被遮挡
                    .padding(bottom = 96.dp)
                    // 手势导航条区域
                    .padding(WindowInsets.navigationBars.asPaddingValues()),
            ) {
            // LED 预览区
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                config.bgColorCompose(),
                                config.bgColorCompose().copy(alpha = 0.9f),
                            ),
                        ),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    // 真实 LED 渲染：点阵 / 滚动 / 镜像 / 闪烁 / 轮播所见即所得，
                    // 不再用静态 Text，避免预览与全屏实际效果不一致
                    val previewText =
                        config.text.ifEmpty { stringResource(R.string.preview_area) }
                    LedSignView(
                        config = config.copy(text = previewText),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // 文本输入与快捷插入
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    // 跟踪光标位置，让表情插入到光标处而不是固定追加到末尾
                    var fieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue(config.text, TextRange(config.text.length)))
                    }
                    LaunchedEffect(config.text) {
                        // 外部修改（导入配置等）时同步进来，光标移到末尾
                        if (fieldValue.text != config.text) {
                            fieldValue = TextFieldValue(config.text, TextRange(config.text.length))
                        }
                    }
                    OutlinedTextField(
                        value = fieldValue,
                        onValueChange = {
                            fieldValue = it
                            onConfigChange(config.copy(text = it.text))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.text_content)) },
                        placeholder = { Text(stringResource(R.string.text_placeholder)) },
                        minLines = 3,
                        maxLines = 6,
                        shape = MaterialTheme.shapes.medium,
                    )

                    fun insertAtCursor(emoji: String) {
                        val text = fieldValue.text
                        val start = fieldValue.selection.start.coerceIn(0, text.length)
                        val end = fieldValue.selection.end.coerceIn(start, text.length)
                        val newText = text.replaceRange(start, end, emoji)
                        val cursor = start + emoji.length
                        fieldValue = TextFieldValue(newText, TextRange(cursor, cursor))
                        onConfigChange(config.copy(text = newText))
                    }

                    if (state.settings.showEmoji) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.quick_insert),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EmojiList.forEach { emoji ->
                                val insertEmojiDesc = stringResource(R.string.insert_emoji, emoji)
                                Surface(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .semantics {
                                            contentDescription = insertEmojiDesc
                                        },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    onClick = { insertAtCursor(emoji) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 悬浮底栏：胶囊圆角 + 阴影，浮在内容之上
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(WindowInsets.navigationBars.asPaddingValues())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 8.dp,
            tonalElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(onClick = onNavigateToTheme) {
                    Icon(Icons.Filled.Palette, contentDescription = stringResource(R.string.theme))
                }
                FilledTonalIconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                }
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(context, PreviewActivity::class.java).apply {
                            putExtra(PreviewActivity.EXTRA_CONFIG, config)
                        }
                        context.startActivity(intent)
                    },
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.fullscreen_preview))
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            config = config,
            settings = state.settings,
            showEmoji = state.settings.showEmoji,
            onConfigChange = onConfigChange,
            onShowEmojiChange = onShowEmojiChange,
            onImport = onImportConfig,
            onDismiss = { showSettings = false },
        )
    }

}
