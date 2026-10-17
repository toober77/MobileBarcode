package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsMigrationTest {
    @Test fun copiesLegacySharedSettingsToBothTargets() {
        val legacy = mapOf(
            "code" to "/ABC+123",
            "scale" to 0.7f, "height_ratio" to 0.4f, "offset_x" to -0.5f,
            "offset_y" to 0.25f, "margin" to 0.1f, "show_text" to false,
            "boost_on" to true,
        )
        val r = SettingsMigration.migrate(legacy)!!
        for (t in SettingsTarget.entries) {
            assertEquals(0.7f, r.put[t.prefix + "scale"])
            assertEquals(0.4f, r.put[t.prefix + "height_ratio"])
            assertEquals(-0.5f, r.put[t.prefix + "offset_x"])
            assertEquals(0.25f, r.put[t.prefix + "offset_y"])
            assertEquals(0.1f, r.put[t.prefix + "margin"])
            assertEquals(false, r.put[t.prefix + "show_text"])
        }
        assertEquals(SettingsMigration.CURRENT_VERSION, r.put[SettingsMigration.KEY_VERSION])
        assertEquals(SettingsMigration.LEGACY_KEYS.toSet(), r.remove.toSet())
        // 與條碼、亮度狀態無關的 key 不動
        assertFalse(r.put.containsKey("code"))
        assertFalse(r.remove.contains("code"))
        assertFalse(r.remove.contains("boost_on"))
    }

    @Test fun freshInstallOnlyWritesVersion() {
        val r = SettingsMigration.migrate(emptyMap<String, Any>())!!
        assertEquals(mapOf<String, Any>(SettingsMigration.KEY_VERSION to SettingsMigration.CURRENT_VERSION), r.put)
        assertEquals(emptyList<String>(), r.remove)
    }

    @Test fun alreadyMigratedIsNoOp() {
        assertNull(SettingsMigration.migrate(mapOf(SettingsMigration.KEY_VERSION to 2, "widget_scale" to 0.5f)))
    }

    @Test fun doesNotOverwriteExistingNewKeys() {
        val r = SettingsMigration.migrate(mapOf("scale" to 0.7f, "widget_scale" to 0.3f))!!
        assertFalse(r.put.containsKey("widget_scale"))
        assertEquals(0.7f, r.put["fullscreen_scale"])
    }
}
