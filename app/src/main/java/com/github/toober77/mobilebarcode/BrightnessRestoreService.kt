package com.github.toober77.mobilebarcode

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * 燈泡把亮度調到最亮後啟動的短時前景服務：倒數 10 秒或螢幕關閉（先發生者）時恢復原本亮度。
 * Android 14+ 使用 shortService 類型（不需額外權限，系統上限約 3 分鐘，遠大於 10 秒）。
 */
class BrightnessRestoreService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var session: BoostSession? = null
    private var screenOffRegistered = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) session?.screenOff()?.let { finish() }
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            val s = session ?: return
            if (s.tick() != null) {
                finish()
            } else {
                showCountdown(s.remainingSeconds)
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                session?.manualStop()
                finish()
            }
            else -> start()
        }
        return START_NOT_STICKY
    }

    private fun start() {
        handler.removeCallbacks(ticker)
        BoostCountdownTracker.markActive()
        val s = BoostSession()
        session = s
        val notification = buildNotification(s.remainingSeconds)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        if (!screenOffRegistered) {
            // ACTION_SCREEN_OFF 只能在執行期註冊
            ContextCompat.registerReceiver(
                this, screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            screenOffRegistered = true
        }
        // 以服務實際開始倒數的時間為準（只會比調亮時記下的時間稍晚）
        SettingsStore(this).boostEndsAt = System.currentTimeMillis() + s.totalSeconds * 1000L
        BarcodeWidgetProvider.updateCountdown(this, s.remainingSeconds)
        handler.postDelayed(ticker, 1000)
    }

    private fun showCountdown(seconds: Int) {
        if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildNotification(seconds))
        }
        BarcodeWidgetProvider.updateCountdown(this, seconds)
    }

    /** Android 14+ shortService 逾時（理論上不會發生），一樣恢復亮度並結束。 */
    override fun onTimeout(startId: Int) {
        session?.systemTimeout()
        finish()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        session?.systemTimeout()
        finish()
    }

    private fun finish() {
        handler.removeCallbacks(ticker)
        val s = session
        session = null
        if (s?.shouldRestoreBrightness() == true) BrightnessController.restore(this)
        SettingsStore(this).boostEndsAt = 0L
        BoostCountdownTracker.markInactive()
        BarcodeWidgetProvider.updateAll(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        if (screenOffRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            screenOffRegistered = false
        }
        // 服務被系統提前結束時，仍盡量恢復亮度
        val hadSession = session != null
        session?.let {
            it.systemTimeout()
            session = null
            BrightnessController.restore(this)
            SettingsStore(this).boostEndsAt = 0L
        }
        BoostCountdownTracker.markInactive()
        if (hadSession) BarcodeWidgetProvider.updateAll(this)
        // 若服務在還沒開始倒數前就被結束，或恢復失敗，殘留的最亮狀態在這裡補恢復
        BrightnessController.recoverOrphanedBoostIfNeeded(this)
        super.onDestroy()
    }

    private fun buildNotification(seconds: Int): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm?.getNotificationChannel(CHANNEL_ID) == null) {
            nm?.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "亮度自動恢復", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "燈泡調到最亮後，倒數結束或關閉螢幕時自動恢復原本亮度"
                    setShowBadge(false)
                },
            )
        }
        val restoreNow = PendingIntent.getBroadcast(
            this, 10,
            Intent(this, BarcodeWidgetProvider::class.java)
                .setAction(BarcodeWidgetProvider.ACTION_TOGGLE_BRIGHTNESS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bulb_on)
            .setContentTitle("螢幕亮度已調到最亮")
            .setContentText("$seconds 秒後或關閉螢幕時自動恢復原本亮度")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "立即恢復", restoreNow)
            .build()
    }

    companion object {
        const val ACTION_START = "com.github.toober77.mobilebarcode.BOOST_START"
        const val ACTION_STOP = "com.github.toober77.mobilebarcode.BOOST_STOP"
        private const val CHANNEL_ID = "brightness_restore"
        private const val NOTIFICATION_ID = 1001

        /** 啟動倒數；成功回傳 true。被系統限制無法啟動前景服務時回傳 false。 */
        fun start(context: Context): Boolean = runCatching {
            ContextCompat.startForegroundService(
                context, Intent(context, BrightnessRestoreService::class.java).setAction(ACTION_START),
            )
        }.isSuccess

        fun stop(context: Context) {
            // 服務沒在執行時用 startService 送 STOP 可能被背景限制擋下，因此忽略錯誤
            runCatching {
                context.startService(
                    Intent(context, BrightnessRestoreService::class.java).setAction(ACTION_STOP),
                )
            }
        }
    }
}
