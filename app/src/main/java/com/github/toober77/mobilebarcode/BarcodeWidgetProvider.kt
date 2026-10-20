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
import kotlin.math.roundToInt

class BarcodeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle,
    ) {
        updateWidget(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_AUTO_RESTORE) {
            // 前景服務無法啟動時的備援計時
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
        const val ACTION_TOGGLE_BRIGHTNESS = "com.github.toober77.mobilebarcode.TOGGLE_BRIGHTNESS"
        const val ACTION_AUTO_RESTORE = "com.github.toober77.mobilebarcode.AUTO_RESTORE"

        private fun fallbackPendingIntent(context: Context) = PendingIntent.getBroadcast(
            context, 20,
            Intent(context, BarcodeWidgetProvider::class.java).setAction(ACTION_AUTO_RESTORE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun startAutoRestore(context: Context) {
            if (BrightnessRestoreService.start(context)) return
            // 備援：前景服務被系統擋下時用 AlarmManager（非精確，可能延遲數秒；不偵測關閉螢幕）
            val endsAt = System.currentTimeMillis() + BoostSession.DEFAULT_SECONDS * 1000L
            SettingsStore(context).boostEndsAt = endsAt
            context.getSystemService(AlarmManager::class.java)?.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + BoostSession.DEFAULT_SECONDS * 1000L,
                fallbackPendingIntent(context),
            )
        }

        private fun cancelFallbackAlarm(context: Context) {
            context.getSystemService(AlarmManager::class.java)?.cancel(fallbackPendingIntent(context))
        }

        /** 只更新燈泡下方的倒數秒數，不重繪條碼。 */
        fun updateCountdown(context: Context, seconds: Int) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BarcodeWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = RemoteViews(context.packageName, R.layout.widget_barcode)
            applyCountdown(views, seconds)
            views.setImageViewResource(R.id.widget_bulb, R.drawable.ic_bulb_on)
            manager.partiallyUpdateAppWidget(ids, views)
        }

        private fun applyCountdown(views: RemoteViews, seconds: Int) {
            if (seconds > 0) {
                views.setTextViewText(R.id.widget_countdown, "${seconds}s")
                views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_countdown, View.GONE)
            }
        }
        private const val BULB_WIDTH_DP = 44
        /** 外圈半透明邊框（widget_background 的 inset），四邊各 8dp */
        private const val FRAME_DP = 8
        /**
         * 條碼圖與白色卡片邊緣的距離（widget_barcode 的 padding），四邊各 4dp。
         * 白色卡片圓角半徑 12dp：矩形角落內縮 4dp 後距圓心 8√2 ≈ 11.3dp < 12dp，
         * 因此條碼區域永遠落在圓角內，不會被裁切。
         */
        private const val CONTENT_INSET_DP = 4
        /** 避免超過 RemoteViews 點陣圖大小限制 */
        private const val MAX_BITMAP_SIDE = 1400

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BarcodeWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = SettingsStore(context)
            val code = store.code
            val density = context.resources.displayMetrics.density
            val opts = manager.getAppWidgetOptions(id)
            // 直向時寬度取 MIN_WIDTH、高度取 MAX_HEIGHT
            val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 250
            val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 110
            var wPx = ((wDp - BULB_WIDTH_DP - 2 * FRAME_DP - 2 * CONTENT_INSET_DP) * density).roundToInt().coerceAtLeast(1)
            var hPx = ((hDp - 2 * FRAME_DP - 2 * CONTENT_INSET_DP) * density).roundToInt().coerceAtLeast(1)
            val big = maxOf(wPx, hPx)
            if (big > MAX_BITMAP_SIDE) {
                wPx = wPx * MAX_BITMAP_SIDE / big; hPx = hPx * MAX_BITMAP_SIDE / big
            }
            val bitmap = BarcodeRenderer.render(
                code, store.settings(SettingsTarget.Widget), wPx, hPx,
                placeholder = context.getString(R.string.widget_not_set),
                background = Color.TRANSPARENT,
            )

            val views = RemoteViews(context.packageName, R.layout.widget_barcode)
            views.setImageViewBitmap(R.id.widget_barcode, bitmap)
            views.setImageViewResource(
                R.id.widget_bulb,
                if (store.boostOn) R.drawable.ic_bulb_on else R.drawable.ic_bulb_off,
            )

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val barcodeIntent = if (CarrierCode.isValid(code)) {
                Intent(context, FullscreenBarcodeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            } else {
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            views.setOnClickPendingIntent(
                R.id.widget_barcode, PendingIntent.getActivity(context, 1, barcodeIntent, flags),
            )

            // 有權限 → 廣播切換亮度；沒權限 → 直接打開「修改系統設定」頁面（從小工具啟動 Activity 不受背景啟動限制）
            val bulbPending = if (BrightnessController.canWrite(context)) {
                PendingIntent.getBroadcast(
                    context, 2,
                    Intent(context, BarcodeWidgetProvider::class.java).setAction(ACTION_TOGGLE_BRIGHTNESS),
                    flags,
                )
            } else {
                PendingIntent.getActivity(
                    context, 3, BrightnessController.manageWriteSettingsIntent(context), flags,
                )
            }
            views.setOnClickPendingIntent(R.id.widget_bulb_area, bulbPending)
            val remainingMs = store.boostEndsAt - System.currentTimeMillis()
            applyCountdown(
                views,
                if (store.boostOn && remainingMs > 0) ((remainingMs + 999) / 1000).toInt() else 0,
            )

            manager.updateAppWidget(id, views)
        }
    }
}
