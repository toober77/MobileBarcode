package com.github.toober77.mobilebarcode

import androidx.compose.runtime.Composable

/**
 * play 發行版（Google Play）的空實作：不含任何自我更新程式與更新 UI，
 * 也不需要網路或安裝權限。github 發行版在 src/github 提供實際功能。
 */
internal object UpdateFeature {
    class State internal constructor()

    @Composable
    fun rememberState(): State = State()

    @Composable
    fun HeaderButton(state: State, onClick: () -> Unit) {
        // play 版不顯示更新圖示
    }

    @Composable
    fun Section(state: State) {
        // play 版不顯示「應用程式更新」區塊
    }
}
