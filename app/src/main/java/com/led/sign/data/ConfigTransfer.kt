package com.led.sign.data

import com.led.sign.model.LedConfig
import com.led.sign.model.ScrollDirection
import org.json.JSONArray
import org.json.JSONObject

/**
 * 配置导入 / 导出。
 * 用 JSON 描述一套完整的显示配置，方便在同型号设备之间直接分享。
 */
object ConfigTransfer {

    private const val VERSION = 1

    fun toJson(config: LedConfig, settings: AppSettings): String {
        val root = JSONObject().apply {
            put("version", VERSION)
            put("app", "XMLED")
            put(
                "led",
                JSONObject().apply {
                    put("text", config.text)
                    put("textColor", config.textColor)
                    put("bgColor", config.bgColor)
                    put("fontSize", config.fontSize.toDouble())
                    put("scrollSpeed", config.scrollSpeed.toDouble())
                    put("scrollDirection", config.scrollDirection.name)
                    put("blinkEnabled", config.blinkEnabled)
                    put("blinkFrequency", config.blinkFrequency.toDouble())
                    put("queue", JSONArray(config.queue))
                    put("rotationEnabled", config.rotationEnabled)
                    put("rotationInterval", config.rotationInterval.toDouble())
                    put("dotSpacing", config.dotSpacing.toDouble())
                    put("brightness", config.brightness.toDouble())
                    put("mirrorHorizontal", config.mirrorHorizontal)
                    put("mirrorVertical", config.mirrorVertical)
                },
            )
            put(
                "settings",
                JSONObject().apply {
                    put("darkTheme", settings.darkTheme ?: false)
                    put("followSystem", settings.followSystem)
                    put("seedColor", settings.seedColor)
                    put("dynamicColor", settings.dynamicColor)
                    put("contrastLevel", settings.contrastLevel.toDouble())
                    put("showEmoji", settings.showEmoji)
                },
            )
        }
        return root.toString(2)
    }

    /** 解析失败返回 null，调用方需提示用户 */
    fun fromJson(json: String): Pair<LedConfig, AppSettings>? = runCatching {
        val root = JSONObject(json)
        val led = root.optJSONObject("led") ?: throw IllegalArgumentException("缺少 led 配置")
        val settingsJson = root.optJSONObject("settings")

        val queueJson = led.optJSONArray("queue")
        val queue = buildList {
            if (queueJson != null) {
                for (i in 0 until queueJson.length()) {
                    val item = queueJson.optString(i, "")
                    if (item.isNotBlank()) add(item)
                }
            }
        }

        val config = LedConfig(
            text = led.optString("text", LedConfig.DEFAULT_TEXT),
            textColor = led.optInt("textColor", LedConfig.DEFAULT_TEXT_COLOR),
            bgColor = led.optInt("bgColor", LedConfig.DEFAULT_BG_COLOR),
            // 手改过的 JSON 可能带出 NaN / 越界值，统一钳制到 UI 滑块的取值范围
            fontSize = led.optRanged("fontSize", LedConfig.DEFAULT_FONT_SIZE, 16f, 200f),
            scrollSpeed = led.optRanged("scrollSpeed", LedConfig.DEFAULT_SCROLL_SPEED, 0.5f, 10f),
            scrollDirection = runCatching {
                ScrollDirection.valueOf(led.optString("scrollDirection", LedConfig.DEFAULT_SCROLL_DIRECTION.name))
            }.getOrDefault(LedConfig.DEFAULT_SCROLL_DIRECTION),
            blinkEnabled = led.optBoolean("blinkEnabled", LedConfig.DEFAULT_BLINK_ENABLED),
            blinkFrequency = led.optRanged("blinkFrequency", LedConfig.DEFAULT_BLINK_FREQUENCY, 0.2f, 5f),
            queue = queue,
            rotationEnabled = led.optBoolean("rotationEnabled", LedConfig.DEFAULT_ROTATION_ENABLED),
            rotationInterval = led.optRanged("rotationInterval", LedConfig.DEFAULT_ROTATION_INTERVAL, 1f, 60f),
            dotSpacing = led.optRanged("dotSpacing", LedConfig.DEFAULT_DOT_SPACING, 1f, 10f),
            brightness = led.optRanged("brightness", LedConfig.DEFAULT_BRIGHTNESS, 0.1f, 1f),
            mirrorHorizontal = led.optBoolean("mirrorHorizontal", LedConfig.DEFAULT_MIRROR_HORIZONTAL),
            mirrorVertical = led.optBoolean("mirrorVertical", LedConfig.DEFAULT_MIRROR_VERTICAL),
        )

        val settings = if (settingsJson == null) {
            AppSettings()
        } else {
            val followSystem = settingsJson.optBoolean("followSystem", true)
            AppSettings(
                darkTheme = if (followSystem) null else settingsJson.optBoolean("darkTheme", true),
                followSystem = followSystem,
                seedColor = settingsJson.optInt("seedColor", AppSettings.DEFAULT_SEED_COLOR),
                dynamicColor = settingsJson.optBoolean("dynamicColor", false),
                contrastLevel = settingsJson.optRanged("contrastLevel", 0f, 0f, 1f),
                showEmoji = settingsJson.optBoolean("showEmoji", false),
            )
        }

        config to settings
    }.getOrNull()

    /** 读取浮点值并钳制到 [min, max]；NaN 或类型不符时回退到 [default] */
    private fun JSONObject.optRanged(key: String, default: Float, min: Float, max: Float): Float {
        val value = optDouble(key, default.toDouble()).toFloat()
        return if (value.isNaN()) default else value.coerceIn(min, max)
    }
}
