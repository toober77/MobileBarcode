package com.github.toober77.mobilebarcode

import com.google.zxing.BinaryBitmap
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.oned.Code39Reader
import com.google.zxing.LuminanceSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Code39Test {
    @Test fun encodesAllAllowedCharacters() {
        val modules = Code39.encode("/AZ09.+-")
        assertTrue(modules.first())
        assertTrue(modules.last())
        // Code 39：(字數 + 前後 *) 個字元，每字元 12 模組 + 字元間 1 模組空白
        assertEquals((8 + 2) * 13 - 1, modules.size)
    }

    @Test fun roundTripDecode() {
        val code = "/ABC+123"
        val modules = Code39.encode(code)
        val quiet = Code39.QUIET_ZONE_MODULES
        val moduleW = 3
        val width = (modules.size + 2 * quiet) * moduleW
        val height = 20
        val pixels = ByteArray(width * height) { 0xFF.toByte() }
        for (y in 0 until height) for (i in modules.indices) if (modules[i]) {
            for (k in 0 until moduleW) pixels[y * width + (quiet + i) * moduleW + k] = 0
        }
        val source = object : LuminanceSource(width, height) {
            override fun getRow(y: Int, row: ByteArray?): ByteArray =
                pixels.copyOfRange(y * width, (y + 1) * width)
            override fun getMatrix(): ByteArray = pixels
        }
        val result = Code39Reader().decode(BinaryBitmap(HybridBinarizer(source)))
        assertEquals(code, result.text)
    }

}
