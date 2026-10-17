# MobileBarcode 手機條碼

在 Android 桌面顯示財政部電子發票「手機條碼」載具（Code 39），結帳時直接給店員掃。

## 功能

1. **桌面小工具**：顯示手機條碼圖案與號碼，可自由調整小工具大小；外圈有柔和的半透明漸層邊框。
2. **燈泡按鈕**：點一下把螢幕亮度調到最亮；再點一次恢復原本亮度（含原本的「自動亮度」設定）。燈泡亮起＝目前是最亮模式。
3. **全螢幕顯示**：點小工具上的條碼，會開啟滿版、橫向、最大亮度、螢幕不休眠的條碼畫面；點一下畫面即關閉。畫面固定橫向，不會因為手機倒過來而自動翻轉 180°。
4. **App 內設定**：
   - 輸入手機條碼並即時檢查格式（第一碼「/」＋ 7 碼 0-9、A-Z、`.`、`+`、`-`；只輸入 7 碼會自動補「/」）
   - 用「小工具／全螢幕（橫向）」分頁切換要調整哪個畫面，預覽會跟著切換成對應比例
   - **小工具與全螢幕各自有獨立設定**：條碼大小、高度、水平／垂直位置、邊緣留白、是否顯示號碼、號碼文字大小；也可直接在預覽上拖曳移動、兩指縮放
   - 設定自動儲存並立即更新小工具（從 v1.0.0 升級時，原本的共用設定會同時套用到兩邊）
   - 一鍵把小工具加到桌面

## 權限說明：修改系統設定

燈泡按鈕要調整「整支手機」的螢幕亮度，Android 規定必須由使用者手動允許 **修改系統設定**（`WRITE_SETTINGS`）：

1. 打開 App，按「前往開啟權限」（或第一次點小工具燈泡時會自動跳到設定頁）
2. 找到「手機條碼」→ 開啟「允許修改系統設定」
3. 返回 App（小工具會自動更新）

全螢幕條碼畫面只調整自己視窗的亮度，**不需要**這個權限。

## 建置

需求：JDK 17 以上、Android SDK（platform 35、build-tools 35）。

```bash
./gradlew testDebugUnitTest   # 單元測試
./gradlew assembleDebug       # 產生 app/build/outputs/apk/debug/app-debug.apk
```

- minSdk 26（Android 8.0）、targetSdk 35
- Kotlin + Jetpack Compose（App 畫面）、RemoteViews（小工具）
- 條碼以 [ZXing core](https://github.com/zxing/zxing) 的 Code 39 編碼產生，模組寬度取整數像素以確保邊緣清晰

## 程式結構

| 檔案 | 說明 |
| --- | --- |
| `CarrierCode.kt` | 手機條碼格式驗證與正規化 |
| `Code39.kt` | ZXing Code 39 編碼 |
| `BarcodeLayout.kt` | 位置／大小設定與版面計算（純 Kotlin，可單元測試） |
| `BarcodeRenderer.kt` | 將條碼畫成點陣圖（小工具、預覽、全螢幕共用） |
| `SettingsTarget.kt` | 小工具／全螢幕兩組設定，以及 v1.0.0 共用設定的移轉 |
| `SettingsStore.kt` | SharedPreferences 儲存設定與亮度狀態 |
| `BrightnessController.kt` | 系統亮度切換與還原 |
| `BarcodeWidgetProvider.kt` | 桌面小工具 |
| `FullscreenBarcodeActivity.kt` | 滿版橫向條碼畫面 |
| `MainActivity.kt` | 設定畫面 |

## 版本紀錄

- **v1.1.0**：小工具外圈半透明邊框；小工具與全螢幕設定分開（含號碼文字大小）；全螢幕固定橫向不隨感測器翻轉
- **v1.0.0**：第一版
