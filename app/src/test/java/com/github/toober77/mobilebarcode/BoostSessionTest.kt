package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoostSessionTest {
    @Test fun countsDownTenSecondsThenTimesOut() {
        val s = BoostSession()
        assertEquals(10, s.remainingSeconds)
        repeat(9) { assertNull(s.tick()) }
        assertEquals(1, s.remainingSeconds)
        assertEquals(BoostSession.EndReason.Timeout, s.tick())
        assertFalse(s.isActive)
        assertTrue(s.shouldRestoreBrightness())
        assertNull(s.tick()) // 結束後不再觸發
    }

    @Test fun screenOffBeforeTimeoutWins() {
        val s = BoostSession()
        repeat(3) { s.tick() }
        assertEquals(BoostSession.EndReason.ScreenOff, s.screenOff())
        assertTrue(s.shouldRestoreBrightness())
        repeat(20) { assertNull(s.tick()) }
        assertEquals(BoostSession.EndReason.ScreenOff, s.endReason)
    }

    @Test fun manualStopCancelsWithoutAutoRestore() {
        val s = BoostSession()
        s.tick()
        assertEquals(BoostSession.EndReason.Manual, s.manualStop())
        assertFalse(s.shouldRestoreBrightness()) // 手動點擊時已自行恢復
        assertNull(s.screenOff())
        assertNull(s.tick())
    }

    @Test fun endsOnlyOnce() {
        val s = BoostSession(totalSeconds = 1)
        assertEquals(BoostSession.EndReason.Timeout, s.tick())
        assertNull(s.screenOff())
        assertNull(s.systemTimeout())
        assertEquals(BoostSession.EndReason.Timeout, s.endReason)
    }

    @Test fun systemTimeoutRestores() {
        val s = BoostSession()
        assertEquals(BoostSession.EndReason.SystemTimeout, s.systemTimeout())
        assertTrue(s.shouldRestoreBrightness())
    }
}
