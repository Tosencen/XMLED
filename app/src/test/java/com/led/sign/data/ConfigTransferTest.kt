package com.led.sign.data

import com.led.sign.model.LedConfig
import com.led.sign.model.ScrollDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigTransferTest {

    private fun ledJson(extra: String = ""): String =
        """{"version":1,"app":"XMLED","led":{$extra}}"""

    @Test
    fun `round trip preserves config and settings`() {
        val config = LedConfig(
            text = "你好\n第二行🎉",
            textColor = 0xFFFF0000.toInt(),
            bgColor = 0xFF000000.toInt(),
            fontSize = 64f,
            scrollSpeed = 3.5f,
            scrollDirection = ScrollDirection.RIGHT,
            blinkEnabled = true,
            blinkFrequency = 2.5f,
            queue = listOf("第一条", "第二条"),
            rotationEnabled = true,
            rotationInterval = 12f,
            dotSpacing = 4f,
            brightness = 0.7f,
            mirrorHorizontal = true,
            mirrorVertical = true,
        )
        val settings = AppSettings(
            darkTheme = true,
            followSystem = false,
            seedColor = 0xFF112233.toInt(),
            dynamicColor = true,
            contrastLevel = 0.5f,
            showEmoji = true,
        )

        val restored = ConfigTransfer.fromJson(ConfigTransfer.toJson(config, settings))

        assertNotNull(restored)
        assertEquals(config, restored!!.first)
        assertEquals(settings, restored.second)
    }

    @Test
    fun `out of range values are clamped to slider ranges`() {
        val json = ledJson(
            """
            "fontSize":9999,
            "brightness":-5,
            "scrollSpeed":100,
            "rotationInterval":0,
            "dotSpacing":99,
            "blinkFrequency":1000,
            "scrollDirection":"UP"
            """.trimIndent(),
        )

        val restored = ConfigTransfer.fromJson(json) ?: error("越界值应被钳制而不是解析失败")
        val (config, _) = restored

        assertEquals(200f, config.fontSize, 0f)
        assertEquals(0.1f, config.brightness, 0f)
        assertEquals(10f, config.scrollSpeed, 0f)
        assertEquals(1f, config.rotationInterval, 0f)
        assertEquals(10f, config.dotSpacing, 0f)
        assertEquals(5f, config.blinkFrequency, 0f)
        // 非法滚动方向回退到默认值
        assertEquals(ScrollDirection.LEFT, config.scrollDirection)
    }

    @Test
    fun `missing fields fall back to defaults`() {
        val restored = ConfigTransfer.fromJson(ledJson()) ?: error("空 led 对象应能解析")

        assertEquals(LedConfig(), restored.first)
        assertEquals(AppSettings(), restored.second)
    }

    @Test
    fun `blank queue entries are dropped`() {
        val restored = ConfigTransfer.fromJson(ledJson(""""queue":["a",""," ","b"]"""))
            ?: error("解析不应失败")

        assertEquals(listOf("a", "b"), restored.first.queue)
    }

    @Test
    fun `invalid json returns null`() {
        assertNull(ConfigTransfer.fromJson("not a json"))
        assertNull(ConfigTransfer.fromJson("{}"))
    }
}
