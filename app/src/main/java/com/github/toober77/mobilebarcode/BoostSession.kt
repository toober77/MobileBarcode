package com.github.toober77.mobilebarcode

/**
 * 「最亮模式」自動恢復的倒數邏輯（純 Kotlin，可單元測試）。
 * 每秒呼叫一次 [tick]；倒數到 0、螢幕關閉或手動停止時回傳應該恢復亮度的原因，且只會回傳一次。
 */
class BoostSession(val totalSeconds: Int = DEFAULT_SECONDS) {
    enum class EndReason { Timeout, ScreenOff, Manual, SystemTimeout }

    var remainingSeconds: Int = totalSeconds
        private set
    var endReason: EndReason? = null
        private set
    val isActive: Boolean get() = endReason == null

    /** 經過 1 秒；倒數結束時回傳 [EndReason.Timeout]，否則回傳 null。 */
    fun tick(): EndReason? {
        if (!isActive) return null
        remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
        return if (remainingSeconds == 0) end(EndReason.Timeout) else null
    }

    fun screenOff(): EndReason? = end(EndReason.ScreenOff)
    fun manualStop(): EndReason? = end(EndReason.Manual)
    fun systemTimeout(): EndReason? = end(EndReason.SystemTimeout)

    private fun end(reason: EndReason): EndReason? {
        if (!isActive) return null
        endReason = reason
        return reason
    }

    /** 手動停止時使用者已自行處理亮度；其他原因都需要自動恢復。 */
    fun shouldRestoreBrightness(): Boolean = endReason != null && endReason != EndReason.Manual

    companion object {
        const val DEFAULT_SECONDS = 10
    }
}
