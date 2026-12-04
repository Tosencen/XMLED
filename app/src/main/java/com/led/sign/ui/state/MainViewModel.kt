package com.led.sign.ui.state

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.led.sign.data.AppSettings
import com.led.sign.data.LedPreferences
import com.led.sign.model.LedConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

data class MainUiState(
    val config: LedConfig = LedConfig(),
    val settings: AppSettings = AppSettings(),
) {
    val seedColor: Color get() = Color(settings.seedColor)
}

/** 持有界面状态并串行落盘，避免配置变更丢失状态与偏好无法恢复的问题 */
class MainViewModel(private val preferences: LedPreferences) : ViewModel() {

    /** 启动占位配置：先显示空内容，DataStore 加载完成后再替换，避免闪现默认文案 */
    private val placeholderConfig = LedConfig(text = "")

    private val _config = MutableStateFlow(placeholderConfig)
    private val _settings = MutableStateFlow(AppSettings())

    val uiState: StateFlow<MainUiState> = combine(_config, _settings) { config, settings ->
        MainUiState(config, settings)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState(config = placeholderConfig))

    /** 最近一次已写入 DataStore 的配置，用于判断本次变更类型；null 表示首次加载尚未完成 */
    private var lastPersisted: LedConfig? = null
    /** 待合并写入的配置（文本输入防抖），null 表示没有挂起的写入 */
    private var pendingConfig: LedConfig? = null
    private var configSaveJob: Job? = null

    init {
        // 只在启动时读一次持久化数据，之后以内存状态为准。
        // 若持续 collect，DataStore 的写入回执会把用户刚输入的内容覆盖成旧值。
        viewModelScope.launch {
            val saved = preferences.configFlow.first()
            if (_config.value == placeholderConfig) _config.value = saved
            lastPersisted = _config.value
        }
        viewModelScope.launch {
            val saved = preferences.settingsFlow.first()
            if (_settings.value == AppSettings()) _settings.value = saved
        }
    }

    fun updateConfig(config: LedConfig) {
        _config.value = config
        val persisted = lastPersisted
        if (config == persisted) {
            // 内容与已落盘一致（例如输入后又删回原文）：作废可能挂起的文本写入
            configSaveJob?.cancel()
            pendingConfig = null
            return
        }
        // 仅与上次落盘的配置相差 text 字段时才走防抖；首次加载完成前直接落盘，避免与加载竞态
        val onlyTextChanged = persisted != null && config.copy(text = persisted.text) == persisted
        if (onlyTextChanged) {
            // 仅文本变化：合并写入，避免每次按键都触发一次磁盘 IO
            pendingConfig = config
            configSaveJob?.cancel()
            configSaveJob = viewModelScope.launch {
                delay(300)
                flushPendingConfig()
            }
        } else {
            // 参数变化：立即落盘，并顺带把待写入的文本一起带过去
            configSaveJob?.cancel()
            pendingConfig = null
            lastPersisted = config
            persist { preferences.saveConfig(config) }
        }
    }

    fun setSeedColor(color: Color) {
        val argb = color.toArgb()
        _settings.update { it.copy(seedColor = argb) }
        persist { preferences.saveSeedColor(argb) }
    }

    fun setDynamicColor(enabled: Boolean) {
        _settings.update { it.copy(dynamicColor = enabled) }
        persist { preferences.saveDynamicColor(enabled) }
    }

    fun setContrastLevel(level: Float) {
        _settings.update { it.copy(contrastLevel = level) }
        persist { preferences.saveContrastLevel(level) }
    }

    fun setShowEmoji(enabled: Boolean) {
        _settings.update { it.copy(showEmoji = enabled) }
        persist { preferences.saveShowEmoji(enabled) }
    }

    fun setDarkTheme(isDark: Boolean) {
        _settings.update { it.copy(darkTheme = isDark, followSystem = false) }
        persist { preferences.saveDarkTheme(isDark) }
    }

    fun setFollowSystem(follow: Boolean) {
        _settings.update { it.copy(followSystem = follow) }
        persist { preferences.saveFollowSystem(follow) }
    }

    /** 应用导入的配置（显示参数 + 界面偏好） */
    fun applyImported(config: LedConfig, settings: AppSettings) {
        // 导入会整体覆盖当前配置，先作废挂起的防抖写入
        configSaveJob?.cancel()
        pendingConfig = null
        lastPersisted = config
        _config.value = config
        _settings.value = settings
        persist { preferences.saveImported(config, settings) }
    }

    override fun onCleared() {
        // 进程收尾前补写最后一次输入，避免丢掉最后几个字
        val pending = pendingConfig
        pendingConfig = null
        if (pending != null) {
            runBlocking {
                withTimeoutOrNull(500) { preferences.saveConfig(pending) }
            }
        }
        super.onCleared()
    }

    private suspend fun flushPendingConfig() {
        val toSave = pendingConfig ?: return
        pendingConfig = null
        lastPersisted = toSave
        preferences.saveConfig(toSave)
    }

    private fun persist(block: suspend () -> Unit) {
        // Main.immediate 保证多次更新按调用顺序写入 DataStore
        viewModelScope.launch(Dispatchers.Main.immediate) { block() }
    }
}
