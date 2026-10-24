package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSizingTest {
    @Test fun barcodeOnlyWidgetUsesFullWidth() {
        val (withBulbW, withBulbH) = WidgetSizing.barcodeBitmapSize(250, 110, 1f, hasBulb = true)
        val (onlyW, onlyH) = WidgetSizing.barcodeBitmapSize(250, 110, 1f, hasBulb = false)
        assertEquals(250 - 44 - 16 - 8, withBulbW)
        assertEquals(250 - 16 - 8, onlyW)
        assertEquals(WidgetSizing.BULB_WIDTH_DP, onlyW - withBulbW)
        assertEquals(110 - 16 - 8, withBulbH)
        assertEquals(withBulbH, onlyH)
    }

    @Test fun scalesWithDensity() {
        assertEquals(226 * 3 to 86 * 3, WidgetSizing.barcodeBitmapSize(250, 110, 3f, hasBulb = false))
    }

    @Test fun capsHugeBitmapsKeepingAspect() {
        val (w, h) = WidgetSizing.barcodeBitmapSize(1000, 400, 4f, hasBulb = false)
        assertEquals(WidgetSizing.MAX_BITMAP_SIDE, w)
        assertTrue(h in 1 until w)
        val ratio = (976f * 4) / (376f * 4)
        assertEquals(ratio, w.toFloat() / h, 0.02f)
    }

    @Test fun neverZeroForTinyWidgets() {
        val (w, h) = WidgetSizing.barcodeBitmapSize(10, 10, 1f, hasBulb = true)
        assertEquals(1, w); assertEquals(1, h)
    }

    @Test fun remainingSecondsRoundsUpAndStopsAtZero() {
        assertEquals(10, WidgetSizing.remainingSeconds(true, 10_000, 0))
        assertEquals(10, WidgetSizing.remainingSeconds(true, 10_000, 1))
        assertEquals(1, WidgetSizing.remainingSeconds(true, 10_000, 9_999))
        assertEquals(0, WidgetSizing.remainingSeconds(true, 10_000, 10_000))
        assertEquals(0, WidgetSizing.remainingSeconds(false, 10_000, 0))
        assertEquals(0, WidgetSizing.remainingSeconds(true, 0, 0))
    }
}
