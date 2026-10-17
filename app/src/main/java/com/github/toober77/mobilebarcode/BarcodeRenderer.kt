package com.github.toober77.mobilebarcode

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

/**
 * 把手機條碼依照 [BarcodeSettings] 畫到指定大小的點陣圖上。
 * [background] 預設白色；小工具傳入透明，由小工具本身的白色圓角卡片當底，避免方形白底被圓角裁切。
 */
object BarcodeRenderer {

    fun render(
        code: String,
        settings: BarcodeSettings,
        width: Int,
        height: Int,
        placeholder: String = "尚未設定手機條碼",
        background: Int = Color.WHITE,
    ): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (background != Color.TRANSPARENT) canvas.drawColor(background)

        if (!CarrierCode.isValid(code)) {
            val p = textPaint(h * 0.18f).apply { color = Color.DKGRAY }
            fitText(p, placeholder, w * 0.9f)
            canvas.drawText(placeholder, w / 2f, h / 2f - (p.ascent() + p.descent()) / 2f, p)
            return bmp
        }

        val box = BarcodeLayout.compute(w.toFloat(), h.toFloat(), settings)
        val modules = Code39.encode(code)
        val totalModules = modules.size + 2 * Code39.QUIET_ZONE_MODULES
        val moduleW = BarcodeLayout.moduleWidth(box.width, totalModules)
        val barsWidth = modules.size * moduleW
        val startX = (box.left + (box.width - barsWidth) / 2f).toInt()
        val top = box.top
        val bottom = box.top + box.barHeight

        val bar = Paint().apply { color = Color.BLACK; isAntiAlias = false; style = Paint.Style.FILL }
        var i = 0
        while (i < modules.size) {
            if (modules[i]) {
                var j = i
                while (j < modules.size && modules[j]) j++
                canvas.drawRect(
                    (startX + i * moduleW).toFloat(), top,
                    (startX + j * moduleW).toFloat(), bottom, bar,
                )
                i = j
            } else i++
        }

        if (settings.showText && box.textHeight > 0f) {
            val p = textPaint(box.textHeight * 0.8f)
            fitText(p, code, box.width)
            val cy = bottom + box.textHeight / 2f
            canvas.drawText(code, box.left + box.width / 2f, cy - (p.ascent() + p.descent()) / 2f, p)
        }
        return bmp
    }

    private fun textPaint(size: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = size.coerceAtLeast(1f)
        letterSpacing = 0.15f
    }

    private fun fitText(p: Paint, text: String, maxWidth: Float) {
        val tw = p.measureText(text)
        if (tw > maxWidth && tw > 0f) p.textSize = p.textSize * maxWidth / tw
    }
}
