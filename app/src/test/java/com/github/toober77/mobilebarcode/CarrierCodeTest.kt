package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarrierCodeTest {
    @Test fun validCodes() {
        listOf("/ABC+123", "/1234567", "/A.B-C+D", "/ZZZZZZZ").forEach {
            assertTrue(it, CarrierCode.isValid(it))
            assertNull(CarrierCode.validationError(it))
        }
    }

    @Test fun invalidCodes() {
        listOf("", "ABC+1234", "/ABC123", "/ABC12345", "/abc+123", "/ABC 123", "/ABC*123", "//ABC123", "/ABC\$123")
            .forEach {
                assertFalse(it, CarrierCode.isValid(it))
                assertNotNull(it, CarrierCode.validationError(it))
            }
    }

    @Test fun normalizeUppercasesTrimsAndAddsSlash() {
        assertEquals("/ABC+123", CarrierCode.normalize(" /abc+123 "))
        assertEquals("/ABC+123", CarrierCode.normalize("abc+123"))
        assertEquals("/AB", CarrierCode.normalize("/ab"))
    }

    @Test fun errorMessages() {
        assertEquals("請輸入手機條碼", CarrierCode.validationError(""))
        assertEquals("手機條碼第一碼必須是「/」", CarrierCode.validationError("ABCDEFGH"))
        assertTrue(CarrierCode.validationError("/ABC")!!.contains("8 碼"))
    }
}
