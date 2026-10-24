package com.github.toober77.mobilebarcode

import kotlin.math.roundToInt

/** 小工具條碼點陣圖大小計算（純 Kotlin，可單元測試）。 */
object WidgetSizing {
    const val BULB_WIDTH_DP = 44
    /** 外圈半透明邊框（widget_background 的 inset），四邊各 8dp */
    const val FRAME_DP = 8
    /**
     * 條碼圖與白色卡片邊緣的距離（ImageView padding），四邊各 4dp。
     * 白色卡片圓角半徑 12dp：矩形角落內縮 4dp 後距圓心 8√2 ≈ 11.3dp < 12dp，不會被圓角裁切。
     */
    const val CONTENT_INSET_DP = 4
    /** 避免超過 RemoteViews 點陣圖大小限制 */
    const val MAX_BITMAP_SIDE = 1400

    /** 回傳條碼點陣圖的 (寬, 高) 像素；hasBulb = 右側有燈泡欄。 */
    fun barcodeBitmapSize(widthDp: Int, heightDp: Int, density: Float, hasBulb: Boolean): Pair<Int, Int> {
        val bulb = if (hasBulb) BULB_WIDTH_DP else 0
        var w = ((widthDp - bulb - 2 * FRAME_DP - 2 * CONTENT_INSET_DP) * density).roundToInt().coerceAtLeast(1)
        var h = ((heightDp - 2 * FRAME_DP - 2 * CONTENT_INSET_DP) * density).roundToInt().coerceAtLeast(1)
        val big = maxOf(w, h)
        if (big > MAX_BITMAP_SIDE) {
            w = (w * MAX_BITMAP_SIDE / big).coerceAtLeast(1)
            h = (h * MAX_BITMAP_SIDE / big).coerceAtLeast(1)
        }
        return w to h
    }

    /** 倒數剩餘秒數（無條件進位）；不在最亮模式或已過時間時回傳 0。 */
    fun remainingSeconds(boostOn: Boolean, endsAtMs: Long, nowMs: Long): Int {
        val remaining = endsAtMs - nowMs
        return if (boostOn && endsAtMs > 0 && remaining > 0) ((remaining + 999) / 1000).toInt() else 0
    }
}
