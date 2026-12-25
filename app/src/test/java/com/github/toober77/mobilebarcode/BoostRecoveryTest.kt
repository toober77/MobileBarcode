package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoostRecoveryTest {

    private class FakeTarget(
        override var isBoosted: Boolean,
        override var boostExpiresAtMs: Long,
        var canWrite: Boolean = true,
        var restoreThrows: Boolean = false,
    ) : BoostRecoveryTarget {
        var restoreCalls = 0
        var clearCalls = 0
        var cancelAlarmCalls = 0
        var refreshCalls = 0

        override fun canWriteSettings(): Boolean = canWrite
        override fun restorePreviousBrightness() {
            restoreCalls++
            if (restoreThrows) error("settings write failed")
        }
        override fun clearBoostState() {
            clearCalls++
            isBoosted = false
            boostExpiresAtMs = 0L
        }
        override fun cancelBackupAlarm() { cancelAlarmCalls++ }
        override fun refreshWidgets() { refreshCalls++ }
    }

    private val expiresAt = 110_000L

    // ---- 判斷邏輯 ----

    @Test fun notBoostedNeverRecovers() {
        assertFalse(shouldAutoRecoverBoost(false, false, 0, 0))
        assertFalse(shouldAutoRecoverBoost(false, true, 0, expiresAt))
        assertFalse(shouldAutoRecoverBoost(false, false, expiresAt + 1, expiresAt))
    }

    @Test fun activeCountdownInProcessIsNotInterrupted() {
        assertFalse(shouldAutoRecoverBoost(true, true, expiresAt - 10_000, expiresAt))
        assertFalse(shouldAutoRecoverBoost(true, true, expiresAt - 1, expiresAt))
    }

    @Test fun processRestartedRecoversEvenBeforeExpiry() {
        // 本行程沒有倒數在跑，代表 App 曾被殺掉或重啟
        assertTrue(shouldAutoRecoverBoost(true, false, expiresAt - 5_000, expiresAt))
    }

    @Test fun expiredRecoversEvenIfCountdownFlagStillSet() {
        assertTrue(shouldAutoRecoverBoost(true, true, expiresAt, expiresAt))
        assertTrue(shouldAutoRecoverBoost(true, true, expiresAt + 60_000, expiresAt))
    }

    @Test fun missingExpiryFromOlderVersionRecovers() {
        // 舊版被殺掉時可能沒記下到期時間（0），視為已過期
        assertTrue(shouldAutoRecoverBoost(true, true, 1_000, 0))
    }

    // ---- 恢復行為 ----

    @Test fun notBoostedIsNoOp() {
        val t = FakeTarget(isBoosted = false, boostExpiresAtMs = 0)
        assertFalse(recoverOrphanedBoost(t, isCountdownActiveInProcess = false, nowMs = 5_000))
        assertEquals(0, t.restoreCalls)
        assertEquals(0, t.clearCalls)
        assertEquals(0, t.cancelAlarmCalls)
        assertEquals(0, t.refreshCalls)
    }

    @Test fun countingDownInProcessIsNoOp() {
        val t = FakeTarget(isBoosted = true, boostExpiresAtMs = expiresAt)
        assertFalse(recoverOrphanedBoost(t, isCountdownActiveInProcess = true, nowMs = expiresAt - 3_000))
        assertTrue(t.isBoosted)
        assertEquals(0, t.restoreCalls)
        assertEquals(0, t.clearCalls)
        assertEquals(0, t.refreshCalls)
    }

    @Test fun killedProcessRecoversAndCleansUp() {
        val t = FakeTarget(isBoosted = true, boostExpiresAtMs = expiresAt)
        assertTrue(recoverOrphanedBoost(t, isCountdownActiveInProcess = false, nowMs = expiresAt - 3_000))
        assertEquals(1, t.restoreCalls)
        assertFalse(t.isBoosted)
        assertEquals(0L, t.boostExpiresAtMs)
        assertEquals(1, t.cancelAlarmCalls)
        assertEquals(1, t.refreshCalls)
    }

    @Test fun expiredWhileProcessAliveRecovers() {
        val t = FakeTarget(isBoosted = true, boostExpiresAtMs = expiresAt)
        assertTrue(recoverOrphanedBoost(t, isCountdownActiveInProcess = true, nowMs = expiresAt + 1))
        assertEquals(1, t.restoreCalls)
        assertFalse(t.isBoosted)
    }

    @Test fun recoveryIsIdempotent() {
        val t = FakeTarget(isBoosted = true, boostExpiresAtMs = expiresAt)
        assertTrue(recoverOrphanedBoost(t, false, expiresAt - 3_000))
        // 例如備援鬧鐘稍後才觸發，或再次回到主畫面
        assertFalse(recoverOrphanedBoost(t, false, expiresAt - 2_000))
        assertFalse(recoverOrphanedBoost(t, false, expiresAt + 5_000))
        assertEquals(1, t.restoreCalls)
        assertEquals(1, t.clearCalls)
    }

    @Test fun permissionRevokedClearsStaleStateWithoutWriting() {
        val t = FakeTarget(isBoosted = true, boostExpiresAtMs = expiresAt, canWrite = false)
        assertTrue(recoverOrphanedBoost(t, false, expiresAt - 3_000))
        assertEquals(0, t.restoreCalls)
        assertFalse(t.isBoosted)
        assertEquals(1, t.refreshCalls)
    }

    @Test fun restoreFailureStillClearsStaleState() {
        val t = FakeTarget(isBoosted = true, boostExpiresAtMs = expiresAt, restoreThrows = true)
        assertTrue(recoverOrphanedBoost(t, false, expiresAt - 3_000))
        assertFalse(t.isBoosted)
        assertEquals(1, t.cancelAlarmCalls)
    }

    @Test fun trackerStartsInactiveLikeAFreshProcess() {
        assertFalse(BoostCountdownTracker.isActiveInProcess)
        BoostCountdownTracker.markActive()
        assertTrue(BoostCountdownTracker.isActiveInProcess)
        BoostCountdownTracker.markInactive()
        assertFalse(BoostCountdownTracker.isActiveInProcess)
    }
}
