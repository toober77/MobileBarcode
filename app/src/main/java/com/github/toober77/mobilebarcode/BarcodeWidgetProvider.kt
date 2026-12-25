package com.github.toober77.mobilebarcode

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast

/** 三種小工具的共同基底：建立／縮放時重繪。 */
abstract class BaseWidgetProvider(private val kind: WidgetKind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // 行程被殺掉後，桌面重新整理小工具時補恢復殘留的最亮狀態（倒數進行中不會打斷）
        BrightnessController.recoverOrphanedBoostIfNeeded(context)
        ids.forEach { WidgetUpdater.update(context, manager, kind, it) }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        BrightnessController.recoverOrphanedBoostIfNeeded(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle,
    ) {
        WidgetUpdater.update(context, manager, kind, id)
    }
}

/** 條碼＋燈泡小工具（原本的小工具；類別名稱不可更改，否則已放到桌面的小工具會消失）。 */
class BarcodeWidgetProvider : BaseWidgetProvider(WidgetKind.BarcodeWithBulb) {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_AUTO_RESTORE) {
            // 前景服務無法啟動時的備援計時。
            // 若行程曾被殺掉又重啟，Application.onCreate 可能已先補恢復；restore 在非最亮狀態時不做事，不會重複寫回。
            BoostCountdownTracker.markInactive()
            if (SettingsStore(context).boostOn) BrightnessController.restore(context)
            SettingsStore(context).boostEndsAt = 0L
            updateAll(context)
            return
        }
        if (intent.action == ACTION_TOGGLE_BRIGHTNESS) {
            val result = BrightnessController.toggle(context)
            when (result) {
                true -> startAutoRestore(context)
                false -> {
                    // 手動第二次點擊：立即恢復並取消倒數
                    BrightnessRestoreService.stop(context)
                    cancelFallbackAlarm(context)
                    BoostCountdownTracker.markInactive()
                    SettingsStore(context).boostEndsAt = 0L
                }
                null -> {}
            }
            when (result) {
                null -> {
                    Toast.makeText(context, R.string.toast_need_permission, Toast.LENGTH_LONG).show()
                    runCatching {
                        context.startActivity(BrightnessController.manageWriteSettingsIntent(context))
                    }
                }
                true -> Toast.makeText(context, R.string.toast_brightness_on, Toast.LENGTH_SHORT).show()
                false -> Toast.makeText(context, R.string.toast_brightness_off, Toast.LENGTH_SHORT).show()
            }
            updateAll(context)
        }
    }

    companion object {
        /** 所有燈泡（含 1x1）都把點擊送到這個 receiver，狀態只在一處處理。 */
        const val ACTION_TOGGLE_BRIGHTNESS = "com.github.toober77.mobilebarcode.TOGGLE_BRIGHTNESS"
        const val ACTION_AUTO_RESTORE = "com.github.toober77.mobilebarcode.AUTO_RESTORE"

        private fun fallbackPendingIntent(context: Context) = PendingIntent.getBroadcast(
            context, 20,
            Intent(context, BarcodeWidgetProvider::class.java).setAction(ACTION_AUTO_RESTORE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun startAutoRestore(context: Context) {
            // 同步標記本行程的倒數已開始，避免服務尚未啟動前的小工具刷新誤判為殘留狀態
            BoostCountdownTracker.markActive()
            if (BrightnessRestoreService.start(context)) return
            // 備援：前景服務被系統擋下時用 AlarmManager（非精確，可能延遲數秒；不偵測關閉螢幕）
            val endsAt = System.currentTimeMillis() + BoostSession.DEFAULT_SECONDS * 1000L
            SettingsStore(context).boostEndsAt = endsAt
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            if (alarmManager == null) {
                // 沒有任何倒數可以負責恢復：取消標記，之後的檢查會補恢復
                BoostCountdownTracker.markInactive()
                return
            }
            alarmManager.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + BoostSession.DEFAULT_SECONDS * 1000L,
                fallbackPendingIntent(context),
            )
        }

        internal fun cancelFallbackAlarm(context: Context) {
            context.getSystemService(AlarmManager::class.java)?.cancel(fallbackPendingIntent(context))
        }

        /** 重繪所有種類的小工具（設定變更、亮度狀態變更時呼叫）。 */
        fun updateAll(context: Context) = WidgetUpdater.updateAll(context)

        /** 只更新所有燈泡的倒數秒數，不重繪條碼。 */
        fun updateCountdown(context: Context, seconds: Int) = WidgetUpdater.updateCountdown(context, seconds)
    }
}

/** 只有條碼、沒有燈泡的小工具。 */
class BarcodeOnlyWidgetProvider : BaseWidgetProvider(WidgetKind.BarcodeOnly)

/** 只有燈泡的 1x1 小工具。 */
class BulbWidgetProvider : BaseWidgetProvider(WidgetKind.BulbOnly)

enum class WidgetKind(
    val layout: Int,
    val hasBarcode: Boolean,
    val hasBulb: Boolean,
    val bulbOnIcon: Int = R.drawable.ic_bulb_on,
    val bulbOffIcon: Int = R.drawable.ic_bulb_off,
) {
    BarcodeWithBulb(R.layout.widget_barcode, true, true),
    BarcodeOnly(R.layout.widget_barcode_only, true, false),
    /** 1×1 燈泡：比照 ScreenLock 小工具的白色單色圖示（關＝70% 白外框燈泡、開＝實心白燈泡） */
    BulbOnly(R.layout.widget_bulb, false, true, R.drawable.ic_bulb_on_light, R.drawable.ic_bulb_off_light);

    val providerClass: Class<out AppWidgetProvider>
        get() = when (this) {
            BarcodeWithBulb -> BarcodeWidgetProvider::class.java
            BarcodeOnly -> BarcodeOnlyWidgetProvider::class.java
            BulbOnly -> BulbWidgetProvider::class.java
        }
}

object WidgetUpdater {

    private fun ids(context: Context, manager: AppWidgetManager, kind: WidgetKind): IntArray =
        manager.getAppWidgetIds(ComponentName(context, kind.providerClass))

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        for (kind in WidgetKind.entries) ids(context, manager, kind).forEach { update(context, manager, kind, it) }
    }

    fun updateCountdown(context: Context, seconds: Int) {
        val manager = AppWidgetManager.getInstance(context)
        for (kind in WidgetKind.entries.filter { it.hasBulb }) {
            val ids = ids(context, manager, kind)
            if (ids.isEmpty()) continue
            val views = RemoteViews(context.packageName, kind.layout)
            applyCountdown(views, seconds)
            views.setImageViewResource(R.id.widget_bulb, kind.bulbOnIcon)
            manager.partiallyUpdateAppWidget(ids, views)
        }
    }

    private fun applyCountdown(views: RemoteViews, seconds: Int) {
        if (seconds > 0) {
            views.setTextViewText(R.id.widget_countdown, "${seconds}s")
            views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_countdown, View.GONE)
        }
    }

    fun update(context: Context, manager: AppWidgetManager, kind: WidgetKind, id: Int) {
        val store = SettingsStore(context)
        val views = RemoteViews(context.packageName, kind.layout)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        if (kind.hasBarcode) {
            val code = store.code
            val density = context.resources.displayMetrics.density
            val opts = manager.getAppWidgetOptions(id)
            // 直向時寬度取 MIN_WIDTH、高度取 MAX_HEIGHT
            val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 250
            val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 110
            val (wPx, hPx) = WidgetSizing.barcodeBitmapSize(wDp, hDp, density, kind.hasBulb)
            val bitmap = BarcodeRenderer.render(
                code, store.settings(SettingsTarget.Widget), wPx, hPx,
                placeholder = context.getString(R.string.widget_not_set),
                background = Color.TRANSPARENT,
            )
            views.setImageViewBitmap(R.id.widget_barcode, bitmap)
            val barcodeIntent = if (CarrierCode.isValid(code)) {
                Intent(context, FullscreenBarcodeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            } else {
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            views.setOnClickPendingIntent(
                R.id.widget_barcode, PendingIntent.getActivity(context, 1, barcodeIntent, flags),
            )
        }

        if (kind.hasBulb) {
            views.setImageViewResource(
                R.id.widget_bulb,
                if (store.boostOn) kind.bulbOnIcon else kind.bulbOffIcon,
            )
            // 有權限 → 廣播切換亮度；沒權限 → 直接打開「修改系統設定」頁面（從小工具啟動 Activity 不受背景啟動限制）
            val bulbPending = if (BrightnessController.canWrite(context)) {
                PendingIntent.getBroadcast(
                    context, 2,
                    Intent(context, BarcodeWidgetProvider::class.java)
                        .setAction(BarcodeWidgetProvider.ACTION_TOGGLE_BRIGHTNESS),
                    flags,
                )
            } else {
                PendingIntent.getActivity(
                    context, 3, BrightnessController.manageWriteSettingsIntent(context), flags,
                )
            }
            views.setOnClickPendingIntent(R.id.widget_bulb_area, bulbPending)
            applyCountdown(
                views,
                WidgetSizing.remainingSeconds(store.boostOn, store.boostEndsAt, System.currentTimeMillis()),
            )
        }

        manager.updateAppWidget(id, views)
    }
}
