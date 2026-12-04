package com.led.sign.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.led.sign.model.LedConfig
import com.led.sign.model.ScrollDirection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "led_settings")

/** 与 LED 内容无关的界面偏好，聚合成单一对象一次下发 */
data class AppSettings(
    val darkTheme: Boolean? = null,
    val followSystem: Boolean = true,
    val seedColor: Int = DEFAULT_SEED_COLOR,
    val dynamicColor: Boolean = false,
    val contrastLevel: Float = 0f,
    val showEmoji: Boolean = false,
) {
    companion object {
        const val DEFAULT_SEED_COLOR = 0xFF006D3E.toInt()
    }
}

class LedPreferences(private val context: Context) {

    private companion object {
        /** 队列分隔符：用控制字符，避免与字幕内部的换行冲突 */
        const val QUEUE_SEPARATOR = "\u0001"

        val KEY_TEXT = stringPreferencesKey("text")
        val KEY_TEXT_COLOR = intPreferencesKey("text_color")
        val KEY_BG_COLOR = intPreferencesKey("bg_color")
        val KEY_FONT_SIZE = floatPreferencesKey("font_size")
        val KEY_SCROLL_SPEED = floatPreferencesKey("scroll_speed")
        val KEY_SCROLL_DIRECTION = stringPreferencesKey("scroll_direction")
        val KEY_BLINK_ENABLED = booleanPreferencesKey("blink_enabled")
        val KEY_BLINK_FREQUENCY = floatPreferencesKey("blink_frequency")
        val KEY_QUEUE = stringPreferencesKey("queue")
        val KEY_ROTATION_ENABLED = booleanPreferencesKey("rotation_enabled")
        val KEY_ROTATION_INTERVAL = floatPreferencesKey("rotation_interval")
        val KEY_DOT_SPACING = floatPreferencesKey("dot_spacing")
        val KEY_BRIGHTNESS = floatPreferencesKey("brightness")
        val KEY_MIRROR_HORIZONTAL = booleanPreferencesKey("mirror_horizontal")
        val KEY_MIRROR_VERTICAL = booleanPreferencesKey("mirror_vertical")
        val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
        val KEY_FOLLOW_SYSTEM = booleanPreferencesKey("follow_system")
        val KEY_SEED_COLOR = intPreferencesKey("seed_color")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_CONTRAST_LEVEL = floatPreferencesKey("contrast_level")
        val KEY_SHOW_EMOJI = booleanPreferencesKey("show_emoji")
    }

    val configFlow: Flow<LedConfig> = context.dataStore.data.map { prefs ->
        LedConfig(
            text = prefs[KEY_TEXT] ?: LedConfig.DEFAULT_TEXT,
            textColor = prefs[KEY_TEXT_COLOR] ?: LedConfig.DEFAULT_TEXT_COLOR,
            bgColor = prefs[KEY_BG_COLOR] ?: LedConfig.DEFAULT_BG_COLOR,
            fontSize = prefs[KEY_FONT_SIZE] ?: LedConfig.DEFAULT_FONT_SIZE,
            scrollSpeed = prefs[KEY_SCROLL_SPEED] ?: LedConfig.DEFAULT_SCROLL_SPEED,
            scrollDirection = runCatching {
                ScrollDirection.valueOf(prefs[KEY_SCROLL_DIRECTION] ?: LedConfig.DEFAULT_SCROLL_DIRECTION.name)
            }.getOrDefault(LedConfig.DEFAULT_SCROLL_DIRECTION),
            blinkEnabled = prefs[KEY_BLINK_ENABLED] ?: LedConfig.DEFAULT_BLINK_ENABLED,
            blinkFrequency = prefs[KEY_BLINK_FREQUENCY] ?: LedConfig.DEFAULT_BLINK_FREQUENCY,
            queue = prefs[KEY_QUEUE]?.split(QUEUE_SEPARATOR)?.filter { it.isNotEmpty() }
                ?: emptyList(),
            rotationEnabled = prefs[KEY_ROTATION_ENABLED] ?: LedConfig.DEFAULT_ROTATION_ENABLED,
            rotationInterval = prefs[KEY_ROTATION_INTERVAL] ?: LedConfig.DEFAULT_ROTATION_INTERVAL,
            dotSpacing = prefs[KEY_DOT_SPACING] ?: LedConfig.DEFAULT_DOT_SPACING,
            brightness = prefs[KEY_BRIGHTNESS] ?: LedConfig.DEFAULT_BRIGHTNESS,
            mirrorHorizontal = prefs[KEY_MIRROR_HORIZONTAL] ?: LedConfig.DEFAULT_MIRROR_HORIZONTAL,
            mirrorVertical = prefs[KEY_MIRROR_VERTICAL] ?: LedConfig.DEFAULT_MIRROR_VERTICAL,
        )
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val followSystem = prefs[KEY_FOLLOW_SYSTEM] ?: true
        AppSettings(
            darkTheme = if (followSystem) null else prefs[KEY_DARK_THEME] ?: true,
            followSystem = followSystem,
            seedColor = prefs[KEY_SEED_COLOR] ?: AppSettings.DEFAULT_SEED_COLOR,
            dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
            contrastLevel = prefs[KEY_CONTRAST_LEVEL] ?: 0f,
            showEmoji = prefs[KEY_SHOW_EMOJI] ?: false,
        )
    }

    suspend fun saveConfig(config: LedConfig) = context.dataStore.edit { it.putConfig(config) }

    /** 导入配置：LED 参数与界面偏好合并为一次原子写入，避免连续多次 edit */
    suspend fun saveImported(config: LedConfig, settings: AppSettings) =
        context.dataStore.edit { prefs ->
            prefs.putConfig(config)
            prefs[KEY_SEED_COLOR] = settings.seedColor
            prefs[KEY_DYNAMIC_COLOR] = settings.dynamicColor
            prefs[KEY_CONTRAST_LEVEL] = settings.contrastLevel
            prefs[KEY_SHOW_EMOJI] = settings.showEmoji
            prefs[KEY_FOLLOW_SYSTEM] = settings.followSystem
            if (!settings.followSystem) {
                prefs[KEY_DARK_THEME] = settings.darkTheme ?: true
            }
        }

    private fun MutablePreferences.putConfig(config: LedConfig) {
        this[KEY_TEXT] = config.text
        this[KEY_TEXT_COLOR] = config.textColor
        this[KEY_BG_COLOR] = config.bgColor
        this[KEY_FONT_SIZE] = config.fontSize
        this[KEY_SCROLL_SPEED] = config.scrollSpeed
        this[KEY_SCROLL_DIRECTION] = config.scrollDirection.name
        this[KEY_BLINK_ENABLED] = config.blinkEnabled
        this[KEY_BLINK_FREQUENCY] = config.blinkFrequency
        this[KEY_QUEUE] = config.queue.joinToString(QUEUE_SEPARATOR)
        this[KEY_ROTATION_ENABLED] = config.rotationEnabled
        this[KEY_ROTATION_INTERVAL] = config.rotationInterval
        this[KEY_DOT_SPACING] = config.dotSpacing
        this[KEY_BRIGHTNESS] = config.brightness
        this[KEY_MIRROR_HORIZONTAL] = config.mirrorHorizontal
        this[KEY_MIRROR_VERTICAL] = config.mirrorVertical
    }

    suspend fun saveDarkTheme(isDark: Boolean) = context.dataStore.edit { prefs ->
        prefs[KEY_DARK_THEME] = isDark
        prefs[KEY_FOLLOW_SYSTEM] = false
    }

    suspend fun saveFollowSystem(follow: Boolean) = context.dataStore.edit { prefs ->
        prefs[KEY_FOLLOW_SYSTEM] = follow
    }

    suspend fun saveSeedColor(color: Int) = context.dataStore.edit { prefs ->
        prefs[KEY_SEED_COLOR] = color
    }

    suspend fun saveDynamicColor(enabled: Boolean) = context.dataStore.edit { prefs ->
        prefs[KEY_DYNAMIC_COLOR] = enabled
    }

    suspend fun saveContrastLevel(level: Float) = context.dataStore.edit { prefs ->
        prefs[KEY_CONTRAST_LEVEL] = level
    }

    suspend fun saveShowEmoji(enabled: Boolean) = context.dataStore.edit { prefs ->
        prefs[KEY_SHOW_EMOJI] = enabled
    }
}
