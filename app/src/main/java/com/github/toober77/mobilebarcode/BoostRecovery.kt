package com.github.toober77.mobilebarcode

import java.util.concurrent.atomic.AtomicBoolean

/**
 * 判斷殘留的「最亮模式」是否該自動補恢復（純 Kotlin，可單元測試）。
 *
 * - 不在最亮模式：不做事。
 * - 本行程的倒數仍在進行且尚未到期：倒數合法進行中，不打斷。
 * - 其他情況（本行程沒有倒數在跑＝App 曾被殺掉或重啟；或倒數時間已過）：自動恢復。
 */
fun shouldAutoRecoverBoost(
    isBoosted: Boolean,
    isCountdownActiveInProcess: Boolean,
    nowMs: Long,
    boostExpiresAtMs: Long,
): Boolean {
    if (!isBoosted) return false
    if (isCountdownActiveInProcess && nowMs < boostExpiresAtMs) return false
    return true
}

/**
 * 本行程內是否有倒數正在進行（前景服務倒數，或服務無法啟動時的備援鬧鐘）。
 * 只存在記憶體中：行程被殺掉後重新啟動時一定是 false，因此殘留的最亮狀態會被判定為需要恢復。
 */
object BoostCountdownTracker {
    private val active = AtomicBoolean(false)

    val isActiveInProcess: Boolean get() = active.get()

    fun markActive() = active.set(true)
    fun markInactive() = active.set(false)
}

/** 自動補恢復需要的操作；正式環境由 [BrightnessController] 以 Android API 實作，測試以假物件取代。 */
interface BoostRecoveryTarget {
    val isBoosted: Boolean
    val boostExpiresAtMs: Long
    fun canWriteSettings(): Boolean
    /** 寫回調亮前的亮度與自動亮度模式。 */
    fun restorePreviousBrightness()
    /** 清除保存的最亮狀態（含到期時間）。 */
    fun clearBoostState()
    fun cancelBackupAlarm()
    fun refreshWidgets()
}

/**
 * 若最亮狀態已殘留（倒數不在本行程進行，或已過期），恢復原本亮度並清除狀態。
 * @return 是否執行了恢復。恢復後狀態已清除，重複呼叫不會再次寫回亮度。
 */
fun recoverOrphanedBoost(
    target: BoostRecoveryTarget,
    isCountdownActiveInProcess: Boolean,
    nowMs: Long,
): Boolean {
    if (!shouldAutoRecoverBoost(
            target.isBoosted, isCountdownActiveInProcess, nowMs, target.boostExpiresAtMs,
        )
    ) {
        return false
    }
    // 權限被收回時無法寫回亮度，但仍要清除殘留狀態，避免燈泡一直顯示為亮起
    if (target.canWriteSettings()) {
        runCatching { target.restorePreviousBrightness() }
    }
    target.clearBoostState()
    target.cancelBackupAlarm()
    target.refreshWidgets()
    return true
}
