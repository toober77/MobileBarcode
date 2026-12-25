package com.github.toober77.mobilebarcode

import androidx.compose.runtime.Composable

/**
 * github 發行版的更新功能入口：主畫面只透過這裡使用 GitHub Releases 檢查更新、下載與安裝。
 * play 發行版在 src/play 提供同名的空實作。
 */
internal object UpdateFeature {
    class State internal constructor(internal val ui: UpdateUiState)

    /** 建立更新狀態；開啟主畫面時會在背景靜默檢查（每天最多一次） */
    @Composable
    fun rememberState(): State {
        val ui = rememberUpdateUiState()
        return State(ui)
    }

    /** 標題列右上角的更新圖示（有新版時顯示小紅點）；點擊時呼叫 [onClick] */
    @Composable
    fun HeaderButton(state: State, onClick: () -> Unit) {
        UpdateHeaderButton(state.ui, onClick)
    }

    /** 頁面最下方的「應用程式更新」區塊 */
    @Composable
    fun Section(state: State) {
        UpdateCard(state.ui)
    }
}
