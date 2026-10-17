package com.github.toober77.mobilebarcode

import kotlin.math.max

/**
 * 條碼在畫面上的位置／大小設定，全部是相對比例；小工具與全螢幕各存一組。
 *
 * @param width 條碼寬度佔畫面寬度的比例（0.2 ~ 1.0）
 * @param height 條碼（黑條部分）高度佔畫面高度的比例（0.1 ~ 1.0），與寬度互相獨立
 * @param offsetX 水平位置，-1 = 靠左、0 = 置中、1 = 靠右
 * @param offsetY 垂直位置，-1 = 靠上、0 = 置中、1 = 靠下
 * @param showText 是否在條碼下方顯示號碼文字
 * @param textSize 號碼文字區高度 ÷ 條碼高度（0.15 ~ 0.5）
 */
data class BarcodeSettings(
    val width: Float = DEFAULT_WIDTH,
    val height: Float = DEFAULT_HEIGHT,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val showText: Boolean = true,
    val textSize: Float = DEFAULT_TEXT_SIZE,
) {
    fun clamped() = copy(
        width = width.coerceIn(MIN_WIDTH, MAX_WIDTH),
        height = height.coerceIn(MIN_HEIGHT, MAX_HEIGHT),
        offsetX = offsetX.coerceIn(-1f, 1f),
        offsetY = offsetY.coerceIn(-1f, 1f),
        textSize = textSize.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE),
    )

    /** 兩指縮放：寬高等比例放大縮小。 */
    fun zoomed(factor: Float): BarcodeSettings =
        copy(width = width * factor, height = height * factor).clamped()

    companion object {
        const val DEFAULT_WIDTH = 0.85f
        const val DEFAULT_HEIGHT = 0.5f
        const val MIN_WIDTH = 0.2f
        const val MAX_WIDTH = 1f
        const val MIN_HEIGHT = 0.1f
        const val MAX_HEIGHT = 1f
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
    /** 內容一定落在畫布內；條碼＋文字太高時只縮小高度，不改變寬度。 */
    fun compute(canvasWidth: Float, canvasHeight: Float, s: BarcodeSettings): BarcodeBox {
        val st = s.clamped()
        val w = canvasWidth * st.width
        var barH = canvasHeight * st.height
        var textH = if (st.showText) barH * st.textSize else 0f
        val total = barH + textH
        if (total > canvasHeight && total > 0f) {
            val f = canvasHeight / total
            barH *= f; textH *= f
        }
        val left = (canvasWidth - w) * (st.offsetX + 1f) / 2f
        val top = (canvasHeight - (barH + textH)) * (st.offsetY + 1f) / 2f
        return BarcodeBox(left, top, w, barH, textH)
    }

    /** 將拖曳的像素位移換算成 offset 變化量。 */
    fun dragToOffset(
        canvasWidth: Float, canvasHeight: Float, s: BarcodeSettings, dx: Float, dy: Float,
    ): BarcodeSettings {
        val st = s.clamped()
        val box = compute(canvasWidth, canvasHeight, st)
        val freeX = canvasWidth - box.width
        val freeY = canvasHeight - box.height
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
