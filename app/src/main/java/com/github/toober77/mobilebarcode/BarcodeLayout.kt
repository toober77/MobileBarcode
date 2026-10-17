package com.github.toober77.mobilebarcode

import kotlin.math.max

/**
 * 條碼在畫面上的位置／大小設定，全部是相對比例，因此可同時套用到小工具與全螢幕畫面。
 *
 * @param scale 條碼寬度佔可用寬度的比例（0.2 ~ 1.0）
 * @param heightRatio 條碼高度 ÷ 條碼寬度
 * @param offsetX 水平位置，-1 = 靠左、0 = 置中、1 = 靠右
 * @param offsetY 垂直位置，-1 = 靠上、0 = 置中、1 = 靠下
 * @param margin 四周邊緣留白，佔畫面寬／高的比例（0 ~ 0.25）
 * @param showText 是否在條碼下方顯示號碼文字
 * @param textSize 號碼文字區高度 ÷ 條碼高度（0.15 ~ 0.5）
 */
data class BarcodeSettings(
    val scale: Float = 0.9f,
    val heightRatio: Float = 0.3f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val margin: Float = 0.04f,
    val showText: Boolean = true,
    val textSize: Float = DEFAULT_TEXT_SIZE,
) {
    fun clamped() = copy(
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE),
        heightRatio = heightRatio.coerceIn(MIN_HEIGHT_RATIO, MAX_HEIGHT_RATIO),
        offsetX = offsetX.coerceIn(-1f, 1f),
        offsetY = offsetY.coerceIn(-1f, 1f),
        margin = margin.coerceIn(0f, MAX_MARGIN),
        textSize = textSize.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE),
    )

    companion object {
        const val MIN_SCALE = 0.2f
        const val MAX_SCALE = 1f
        const val MIN_HEIGHT_RATIO = 0.1f
        const val MAX_HEIGHT_RATIO = 0.6f
        const val MAX_MARGIN = 0.25f
        /** 文字區高度相對於條碼高度的比例 */
        const val DEFAULT_TEXT_SIZE = 0.3f
        const val MIN_TEXT_SIZE = 0.15f
        const val MAX_TEXT_SIZE = 0.5f
    }
}

/** 計算結果：整個內容（條碼＋文字）的位置，以及條碼本身的高度。單位為像素。 */
data class BarcodeBox(
    val left: Float,
    val top: Float,
    val width: Float,
    val barHeight: Float,
    val textHeight: Float,
) {
    val height: Float get() = barHeight + textHeight
}

object BarcodeLayout {
    fun compute(canvasWidth: Float, canvasHeight: Float, s: BarcodeSettings): BarcodeBox {
        val st = s.clamped()
        val marginX = canvasWidth * st.margin
        val marginY = canvasHeight * st.margin
        val availW = max(0f, canvasWidth - 2 * marginX)
        val availH = max(0f, canvasHeight - 2 * marginY)

        var width = availW * st.scale
        var barH = width * st.heightRatio
        var textH = if (st.showText) barH * st.textSize else 0f
        // 太高放不下時，等比例縮小
        val total = barH + textH
        if (total > availH && total > 0f) {
            val f = availH / total
            width *= f; barH *= f; textH *= f
        }
        val freeX = availW - width
        val freeY = availH - (barH + textH)
        val left = marginX + freeX * (st.offsetX + 1f) / 2f
        val top = marginY + freeY * (st.offsetY + 1f) / 2f
        return BarcodeBox(left, top, width, barH, textH)
    }

    /** 將拖曳的像素位移換算成 offset 變化量。 */
    fun dragToOffset(
        canvasWidth: Float, canvasHeight: Float, s: BarcodeSettings, dx: Float, dy: Float,
    ): BarcodeSettings {
        val box = compute(canvasWidth, canvasHeight, s)
        val st = s.clamped()
        val freeX = canvasWidth * (1 - 2 * st.margin) - box.width
        val freeY = canvasHeight * (1 - 2 * st.margin) - box.height
        val nx = if (freeX > 1f) st.offsetX + dx * 2f / freeX else st.offsetX
        val ny = if (freeY > 1f) st.offsetY + dy * 2f / freeY else st.offsetY
        return st.copy(offsetX = nx, offsetY = ny).clamped()
    }

    /**
     * 每個模組（窄條）取整數像素寬，讓條碼邊緣銳利、掃描器較好讀。
     * 回傳每模組像素寬，至少 1。
     */
    fun moduleWidth(availableWidth: Float, modules: Int): Int =
        max(1, (availableWidth / max(1, modules)).toInt())
}
