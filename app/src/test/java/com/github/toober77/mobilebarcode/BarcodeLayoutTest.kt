package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeLayoutTest {
    private val eps = 0.01f

    @Test fun centeredByDefault() {
        val b = BarcodeLayout.compute(1000f, 500f, BarcodeSettings(width = 0.5f, height = 0.2f, showText = false))
        assertEquals(500f, b.width, eps)
        assertEquals(100f, b.barHeight, eps)
        assertEquals(250f, b.left, eps)
        assertEquals(200f, b.top, eps)
    }

    @Test fun widthAndHeightAreIndependent() {
        val base = BarcodeSettings(width = 0.5f, height = 0.4f, showText = false)
        val wider = BarcodeLayout.compute(1000f, 500f, base.copy(width = 0.9f))
        assertEquals(900f, wider.width, eps)
        assertEquals(200f, wider.barHeight, eps) // 高度不受寬度影響
        val taller = BarcodeLayout.compute(1000f, 500f, base.copy(height = 0.8f))
        assertEquals(500f, taller.width, eps)
        assertEquals(400f, taller.barHeight, eps)
    }

    @Test fun offsetsMoveToEdges() {
        val s = BarcodeSettings(width = 0.5f, height = 0.2f, showText = false)
        val tl = BarcodeLayout.compute(1000f, 500f, s.copy(offsetX = -1f, offsetY = -1f))
        assertEquals(0f, tl.left, eps)
        assertEquals(0f, tl.top, eps)
        val br = BarcodeLayout.compute(1000f, 500f, s.copy(offsetX = 1f, offsetY = 1f))
        assertEquals(1000f, br.left + br.width, eps)
        assertEquals(500f, br.top + br.height, eps)
    }

    @Test fun alwaysStaysInsideCanvas() {
        for (w in listOf(0.2f, 1f)) for (h in listOf(0.1f, 1f)) for (ox in listOf(-1f, 1f)) for (oy in listOf(-1f, 1f)) {
            val b = BarcodeLayout.compute(400f, 200f, BarcodeSettings(w, h, ox, oy, true, 0.5f))
            assertTrue(b.left >= -eps && b.top >= -eps)
            assertTrue(b.left + b.width <= 400f + eps && b.top + b.height <= 200f + eps)
        }
    }

    @Test fun shrinksOnlyHeightWhenTooTall() {
        val b = BarcodeLayout.compute(1000f, 100f, BarcodeSettings(width = 1f, height = 1f, showText = true))
        assertEquals(100f, b.height, eps)
        assertEquals(1000f, b.width, eps)
        assertEquals(b.barHeight * BarcodeSettings.DEFAULT_TEXT_SIZE, b.textHeight, eps)
    }

    @Test fun textSizeControlsTextHeight() {
        val s = BarcodeSettings(width = 0.5f, height = 0.2f, showText = true, textSize = 0.5f)
        assertEquals(50f, BarcodeLayout.compute(1000f, 500f, s).textHeight, eps)
        assertEquals(0f, BarcodeLayout.compute(1000f, 500f, s.copy(showText = false)).textHeight, eps)
    }

    @Test fun clampsOutOfRangeValues() {
        val s = BarcodeSettings(width = 5f, height = -1f, offsetX = 3f, offsetY = -3f, textSize = 9f).clamped()
        assertEquals(BarcodeSettings.MAX_WIDTH, s.width, eps)
        assertEquals(BarcodeSettings.MIN_HEIGHT, s.height, eps)
        assertEquals(1f, s.offsetX, eps)
        assertEquals(-1f, s.offsetY, eps)
        assertEquals(BarcodeSettings.MAX_TEXT_SIZE, s.textSize, eps)
    }

    @Test fun pinchZoomScalesWidthAndHeightTogether() {
        val z = BarcodeSettings(width = 0.4f, height = 0.3f).zoomed(1.5f)
        assertEquals(0.6f, z.width, eps)
        assertEquals(0.45f, z.height, eps)
        val capped = BarcodeSettings(width = 0.9f, height = 0.3f).zoomed(2f)
        assertEquals(1f, capped.width, eps)
    }

    @Test fun dragConvertsPixelsToOffset() {
        val s = BarcodeSettings(width = 0.5f, height = 0.2f, showText = false)
        // 可移動空間 500px，往右拖 125px → offset +0.5
        assertEquals(0.5f, BarcodeLayout.dragToOffset(1000f, 500f, s, 125f, 0f).offsetX, eps)
        assertEquals(1f, BarcodeLayout.dragToOffset(1000f, 500f, s, 5000f, 0f).offsetX, eps)
    }

    @Test fun moduleWidthIsIntegerAndAtLeastOne() {
        assertEquals(3, BarcodeLayout.moduleWidth(400f, 120))
        assertEquals(1, BarcodeLayout.moduleWidth(10f, 120))
    }
}
