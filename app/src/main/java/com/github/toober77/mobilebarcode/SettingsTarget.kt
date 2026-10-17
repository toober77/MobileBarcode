package com.github.toober77.mobilebarcode

/** 小工具與全螢幕畫面各自擁有一組位置／大小／文字設定。 */
enum class SettingsTarget(val prefix: String, val label: String) {
    Widget("widget_", "小工具"),
    Fullscreen("fullscreen_", "全螢幕"),
}

/**
 * v1.0.0 只有一組共用設定（無前綴的 key）。升級後把舊值複製到小工具與全螢幕兩組，
 * 讓既有使用者在兩邊看到一樣的設定。純 Kotlin，可單元測試。
 */
object SettingsMigration {
    const val KEY_VERSION = "settings_version"
    const val CURRENT_VERSION = 2
    val LEGACY_KEYS = listOf("scale", "height_ratio", "offset_x", "offset_y", "margin", "show_text")

    data class Result(val put: Map<String, Any>, val remove: List<String>)

    /** 回傳需要寫入與刪除的 key；已是最新版本時回傳 null。 */
    fun migrate(existing: Map<String, *>): Result? {
        val version = existing[KEY_VERSION] as? Int ?: 1
        if (version >= CURRENT_VERSION) return null
        val put = mutableMapOf<String, Any>()
        for (key in LEGACY_KEYS) {
            val value = existing[key] ?: continue
            for (t in SettingsTarget.entries) {
                // 不覆蓋已存在的新版 key
                if (existing[t.prefix + key] == null) put[t.prefix + key] = value
            }
        }
        put[KEY_VERSION] = CURRENT_VERSION
        return Result(put, LEGACY_KEYS.filter { existing.containsKey(it) })
    }
}
