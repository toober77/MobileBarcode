package com.github.toober77.mobilebarcode

import android.app.Application

/**
 * 任何冷啟動（開啟 App、小工具廣播、鬧鐘等）都會先執行這裡：
 * 若上次最亮模式的倒數因行程被殺掉而沒有恢復亮度，立即補恢復原本亮度。
 */
class MobileBarcodeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        BrightnessController.recoverOrphanedBoostIfNeeded(this)
    }
}
