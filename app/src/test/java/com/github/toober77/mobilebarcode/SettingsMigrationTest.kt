package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMigrationTest {
    private val eps = 0.001f
    private val removedKeys = listOf("scale", "height_ratio", "margin")

    /** 用與 v1.1.0 相同的公式算出舊版條碼位置（參考畫布寬 = aspect、高 = 1） */
    private fun oldBox(aspect: Float, scale: Float, hr: Float, ox: Float, oy: Float, m: Float, text: Boolean, ts: Float): FloatArray {
        val availW = aspect * (1 - 2 * m); val availH = 1 - 2 * m
        var w = availW * scale; var bh = w * hr; var th = if (text) bh * ts else 0f
        if (bh + th > availH) { val f = availH / (bh + th); w *= f; bh *= f; th *= f }
        val left = aspect * m + (availW - w) * (ox + 1) / 2
        val top = m + (availH - bh - th) * (oy + 1) / 2
        return floatArrayOf(left, top, w, bh)
    }

    private fun newBox(aspect: Float, put: Map<String, Any>, p: String, text: Boolean, ts: Float): FloatArray {
        val b = BarcodeLayout.compute(
            aspect, 1f,
            BarcodeSettings(
                width = put[p + "width"] as Float, height = put[p + "height"] as Float,
                offsetX = put[p + "offset_x"] as Float, offsetY = put[p + "offset_y"] as Float,
                showText = text, textSize = ts,
            ),
        )
        return floatArrayOf(b.left, b.top, b.width, b.barHeight)
    }

    @Test fun v1SharedSettingsGoToBothTargetsAndKeepSameLook() {
        val legacy = mapOf(
            "code" to "/ABC+123",
            "scale" to 0.7f, "height_ratio" to 0.4f, "offset_x" to -0.5f,
            "offset_y" to 0.25f, "margin" to 0.1f, "show_text" to false,
            "boost_on" to true,
        )
        val r = SettingsMigration.migrate(legacy)!!
        for (t in SettingsTarget.entries) {
            val expected = oldBox(t.referenceAspect, 0.7f, 0.4f, -0.5f, 0.25f, 0.1f, false, 0.3f)
            val actual = newBox(t.referenceAspect, r.put, t.prefix, false, 0.3f)
            for (i in 0..3) assertEquals("${t.name}[$i]", expected[i], actual[i], eps)
            assertEquals(false, r.put[t.prefix + "show_text"])
            removedKeys.forEach { assertFalse(r.put.containsKey(t.prefix + it)) }
        }
        assertEquals(SettingsMigration.CURRENT_VERSION, r.put[SettingsMigration.KEY_VERSION])
        assertEquals(SettingsMigration.LEGACY_KEYS.toSet(), r.remove.toSet())
        assertFalse(r.put.containsKey("code"))
        assertFalse(r.remove.contains("code"))
        assertFalse(r.remove.contains("boost_on"))
    }

    @Test fun v2PerTargetSettingsConvertAndDropMargin() {
        val v2 = mapOf(
            SettingsMigration.KEY_VERSION to 2,
            "widget_scale" to 0.9f, "widget_height_ratio" to 0.3f, "widget_margin" to 0.04f,
            "widget_offset_x" to 0f, "widget_offset_y" to 0f, "widget_show_text" to true, "widget_text_size" to 0.3f,
            "fullscreen_scale" to 0.5f, "fullscreen_height_ratio" to 0.2f, "fullscreen_margin" to 0.2f,
            "fullscreen_offset_x" to 1f, "fullscreen_offset_y" to -1f, "fullscreen_show_text" to true, "fullscreen_text_size" to 0.5f,
        )
        val r = SettingsMigration.migrate(v2)!!
        val w = SettingsTarget.Widget
        val f = SettingsTarget.Fullscreen
        val ew = oldBox(w.referenceAspect, 0.9f, 0.3f, 0f, 0f, 0.04f, true, 0.3f)
        val aw = newBox(w.referenceAspect, v2 + r.put, w.prefix, true, 0.3f)
        val ef = oldBox(f.referenceAspect, 0.5f, 0.2f, 1f, -1f, 0.2f, true, 0.5f)
        val af = newBox(f.referenceAspect, r.put, f.prefix, true, 0.5f)
        for (i in 0..3) {
            assertEquals("widget[$i]", ew[i], aw[i], eps)
            assertEquals("fullscreen[$i]", ef[i], af[i], eps)
        }
        val removed = r.remove.toSet()
        for (t in SettingsTarget.entries) removedKeys.forEach { assertTrue(t.prefix + it, (t.prefix + it) in removed) }
        assertFalse(removed.contains("widget_show_text"))
    }

    @Test fun freshInstallOnlyWritesVersion() {
        val r = SettingsMigration.migrate(emptyMap<String, Any>())!!
        assertEquals(mapOf<String, Any>(SettingsMigration.KEY_VERSION to SettingsMigration.CURRENT_VERSION), r.put)
        assertEquals(emptyList<String>(), r.remove)
    }

    @Test fun alreadyMigratedIsNoOp() {
        assertNull(SettingsMigration.migrate(mapOf(SettingsMigration.KEY_VERSION to 3, "widget_width" to 0.5f)))
    }

    @Test fun v1DoesNotOverwriteExistingPrefixedKeys() {
        val r = SettingsMigration.migrate(mapOf("show_text" to false, "widget_show_text" to true))!!
        assertFalse(r.put.containsKey("widget_show_text"))
        assertEquals(false, r.put["fullscreen_show_text"])
    }
}
