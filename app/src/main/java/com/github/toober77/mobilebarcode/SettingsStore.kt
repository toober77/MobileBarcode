package com.github.toober77.mobilebarcode

import android.content.Context
import android.content.SharedPreferences

/** 以 SharedPreferences 保存設定（小工具在 BroadcastReceiver 中需要同步讀取，因此不用 DataStore）。 */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("mobile_barcode", Context.MODE_PRIVATE)

    var code: String
        get() = prefs.getString(KEY_CODE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CODE, value).apply()

    var settings: BarcodeSettings
        get() {
            val d = BarcodeSettings()
            return BarcodeSettings(
                scale = prefs.getFloat(KEY_SCALE, d.scale),
                heightRatio = prefs.getFloat(KEY_HEIGHT, d.heightRatio),
                offsetX = prefs.getFloat(KEY_OX, d.offsetX),
                offsetY = prefs.getFloat(KEY_OY, d.offsetY),
                margin = prefs.getFloat(KEY_MARGIN, d.margin),
                showText = prefs.getBoolean(KEY_TEXT, d.showText),
            ).clamped()
        }
        set(v) {
            val s = v.clamped()
            prefs.edit()
                .putFloat(KEY_SCALE, s.scale)
                .putFloat(KEY_HEIGHT, s.heightRatio)
                .putFloat(KEY_OX, s.offsetX)
                .putFloat(KEY_OY, s.offsetY)
                .putFloat(KEY_MARGIN, s.margin)
                .putBoolean(KEY_TEXT, s.showText)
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
        const val KEY_SCALE = "scale"
        const val KEY_HEIGHT = "height_ratio"
        const val KEY_OX = "offset_x"
        const val KEY_OY = "offset_y"
        const val KEY_MARGIN = "margin"
        const val KEY_TEXT = "show_text"
        const val KEY_BOOST = "boost_on"
        const val KEY_PREV_BRIGHTNESS = "prev_brightness"
        const val KEY_PREV_MODE = "prev_brightness_mode"
    }
}
