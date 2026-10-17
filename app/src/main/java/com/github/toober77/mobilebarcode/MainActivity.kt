package com.github.toober77.mobilebarcode

import android.appwidget.AppWidgetManager
import android.content.ComponentName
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
import androidx.compose.material3.FilterChip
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1565C0))) {
                Surface(Modifier.fillMaxSize()) { SettingsScreen() }
            }
        }
    }
}

private enum class PreviewMode(val label: String, val aspect: Float) {
    Widget("小工具", 206f / 110f),
    Fullscreen("全螢幕（橫向）", 20f / 9f),
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }

    var input by remember { mutableStateOf(store.code) }
    var savedCode by remember { mutableStateOf(store.code) }
    var settings by remember { mutableStateOf(store.settings) }
    var previewMode by remember { mutableStateOf(PreviewMode.Widget) }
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
    LaunchedEffect(settings, savedCode) {
        delay(300)
        store.settings = settings
        store.code = savedCode
        BarcodeWidgetProvider.updateAll(context)
    }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("手機條碼", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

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

        // ---- 預覽 ----
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("預覽：")
            PreviewMode.entries.forEach { m ->
                FilterChip(selected = previewMode == m, onClick = { previewMode = m }, label = { Text(m.label) })
            }
        }
        BarcodePreview(
            code = if (error == null) normalized else savedCode,
            settings = settings,
            aspect = previewMode.aspect,
            onChange = { settings = it },
        )
        Text(
            "可直接在預覽上拖曳移動、兩指縮放條碼大小",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ---- 位置與大小 ----
        LabeledSlider("大小", settings.scale, BarcodeSettings.MIN_SCALE..BarcodeSettings.MAX_SCALE, "${(settings.scale * 100).toInt()}%") {
            settings = settings.copy(scale = it)
        }
        LabeledSlider("條碼高度", settings.heightRatio, BarcodeSettings.MIN_HEIGHT_RATIO..BarcodeSettings.MAX_HEIGHT_RATIO, "%.2f".format(settings.heightRatio)) {
            settings = settings.copy(heightRatio = it)
        }
        LabeledSlider("水平位置", settings.offsetX, -1f..1f, positionLabel(settings.offsetX, "靠左", "靠右")) {
            settings = settings.copy(offsetX = it)
        }
        LabeledSlider("垂直位置", settings.offsetY, -1f..1f, positionLabel(settings.offsetY, "靠上", "靠下")) {
            settings = settings.copy(offsetY = it)
        }
        LabeledSlider("邊緣留白", settings.margin, 0f..BarcodeSettings.MAX_MARGIN, "${(settings.margin * 100).toInt()}%") {
            settings = settings.copy(margin = it)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("在條碼下方顯示號碼", Modifier.weight(1f))
            Switch(checked = settings.showText, onCheckedChange = { settings = settings.copy(showText = it) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { settings = BarcodeSettings(showText = settings.showText) }) { Text("重設位置與大小") }
            Button(
                enabled = CarrierCode.isValid(savedCode),
                onClick = {
                    store.settings = settings; store.code = savedCode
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
                    "小工具上的燈泡按鈕會把整支手機的螢幕亮度調到最亮，再按一次恢復原本亮度。" +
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
        OutlinedButton(onClick = {
            val mgr = AppWidgetManager.getInstance(context)
            if (mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(ComponentName(context, BarcodeWidgetProvider::class.java), null, null)
            } else {
                Toast.makeText(context, "請長按桌面空白處 →「小工具」→ 找到「手機條碼」加入", Toast.LENGTH_LONG).show()
            }
        }) { Text("新增小工具到桌面") }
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
            .background(Color.White),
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
                        if (zoom != 1f) s = s.copy(scale = s.scale * zoom).clamped()
                        s = BarcodeLayout.dragToOffset(w.toFloat(), h.toFloat(), s, pan.x, pan.y)
                        onChangeLatest(s)
                    }
                },
        )
    }
}
