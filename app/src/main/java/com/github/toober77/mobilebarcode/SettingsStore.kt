package com.github.toober77.mobilebarcode

import android.content.Context
import android.content.SharedPreferences

/** 以 SharedPreferences 保存設定（小工具在 BroadcastReceiver 中需要同步讀取，因此不用 DataStore）。 */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("mobile_barcode", Context.MODE_PRIVATE)

    init {
        migrateIfNeeded()
    }

    private fun migrateIfNeeded() {
        val result = SettingsMigration.migrate(prefs.all) ?: return
        val e = prefs.edit()
        result.put.forEach { (k, v) ->
            when (v) {
                is Float -> e.putFloat(k, v)
                is Boolean -> e.putBoolean(k, v)
                is Int -> e.putInt(k, v)
                is String -> e.putString(k, v)
                is Long -> e.putLong(k, v)
            }
        }
        result.remove.forEach { e.remove(it) }
        e.commit()
    }

    var code: String
        get() = prefs.getString(KEY_CODE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CODE, value).apply()

    fun settings(target: SettingsTarget): BarcodeSettings {
        val d = BarcodeSettings()
        val p = target.prefix
        return BarcodeSettings(
            scale = prefs.getFloat(p + KEY_SCALE, d.scale),
            heightRatio = prefs.getFloat(p + KEY_HEIGHT, d.heightRatio),
            offsetX = prefs.getFloat(p + KEY_OX, d.offsetX),
            offsetY = prefs.getFloat(p + KEY_OY, d.offsetY),
            margin = prefs.getFloat(p + KEY_MARGIN, d.margin),
            showText = prefs.getBoolean(p + KEY_TEXT, d.showText),
            textSize = prefs.getFloat(p + KEY_TEXT_SIZE, d.textSize),
        ).clamped()
    }

    fun setSettings(target: SettingsTarget, value: BarcodeSettings) {
        val s = value.clamped()
        val p = target.prefix
        prefs.edit()
            .putFloat(p + KEY_SCALE, s.scale)
            .putFloat(p + KEY_HEIGHT, s.heightRatio)
            .putFloat(p + KEY_OX, s.offsetX)
            .putFloat(p + KEY_OY, s.offsetY)
            .putFloat(p + KEY_MARGIN, s.margin)
            .putBoolean(p + KEY_TEXT, s.showText)
            .putFloat(p + KEY_TEXT_SIZE, s.textSize)
            .apply()
    }

    // ---- 燈泡（亮度）狀態 ----
    var boostOn: Boolean
        get() = prefs.getBoolean(KEY_BOOST, false)
        set(v) = prefs.edit().putBoolean(KEY_BOOST, v).apply()

    fun savePreviousBrightness(brightness: Int, mode: Int) {
        prefs.edit().putInt(KEY_PREV_BRIGHTNESS, brightness).putInt(KEY_PREV_MODE, mode).apply()
    }

    val previousBrightness: Int get() = prefs.getInt(KEY_PREV_BRIGHTNESS, -1)
    val previousMode: Int get() = prefs.getInt(KEY_PREV_MODE, -1)

    private companion object {
        const val KEY_CODE = "code"
        // 以下 key 會加上 SettingsTarget.prefix
        const val KEY_SCALE = "scale"
        const val KEY_HEIGHT = "height_ratio"
        const val KEY_OX = "offset_x"
        const val KEY_OY = "offset_y"
        const val KEY_MARGIN = "margin"
        const val KEY_TEXT = "show_text"
        const val KEY_TEXT_SIZE = "text_size"
        const val KEY_BOOST = "boost_on"
        const val KEY_PREV_BRIGHTNESS = "prev_brightness"
        const val KEY_PREV_MODE = "prev_brightness_mode"
    }
}
