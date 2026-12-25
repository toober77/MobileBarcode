package com.github.toober77.mobilebarcode

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.provider.Settings

/** 透過系統設定調整整體螢幕亮度（需「修改系統設定」權限）。 */
object BrightnessController {

    fun canWrite(context: Context): Boolean = Settings.System.canWrite(context)

    fun manageWriteSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** 系統亮度設定的最大值；多數裝置是 255，部分廠商（如小米）較大。 */
    private fun maxBrightness(): Int {
        val res = Resources.getSystem()
        val id = res.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
        val v = if (id != 0) runCatching { res.getInteger(id) }.getOrDefault(255) else 255
        return if (v > 0) v else 255
    }

    /**
     * 切換亮度：未開啟時記下目前亮度與自動亮度模式並調到最亮；已開啟時恢復原本設定。
     * @return 切換後是否為「最亮」狀態；沒有權限時回傳 null。
     */
    fun toggle(context: Context): Boolean? {
        if (!canWrite(context)) return null
        return if (!SettingsStore(context).boostOn) { boost(context); true } else { restore(context); false }
    }

    /** 記下目前亮度與模式後調到最亮。 */
    fun boost(context: Context) {
        if (!canWrite(context)) return
        val store = SettingsStore(context)
        val cr = context.contentResolver
        if (!store.boostOn) {
            val prev = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
            val mode = Settings.System.getInt(
                cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            // 先同步保存原本設定與到期時間，再改系統亮度
            val expiresAt = System.currentTimeMillis() + BoostSession.DEFAULT_SECONDS * 1000L
            store.persistBoostStart(prev, mode, expiresAt)
            Settings.System.putInt(
                cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, maxBrightness())
        }
    }

    /** 恢復最亮前的亮度與自動亮度模式；不在最亮模式時不做事。 */
    fun restore(context: Context) {
        val store = SettingsStore(context)
        if (!store.boostOn) return
        if (!canWrite(context)) { store.clearBoostState(); return }
        writePreviousBrightness(context, store)
        store.clearBoostState()
    }

    private fun writePreviousBrightness(context: Context, store: SettingsStore) {
        val cr = context.contentResolver
        val prev = store.previousBrightness
        val mode = store.previousMode
        if (prev >= 0) Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, prev)
        if (mode >= 0) Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
    }

    /**
     * 檢查是否有殘留的最亮狀態（例如倒數期間 App 被系統或使用者強制關閉，服務來不及恢復），
     * 若有則自動恢復原本亮度、取消備援鬧鐘並刷新所有小工具。
     * 在 App 行程啟動、主畫面回到前景、小工具更新等時機呼叫；倒數仍在本行程正常進行時不會打斷。
     */
    fun recoverOrphanedBoostIfNeeded(context: Context) {
        val app = context.applicationContext
        runCatching {
            val store = SettingsStore(app)
            recoverOrphanedBoost(
                target = object : BoostRecoveryTarget {
                    override val isBoosted: Boolean get() = store.boostOn
                    override val boostExpiresAtMs: Long get() = store.boostEndsAt
                    override fun canWriteSettings(): Boolean = canWrite(app)
                    override fun restorePreviousBrightness() = writePreviousBrightness(app, store)
                    override fun clearBoostState() = store.clearBoostState()
                    override fun cancelBackupAlarm() = BarcodeWidgetProvider.cancelFallbackAlarm(app)
                    override fun refreshWidgets() = WidgetUpdater.updateAll(app)
                },
                isCountdownActiveInProcess = BoostCountdownTracker.isActiveInProcess,
                nowMs = System.currentTimeMillis(),
            )
        }
    }
}
