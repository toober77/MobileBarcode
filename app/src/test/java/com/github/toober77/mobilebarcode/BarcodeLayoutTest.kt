package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeLayoutTest {
    private val eps = 0.01f

    @Test fun centeredByDefault() {
        val b = BarcodeLayout.compute(1000f, 500f, BarcodeSettings(scale = 0.5f, heightRatio = 0.2f, margin = 0f, showText = false))
        assertEquals(500f, b.width, eps)
        assertEquals(100f, b.barHeight, eps)
        assertEquals(250f, b.left, eps)
        assertEquals(200f, b.top, eps)
    }

    @Test fun offsetsMoveToEdgesRespectingMargin() {
        val s = BarcodeSettings(scale = 0.5f, heightRatio = 0.2f, margin = 0.1f, showText = false)
        val left = BarcodeLayout.compute(1000f, 500f, s.copy(offsetX = -1f, offsetY = -1f))
        assertEquals(100f, left.left, eps)
        assertEquals(50f, left.top, eps)
        val right = BarcodeLayout.compute(1000f, 500f, s.copy(offsetX = 1f, offsetY = 1f))
        assertEquals(900f, right.left + right.width, eps)
        assertEquals(450f, right.top + right.height, eps)
    }

    @Test fun shrinksToFitHeight() {
        val b = BarcodeLayout.compute(1000f, 100f, BarcodeSettings(scale = 1f, heightRatio = 0.5f, margin = 0f, showText = true))
        assertEquals(100f, b.height, eps)
        assertTrue(b.width < 1000f)
        assertEquals(b.barHeight * BarcodeSettings.DEFAULT_TEXT_SIZE, b.textHeight, eps)
    }

    @Test fun textSizeControlsTextHeight() {
        val s = BarcodeSettings(scale = 0.5f, heightRatio = 0.2f, margin = 0f, showText = true, textSize = 0.5f)
        val b = BarcodeLayout.compute(1000f, 500f, s)
        assertEquals(50f, b.textHeight, eps)
        assertEquals(0f, BarcodeLayout.compute(1000f, 500f, s.copy(showText = false)).textHeight, eps)
    }

    @Test fun clampsOutOfRangeValues() {
        val s = BarcodeSettings(scale = 5f, heightRatio = -1f, offsetX = 3f, offsetY = -3f, margin = 1f, textSize = 9f).clamped()
        assertEquals(BarcodeSettings.MAX_SCALE, s.scale, eps)
        assertEquals(BarcodeSettings.MIN_HEIGHT_RATIO, s.heightRatio, eps)
        assertEquals(1f, s.offsetX, eps)
        assertEquals(-1f, s.offsetY, eps)
        assertEquals(BarcodeSettings.MAX_MARGIN, s.margin, eps)
        assertEquals(BarcodeSettings.MAX_TEXT_SIZE, s.textSize, eps)
    }

    @Test fun dragConvertsPixelsToOffset() {
        val s = BarcodeSettings(scale = 0.5f, heightRatio = 0.2f, margin = 0f, showText = false)
        // 可移動空間 500px，往右拖 125px → offset +0.5
        val moved = BarcodeLayout.dragToOffset(1000f, 500f, s, 125f, 0f)
        assertEquals(0.5f, moved.offsetX, eps)
        assertEquals(1f, BarcodeLayout.dragToOffset(1000f, 500f, s, 5000f, 0f).offsetX, eps)
    }

    @Test fun moduleWidthIsIntegerAndAtLeastOne() {
        assertEquals(3, BarcodeLayout.moduleWidth(400f, 120))
        assertEquals(1, BarcodeLayout.moduleWidth(10f, 120))
    }
}
