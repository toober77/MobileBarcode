package com.github.toober77.mobilebarcode

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import com.github.toober77.appupdater.ReleaseNotes
import com.github.toober77.appupdater.Updater

class MainActivity : ComponentActivity() {
    override fun onResume() {
        // 行程仍存活但倒數服務已結束／過期時，回到主畫面就補恢復殘留的最亮狀態
        BrightnessController.recoverOrphanedBoostIfNeeded(this)
        super.onResume()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1565C0))) {
                Surface(Modifier.fillMaxSize()) { SettingsScreen() }
            }
        }
        // 更新說明：只有從桌面圖示開啟、且更新後第一次開啟時顯示一次（第一次安裝不顯示）
        ReleaseNotes.showIfLaunchedFromLauncher(this, savedInstanceState, R.string.release_notes)
    }
}

/** Compose 的 LocalContext 可能是 ContextWrapper，往上找出所屬的 Activity */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 預覽框比例：小工具約 4×2 格（扣掉燈泡欄），全螢幕為一般手機橫向比例 */
private val SettingsTarget.previewAspect: Float get() = referenceAspect

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }

    var input by remember { mutableStateOf(store.code) }
    var savedCode by remember { mutableStateOf(store.code) }
    var widgetSettings by remember { mutableStateOf(store.settings(SettingsTarget.Widget)) }
    var fullscreenSettings by remember { mutableStateOf(store.settings(SettingsTarget.Fullscreen)) }
    var target by remember { mutableStateOf(SettingsTarget.Widget) }
    // 目前正在編輯的那一組設定
    val settings = if (target == SettingsTarget.Widget) widgetSettings else fullscreenSettings
    fun update(s: BarcodeSettings) {
        if (target == SettingsTarget.Widget) widgetSettings = s else fullscreenSettings = s
    }
    fun saveAll() {
        store.setSettings(SettingsTarget.Widget, widgetSettings)
        store.setSettings(SettingsTarget.Fullscreen, fullscreenSettings)
        store.code = savedCode
    }
    var canWrite by remember { mutableStateOf(BrightnessController.canWrite(context)) }

    val normalized = CarrierCode.normalize(input)
    val error = CarrierCode.validationError(normalized)

    // 回到 App 時重新檢查權限（使用者可能剛去設定頁開啟），並刷新小工具的燈泡按鈕
    LifecycleResumeEffect(Unit) {
        canWrite = BrightnessController.canWrite(context)
        BarcodeWidgetProvider.updateAll(context)
        onPauseOrDispose { }
    }

    // 設定變更後自動儲存並更新小工具（稍微延遲，避免拖曳滑桿時頻繁重繪）
    LaunchedEffect(widgetSettings, fullscreenSettings, savedCode) {
        delay(300)
        saveAll()
        BarcodeWidgetProvider.updateAll(context)
    }

    val scrollState = rememberScrollState()
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 應用程式更新：共用元件 AppUpdater（github 版查 GitHub Releases，play 版用 Play 應用程式內更新）
        val activity = context.findActivity()
        val updater = remember { Updater.get(context) }
        // 先用上次檢查的快取決定小紅點，再開啟主畫面時背景靜默檢查（每天最多一次，失敗安靜略過）
        var hasUpdate by remember { mutableStateOf(updater.hasUpdate()) }
        LaunchedEffect(updater) {
            updater.checkQuietly { hasUpdate = it }
        }
        // 從更新視窗返回時，依最新的快取結果更新小紅點
        LifecycleResumeEffect(updater) {
            hasUpdate = updater.hasUpdate()
            onPauseOrDispose { }
        }
        val showUpdateDialog = { activity?.let { updater.showDialog(it) } ?: Unit }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("手機條碼", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            UpdateHeaderButton(hasUpdate) { showUpdateDialog() }
        }

        // ---- 條碼輸入 ----
        OutlinedTextField(
            value = input,
            onValueChange = { v ->
                input = v.uppercase().take(CarrierCode.LENGTH + 2)
                val n = CarrierCode.normalize(input)
                if (CarrierCode.isValid(n)) savedCode = n
            },
            label = { Text("手機條碼（例：/ABC+123）") },
            singleLine = true,
            isError = input.isNotEmpty() && error != null,
            supportingText = {
                Text(
                    when {
                        input.isEmpty() -> "第一碼為「/」，後面 7 碼為 0-9、A-Z、. + -"
                        error != null -> error
                        else -> "✓ 格式正確，已自動儲存"
                    },
                )
            },
            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth(),
        )

        // ---- 選擇要調整的畫面 ----
        Text("調整畫面", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TabRow(selectedTabIndex = target.ordinal) {
            SettingsTarget.entries.forEach { t ->
                Tab(
                    selected = target == t,
                    onClick = { target = t },
                    text = { Text(if (t == SettingsTarget.Fullscreen) "全螢幕（橫向）" else t.label) },
                )
            }
        }
        key(target) {
            BarcodePreview(
                code = if (error == null) normalized else savedCode,
                settings = settings,
                aspect = target.previewAspect,
                onChange = { update(it) },
            )
        }
        Text(
            "小工具與全螢幕各自有獨立的位置、大小與文字設定。可直接在預覽上拖曳移動、兩指縮放（寬高等比例）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ---- 位置與大小 ----
        LabeledSlider("條碼寬度", settings.width, BarcodeSettings.MIN_WIDTH..BarcodeSettings.MAX_WIDTH, "${(settings.width * 100).toInt()}%") {
            update(settings.copy(width = it))
        }
        LabeledSlider("條碼高度", settings.height, BarcodeSettings.MIN_HEIGHT..BarcodeSettings.MAX_HEIGHT, "${(settings.height * 100).toInt()}%") {
            update(settings.copy(height = it))
        }
        LabeledSlider("水平位置", settings.offsetX, -1f..1f, positionLabel(settings.offsetX, "靠左", "靠右")) {
            update(settings.copy(offsetX = it))
        }
        LabeledSlider("垂直位置", settings.offsetY, -1f..1f, positionLabel(settings.offsetY, "靠上", "靠下")) {
            update(settings.copy(offsetY = it))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("在條碼下方顯示號碼", Modifier.weight(1f))
            Switch(checked = settings.showText, onCheckedChange = { update(settings.copy(showText = it)) })
        }
        if (settings.showText) {
            LabeledSlider("號碼文字大小", settings.textSize, BarcodeSettings.MIN_TEXT_SIZE..BarcodeSettings.MAX_TEXT_SIZE, "${(settings.textSize * 100).toInt()}%") {
                update(settings.copy(textSize = it))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { update(BarcodeSettings()) }) { Text("重設${target.label}設定") }
            Button(
                enabled = CarrierCode.isValid(savedCode),
                onClick = {
                    saveAll()
                    context.startActivity(Intent(context, FullscreenBarcodeActivity::class.java))
                },
            ) { Text("全螢幕顯示") }
        }

        // ---- 權限 ----
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (canWrite) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (canWrite) "✓ 已開啟「修改系統設定」權限" else "需要開啟「修改系統設定」權限",
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "小工具上的燈泡按鈕會把整支手機的螢幕亮度調到最亮，10 秒後或關閉螢幕時自動恢復，也可再按一次立即恢復。" +
                        "Android 規定這需要你手動允許「修改系統設定」：按下方按鈕 → 找到「手機條碼」→ 開啟「允許修改系統設定」，再返回本 App。" +
                        "（全螢幕顯示條碼時不需要這個權限，也會自動最亮。）",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = {
                    context.startActivity(BrightnessController.manageWriteSettingsIntent(context))
                }) { Text(if (canWrite) "查看權限設定" else "前往開啟權限") }
            }
        }

        // ---- 小工具 ----
        Text("新增小工具到桌面", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        listOf(
            WidgetKind.BarcodeWithBulb to "條碼＋燈泡（4×2）",
            WidgetKind.BarcodeOnly to "僅條碼（4×2，可縮放）",
            WidgetKind.BulbOnly to "亮度燈泡（1×1）",
        ).forEach { (kind, label) ->
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val mgr = AppWidgetManager.getInstance(context)
                    if (mgr.isRequestPinAppWidgetSupported) {
                        mgr.requestPinAppWidget(ComponentName(context, kind.providerClass), null, null)
                    } else {
                        Toast.makeText(context, "請長按桌面空白處 →「小工具」→ 找到「手機條碼」加入", Toast.LENGTH_LONG).show()
                    }
                },
            ) { Text(label) }
        }
        // ---- 應用程式更新 ----
        UpdateSection(
            currentVersion = updater.currentVersion.removePrefix("v"),
            hasUpdate = hasUpdate,
            latestVersion = updater.cachedUpdateInfo()?.latestVersion,
            onCheckUpdate = { showUpdateDialog() },
            onShowReleaseNotes = { activity?.let { ReleaseNotes.show(it, R.string.release_notes) } },
        )
        Spacer(Modifier.height(24.dp))
    }
}

private fun positionLabel(v: Float, neg: String, pos: String) = when {
    v < -0.02f -> "$neg ${(-v * 100).toInt()}%"
    v > 0.02f -> "$pos ${(v * 100).toInt()}%"
    else -> "置中"
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit,
) {
    Column {
        Row {
            Text(label, Modifier.weight(1f))
            Text(valueText, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun BarcodePreview(
    code: String,
    settings: BarcodeSettings,
    aspect: Float,
    onChange: (BarcodeSettings) -> Unit,
) {
    val current by rememberUpdatedState(settings)
    val onChangeLatest by rememberUpdatedState(onChange)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFB0BEC5), RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(4.dp),
    ) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val bmp = remember(code, settings, w, h) { BarcodeRenderer.render(code, settings, w, h) }
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "條碼預覽",
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(w, h) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        var s = current
                        if (zoom != 1f) s = s.zoomed(zoom)
                        s = BarcodeLayout.dragToOffset(w.toFloat(), h.toFloat(), s, pan.x, pan.y)
                        onChangeLatest(s)
                    }
                },
        )
    }
}
