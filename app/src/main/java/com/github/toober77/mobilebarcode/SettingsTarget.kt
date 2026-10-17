package com.github.toober77.mobilebarcode

import kotlin.math.max

/**
 * 小工具與全螢幕畫面各自擁有一組位置／大小／文字設定。
 * @param referenceAspect 該畫面典型的寬高比，用於預覽框與舊版設定換算。
 */
enum class SettingsTarget(val prefix: String, val label: String, val referenceAspect: Float) {
    Widget("widget_", "小工具", 182f / 86f),
    Fullscreen("fullscreen_", "全螢幕", 20f / 9f),
}

/**
 * 設定格式移轉（純 Kotlin，可單元測試）：
 * - v1（1.0.0）：一組共用設定（無前綴 key）→ v2：複製到小工具、全螢幕兩組
 * - v2（1.1.0）：大小 scale + 高度比 height_ratio（相對寬度）+ 邊緣留白 margin
 *   → v3（1.2.0）：獨立的寬度 width、高度 height（相對畫面），移除邊緣留白；
 *   以各畫面的典型比例換算，讓條碼位置與大小看起來和原本一樣。
 */
object SettingsMigration {
    const val KEY_VERSION = "settings_version"
    const val CURRENT_VERSION = 3
    val LEGACY_KEYS = listOf("scale", "height_ratio", "offset_x", "offset_y", "margin", "show_text")
    private val V2_ONLY_KEYS = listOf("scale", "height_ratio", "margin")

    data class Result(val put: Map<String, Any>, val remove: List<String>)

    /** 回傳需要寫入與刪除的 key；已是最新版本時回傳 null。 */
    fun migrate(existing: Map<String, *>): Result? {
        val version = existing[KEY_VERSION] as? Int ?: 1
        if (version >= CURRENT_VERSION) return null
        val state = existing.toMutableMap()

        if (version < 2) {
            for (key in LEGACY_KEYS) {
                val value = state[key] ?: continue
                for (t in SettingsTarget.entries) state.putIfAbsentNonNull(t.prefix + key, value)
            }
            LEGACY_KEYS.forEach { state.remove(it) }
        }
        if (version < 3) {
            for (t in SettingsTarget.entries) v2ToV3(state, t)
        }
        state[KEY_VERSION] = CURRENT_VERSION

        val put = mutableMapOf<String, Any>()
        for ((k, v) in state) if (v != null && existing[k] != v) put[k] = v
        val remove = existing.keys.filter { it !in state }
        return Result(put, remove)
    }

    private fun MutableMap<String, Any?>.putIfAbsentNonNull(key: String, value: Any) {
        if (this[key] == null) this[key] = value
    }

    private fun v2ToV3(state: MutableMap<String, Any?>, t: SettingsTarget) {
        val p = t.prefix
        if (V2_ONLY_KEYS.none { state.containsKey(p + it) }) return
        val scale = (state[p + "scale"] as? Float ?: 0.9f).coerceIn(0.2f, 1f)
        val heightRatio = (state[p + "height_ratio"] as? Float ?: 0.3f).coerceIn(0.1f, 0.6f)
        val margin = (state[p + "margin"] as? Float ?: 0.04f).coerceIn(0f, 0.25f)
        val ox = (state[p + "offset_x"] as? Float ?: 0f).coerceIn(-1f, 1f)
        val oy = (state[p + "offset_y"] as? Float ?: 0f).coerceIn(-1f, 1f)
        val showText = state[p + "show_text"] as? Boolean ?: true
        val textSize = (state[p + "text_size"] as? Float ?: BarcodeSettings.DEFAULT_TEXT_SIZE)
            .coerceIn(BarcodeSettings.MIN_TEXT_SIZE, BarcodeSettings.MAX_TEXT_SIZE)

        // 以 v2 版面公式在參考畫布（寬 = aspect、高 = 1）上算出原本的條碼位置
        val cw = t.referenceAspect
        val ch = 1f
        val availW = cw * (1 - 2 * margin)
        val availH = ch * (1 - 2 * margin)
        var w = availW * scale
        var barH = w * heightRatio
        var textH = if (showText) barH * textSize else 0f
        val total = barH + textH
        if (total > availH && total > 0f) {
            val f = availH / total
            w *= f; barH *= f; textH *= f
        }
        val left = cw * margin + (availW - w) * (ox + 1f) / 2f
        val top = ch * margin + (availH - (barH + textH)) * (oy + 1f) / 2f

        // 換算成 v3：寬高相對整個畫面，位置相對可移動空間
        val newW = (w / cw).coerceIn(BarcodeSettings.MIN_WIDTH, BarcodeSettings.MAX_WIDTH)
        val newH = (barH / ch).coerceIn(BarcodeSettings.MIN_HEIGHT, BarcodeSettings.MAX_HEIGHT)
        val freeX = cw - newW * cw
        val freeY = ch - (barH + textH)
        val newOx = if (freeX > 1e-4f) (2f * left / freeX - 1f).coerceIn(-1f, 1f) else 0f
        val newOy = if (freeY > 1e-4f) (2f * top / max(freeY, 1e-4f) - 1f).coerceIn(-1f, 1f) else 0f

        state[p + "width"] = newW
        state[p + "height"] = newH
        state[p + "offset_x"] = newOx
        state[p + "offset_y"] = newOy
        V2_ONLY_KEYS.forEach { state.remove(p + it) }
    }
}
