# MobileBarcode 手機條碼

在 Android 桌面顯示財政部電子發票「手機條碼」載具（Code 39），結帳時直接給店員掃。

## 功能

1. **桌面小工具**：顯示手機條碼圖案與號碼，可自由調整小工具大小；外圈有柔和的半透明漸層邊框；條碼一定落在白色圓角卡片內，不會被圓角裁切。
2. **燈泡按鈕**：點一下把螢幕亮度調到最亮；再點一次恢復原本亮度（含原本的「自動亮度」設定）。燈泡亮起＝目前是最亮模式。
   - **自動恢復**：調到最亮後 10 秒，或關閉螢幕時（先發生者），會自動恢復原本亮度；燈泡下方會顯示剩餘秒數。倒數期間再點一次燈泡會立即恢復並取消倒數。
   - **被中斷時自動補恢復**：調到最亮前會先同步保存原本亮度、自動亮度模式與到期時間。若倒數期間 App 被系統或使用者強制關閉，下次 App 行程啟動（開啟 App、小工具更新、鬧鐘等）、回到主畫面或桌面重新整理小工具時，會自動恢復原本亮度並重設燈泡狀態；倒數仍正常進行時不會被打斷。
   - 倒數期間有一個短時前景服務，Android 13 以上若有開啟本 App 的通知，會顯示「螢幕亮度已調到最亮」通知（含「立即恢復」按鈕）；沒開通知也不影響自動恢復。
3. **全螢幕顯示**：點小工具上的條碼，會開啟滿版、橫向、最大亮度、螢幕不休眠的條碼畫面；點一下畫面即關閉。畫面固定橫向，不會因為手機倒過來而自動翻轉 180°。
4. **App 內設定**：
   - 輸入手機條碼並即時檢查格式（第一碼「/」＋ 7 碼 0-9、A-Z、`.`、`+`、`-`；只輸入 7 碼會自動補「/」）
   - 用「小工具／全螢幕（橫向）」分頁切換要調整哪個畫面，預覽會跟著切換成對應比例
   - **小工具與全螢幕各自有獨立設定**：條碼寬度、條碼高度（兩者互相獨立）、水平／垂直位置、是否顯示號碼、號碼文字大小；也可直接在預覽上拖曳移動、兩指縮放（寬高等比例）
   - 設定自動儲存並立即更新小工具；從舊版升級時設定會自動換算，條碼位置與大小維持原樣
   - 一鍵把小工具加到桌面
5. **不打擾的檢查更新**（v1.6.0，僅 GitHub 發行版）：
   - 開啟 App 主畫面時，背景靜默查詢 GitHub Releases 最新版本，每天最多一次；查詢失敗會安靜略過，不會顯示任何錯誤
   - **不會自動跳出更新提示**，也不會在桌面小工具或全螢幕條碼畫面檢查更新，結帳顯示條碼不受影響
   - 唯一的更新入口是畫面最下方的「應用程式更新」（由 AppUpdater 提供），顯示目前版本；有新版本時會加上小紅點並顯示新版號，點一下會開啟更新視窗。檢查完成或更新狀態改變時，小紅點與版本資訊會即時同步
   - 更新視窗（v1.7.0 起由共用元件 [AppUpdater](https://github.com/toober77/AppUpdater) 提供）顯示目前版本、最新版本與更新說明，開啟時會自動檢查，有新版本時可按「下載並安裝」：顯示下載進度（可取消），下載完成後開啟系統安裝畫面；若尚未允許「安裝未知的應用程式」，會先引導前往開啟，返回後自動繼續下載。更新視窗左下角可開啟 GitHub 發佈頁（GitHub 發行版）或 Google Play（Play 發行版）
6. **更新說明**（v1.7.0）：更新後第一次從桌面圖示開啟 App 時，會顯示這次改了什麼，只顯示一次（第一次安裝不顯示；從小工具或全螢幕條碼開啟時不顯示）；之後開啟更新視窗也可查看目前版本的更新說明。

## 三種桌面小工具

在桌面小工具清單中找到「手機條碼」，或在 App 內「新增小工具到桌面」選擇：

| 小工具 | 說明 |
| --- | --- |
| **手機條碼＋燈泡**（4×2） | 條碼＋右側燈泡按鈕（原本的小工具） |
| **手機條碼（僅條碼）**（4×2，可縮放） | 只有條碼，寬度全部給條碼；點條碼全螢幕顯示 |
| **亮度燈泡**（1×1，可縮放） | 只有燈泡按鈕，功能與上面的燈泡完全相同；外觀比照 ScreenLock 小工具（透明底、淡白細外框、白色單色燈泡圖示，亮起時為實心白色） |

- 兩種條碼小工具共用 App 內「小工具」那一組位置／大小／文字設定
- 所有燈泡（含 1×1）狀態同步：任一個按下，全部一起亮起、顯示倒數、一起恢復

## 下載

最新版 APK：[GitHub Releases](https://github.com/toober77/MobileBarcode/releases/latest)。直接覆蓋安裝即可，設定會保留。

## 發行版本（productFlavors）

專案以 Gradle `productFlavors`（維度 `distribution`）分成兩個發行變體，套件名都是 `com.github.toober77.mobilebarcode`：

| 變體 | 用途 | 檢查更新 | 權限 |
| --- | --- | --- | --- |
| `github` | 發佈到 GitHub Releases 的 APK | 有：AppUpdater `updater-github`，GitHub Releases 靜默／手動檢查、下載並安裝更新 | 另含 `INTERNET`、`REQUEST_INSTALL_PACKAGES` 與更新用的 `FileProvider`（由 `updater-github` 自動合併） |
| `play` | 日後上架 Google Play 的 AAB | AppUpdater `updater-play`：Google Play 應用程式內更新，無法使用時改開 Play 商店頁；不下載 APK | 不含 `REQUEST_INSTALL_PACKAGES` 與更新用的 `FileProvider` |

主畫面（即設定畫面）唯一的更新入口直接使用 AppUpdater `updater-compose` 的 `AboutUpdateSection`（最下方的「應用程式更新」列），兩個變體的程式碼相同。

### 共用更新元件 AppUpdater（git submodule）

檢查更新與更新說明使用共用元件 [toober77/AppUpdater](https://github.com/toober77/AppUpdater)（git submodule，目前固定在 v1.1.1，位於 `AppUpdater/`）。下載原始碼請加上 `--recursive`：

```bash
git clone --recursive https://github.com/toober77/MobileBarcode.git

# 已經下載好的：
git submodule update --init
```

## 權限說明

### 修改系統設定

燈泡按鈕要調整「整支手機」的螢幕亮度，Android 規定必須由使用者手動允許 **修改系統設定**（`WRITE_SETTINGS`）：

1. 打開 App，按「前往開啟權限」（或第一次點小工具燈泡時會自動跳到設定頁）
2. 找到「手機條碼」→ 開啟「允許修改系統設定」
3. 返回 App（小工具會自動更新）

全螢幕條碼畫面只調整自己視窗的亮度，**不需要**這個權限。

### 網路與安裝更新（僅 GitHub 發行版）

以下兩個權限只存在於 `github` 變體（由 AppUpdater 的 `updater-github` 合併進來）；`play` 變體不含這兩個權限。

- **網際網路**（`INTERNET`）：只用於查詢 GitHub Releases 是否有新版本，以及下載更新的 APK
- **安裝未知的應用程式**（`REQUEST_INSTALL_PACKAGES`）：使用者主動按下「下載並安裝」時，用來開啟系統安裝畫面；第一次使用時需手動允許「允許來自此來源的應用程式」

## 建置

需求：JDK 17 以上、Android SDK（platform 35、build-tools 35）。

```bash
git submodule update --init       # 取得共用更新元件 AppUpdater（或 clone 時加 --recursive）
./gradlew testGithubDebugUnitTest testPlayDebugUnitTest   # 兩個變體的單元測試
./gradlew lintGithubDebug lintPlayDebug                   # 兩個變體的 lint
./gradlew releaseGithub           # GitHub Release APK（= assembleGithubRelease）：app/build/outputs/apk/github/release/app-github-release.apk
./gradlew releasePlay             # Google Play AAB（= bundlePlayRelease）：app/build/outputs/bundle/playRelease/app-play-release.aab
./gradlew assembleGithubDebug     # 開發用 debug APK：app/build/outputs/apk/github/debug/
```

之後發佈 GitHub Release 一律使用 `./gradlew releaseGithub`（等同 `assembleGithubRelease`）；Google Play 使用 `./gradlew releasePlay`（等同 `bundlePlayRelease`）。

- 發行變體、正式版簽章、`releaseGithub`／`releasePlay` 與 Play Manifest 檢查由 AppUpdater 的 Gradle 外掛 `com.github.toober77.appupdater.android-app` 提供。
- 正式版簽章從 repo 外的 properties 檔讀取；可用環境變數 `MOBILEBARCODE_SIGNING_PROPERTIES` 或 Gradle 參數 `-Pappupdater.signingProperties=/path/to/file` 指定其他路徑。找不到時 release 不簽章，仍可建置。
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
| `SettingsTarget.kt` | 小工具／全螢幕兩組設定，以及舊版設定的移轉（v1 共用設定、v2 大小＋邊緣留白） |
| `SettingsStore.kt` | SharedPreferences 儲存設定與亮度狀態 |
| `BrightnessController.kt` | 系統亮度切換與還原 |
| `BoostRecovery.kt` | 殘留最亮狀態的自動補恢復判斷與流程（純 Kotlin，可單元測試） |
| `MobileBarcodeApp.kt` | Application：行程啟動時補恢復殘留的最亮狀態 |
| `BoostSession.kt` | 最亮模式 10 秒倒數／關閉螢幕的自動恢復邏輯（純 Kotlin） |
| `BrightnessRestoreService.kt` | 倒數用的短時前景服務（Android 14+ 為 shortService），監聽關閉螢幕 |
| `BarcodeWidgetProvider.kt` | 三種桌面小工具與共用的更新邏輯 |
| `WidgetSizing.kt` | 小工具條碼尺寸與倒數秒數計算（純 Kotlin） |
| `FullscreenBarcodeActivity.kt` | 滿版橫向條碼畫面 |
| `MainActivity.kt` | 設定畫面；使用 AppUpdater 的「應用程式更新」列與更新說明 |
| `AppUpdater/` | 共用更新元件（git submodule，v1.1.1）：`build-logic`、`updater-core`、`updater-github`、`updater-play`、`updater-compose` |

### 發行變體專屬（`app/src/github/`）

| 檔案 | 說明 |
| --- | --- |
| `github/AndroidManifest.xml` | AppUpdater 的 `GITHUB_REPO` meta-data（`toober77/MobileBarcode`） |

## 版本紀錄

- **v1.7.3**：更新入口只保留畫面最下方的「應用程式更新」，移除右上角更新圖示；更新共用元件 AppUpdater 至 v1.1.1，紅點與更新狀態即時同步
- **v1.7.2**：更新入口改版，使用 AppUpdater 的更新圖示與「關於與更新」區塊；建置改用 AppUpdater 共用 Gradle 外掛。AppUpdater 固定在 commit `8e1adbf`（尚未打 tag 的 v1.1.0）
- **v1.7.1**：更新共用元件 AppUpdater 至 v1.0.2，修正從舊版升級時不會顯示更新說明的問題；「發現新版本」文字可點擊開啟更新視窗；Google Play 版的彈性更新不會再在使用中自動重啟 App
- **v1.7.0**：新增「更新說明」（更新後第一次從桌面圖示開啟時顯示一次，設定頁可隨時查看）；檢查更新改用共用元件 AppUpdater（git submodule v1.0.1），點右上角更新圖示或「檢查更新」會開啟更新視窗；包含 v1.6.1 的亮度卡在最亮自動補恢復修正
- **v1.6.1**：修正燈泡調到最亮後，若 App 被系統關閉導致亮度卡在最亮的問題（下次開啟 App、回到主畫面或小工具更新時自動補恢復原本亮度）；建置拆分為 `github`／`play` 兩個發行變體（GitHub 發佈版含 App 內檢查更新）
- **v1.6.0**：新增不打擾的 App 內檢查更新（GitHub Releases）：主畫面每天最多靜默檢查一次，有新版只顯示小紅點；可手動檢查、下載並安裝更新

- **v1.5.0**：1×1 亮度燈泡小工具改成與 ScreenLock 小工具相同的風格
- **v1.4.0**：新增「僅條碼」與 1×1「亮度燈泡」小工具；App 內可選擇要新增哪一種小工具
- **v1.3.0**：燈泡調到最亮後，10 秒或關閉螢幕時自動恢復原本亮度，小工具顯示倒數秒數
- **v1.2.0**：移除「邊緣留白」；「大小」改為與高度獨立的「條碼寬度」；修正小工具圓角裁切條碼白底
- **v1.1.0**：小工具外圈半透明邊框；小工具與全螢幕設定分開（含號碼文字大小）；全螢幕固定橫向不隨感測器翻轉
- **v1.0.0**：第一版
