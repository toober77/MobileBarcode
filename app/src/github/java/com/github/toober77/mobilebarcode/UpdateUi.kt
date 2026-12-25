package com.github.toober77.mobilebarcode

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

internal enum class CheckState { Idle, Checking, Done, Failed }

internal sealed class DownloadState {
    object Idle : DownloadState()
    data class Running(val downloaded: Long, val total: Long) : DownloadState()
    data class Failed(val message: String) : DownloadState()
    object Cancelled : DownloadState()
}

/** 主畫面「應用程式更新」的狀態；只在 MainActivity 使用 */
class UpdateUiState internal constructor(private val context: Context) {
    private val store = UpdateStore(context)
    val currentVersion: String = BuildConfig.VERSION_NAME

    internal var release by mutableStateOf(store.cachedRelease)
    internal var checkState by mutableStateOf(CheckState.Idle)
    internal var downloadState by mutableStateOf<DownloadState>(DownloadState.Idle)
    internal var showUnknownSourcesDialog by mutableStateOf(false)
    private var awaitingUnknownSources = false
    private var downloadJob: Job? = null
    private val cancelFlag = AtomicBoolean(false)

    val updateAvailable: Boolean
        get() = release?.let { UpdateLogic.isNewer(it.tagName, currentVersion) } == true

    val latestVersionLabel: String?
        get() = release?.let { UpdateLogic.displayVersion(it.tagName) }

    /** 開啟主畫面時的靜默檢查：24 小時內最多一次，任何錯誤都安靜略過 */
    suspend fun silentCheck() {
        if (!UpdateLogic.shouldAutoCheck(store.lastCheckMs, System.currentTimeMillis())) return
        check(manual = false)
    }

    suspend fun manualCheck() = check(manual = true)

    private suspend fun check(manual: Boolean) {
        if (checkState == CheckState.Checking) return
        checkState = CheckState.Checking
        val result = withContext(Dispatchers.IO) {
            try {
                UpdateLogic.parseLatestRelease(UpdateNetwork.fetchLatestReleaseJson())
            } catch (e: Exception) {
                null
            }
        }
        // 不論成功失敗都記錄時間，避免離線時每次開啟都重試
        store.lastCheckMs = System.currentTimeMillis()
        if (result != null) {
            release = result
            store.cachedRelease = result
            checkState = CheckState.Done
        } else {
            checkState = if (manual) CheckState.Failed else CheckState.Idle
        }
    }

    fun onDownloadClick(scope: kotlinx.coroutines.CoroutineScope) {
        if (downloadState is DownloadState.Running) return
        if (!context.packageManager.canRequestPackageInstalls()) {
            showUnknownSourcesDialog = true
            return
        }
        startDownload(scope)
    }

    fun openUnknownSourcesSettings() {
        showUnknownSourcesDialog = false
        awaitingUnknownSources = true
        try {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            awaitingUnknownSources = false
            downloadState = DownloadState.Failed("無法開啟系統設定，請到「設定 → 應用程式 → 特殊應用程式存取權 → 安裝未知的應用程式」允許「手機條碼」")
        }
    }

    /** 從「允許未知來源」設定頁返回：若已允許就直接繼續下載 */
    fun onResume(scope: kotlinx.coroutines.CoroutineScope) {
        if (awaitingUnknownSources) {
            awaitingUnknownSources = false
            if (context.packageManager.canRequestPackageInstalls()) startDownload(scope)
        }
    }

    private fun startDownload(scope: kotlinx.coroutines.CoroutineScope) {
        val info = release ?: return
        val url = info.apkUrl
        if (url == null) {
            downloadState = DownloadState.Failed("這個版本沒有提供 APK 檔，請到 GitHub 發佈頁查看")
            return
        }
        cancelFlag.set(false)
        downloadState = DownloadState.Running(0, -1)
        downloadJob = scope.launch {
            val name = (info.apkName ?: "MobileBarcode-${UpdateLogic.displayVersion(info.tagName)}.apk")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = File(File(context.cacheDir, "updates"), name)
            try {
                withContext(Dispatchers.IO) {
                    file.parentFile?.listFiles()?.forEach { it.delete() }
                    UpdateNetwork.download(
                        url, file,
                        isCancelled = { cancelFlag.get() },
                        onProgress = { d, t -> downloadState = DownloadState.Running(d, t) },
                    )
                }
                downloadState = DownloadState.Idle
                launchInstaller(file)
            } catch (e: UpdateNetwork.DownloadCancelledException) {
                file.delete()
                downloadState = DownloadState.Cancelled
            } catch (e: CancellationException) {
                file.delete()
                throw e
            } catch (e: Exception) {
                file.delete()
                downloadState = DownloadState.Failed(errorMessage(e))
            }
        }
    }

    fun cancelDownload() {
        cancelFlag.set(true)
    }

    private fun launchInstaller(file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            downloadState = DownloadState.Failed("無法開啟系統安裝畫面")
        }
    }

    fun openReleasePage() {
        val url = release?.htmlUrl ?: "https://github.com/toober77/MobileBarcode/releases"
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            // 沒有瀏覽器時略過
        }
    }

    private fun errorMessage(e: Exception): String = when (e) {
        is UnknownHostException -> "下載失敗：無法連上網路"
        is UpdateNetwork.HttpStatusException -> "下載失敗（HTTP ${e.code}）"
        is IOException -> if (e.message?.contains("ENOSPC") == true) "下載失敗：儲存空間不足" else "下載失敗，請稍後再試"
        else -> "下載失敗，請稍後再試"
    }
}

@Composable
fun rememberUpdateUiState(): UpdateUiState {
    val context = LocalContext.current.applicationContext
    val state = remember { UpdateUiState(context) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { state.silentCheck() }
    LifecycleResumeEffect(Unit) {
        state.onResume(scope)
        onPauseOrDispose { }
    }
    return state
}

/** 標題列右上角的低調更新圖示：有新版時右上角加小紅點，點擊捲動到更新區塊 */
@Composable
fun UpdateHeaderButton(state: UpdateUiState, onClick: () -> Unit) {
    Box {
        IconButton(onClick = onClick) {
            val tint = MaterialTheme.colorScheme.onSurfaceVariant
            Box(
                Modifier
                    .size(24.dp)
                    .drawBehind {
                        // 簡單的「下載更新」圖示：向下箭頭＋底部橫線
                        val w = size.width
                        val sw = w * 0.09f
                        drawLine(tint, Offset(w * 0.5f, w * 0.12f), Offset(w * 0.5f, w * 0.62f), sw, StrokeCap.Round)
                        val arrow = Path().apply {
                            moveTo(w * 0.28f, w * 0.42f)
                            lineTo(w * 0.5f, w * 0.64f)
                            lineTo(w * 0.72f, w * 0.42f)
                        }
                        drawPath(arrow, tint, style = Stroke(sw, cap = StrokeCap.Round))
                        drawLine(tint, Offset(w * 0.18f, w * 0.86f), Offset(w * 0.82f, w * 0.86f), sw, StrokeCap.Round)
                    },
            )
        }
        if (state.updateAvailable) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .size(9.dp)
                    .background(Color(0xFFE53935), CircleShape),
            )
        }
    }
}

@Composable
fun UpdateCard(state: UpdateUiState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("應用程式更新", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("目前版本：${UpdateLogic.displayVersion(state.currentVersion)}")
            val latest = state.latestVersionLabel
            val status = when {
                state.checkState == CheckState.Checking -> "檢查中…"
                state.checkState == CheckState.Failed -> "檢查失敗，請確認網路後再試"
                state.updateAvailable -> "發現新版本 $latest"
                latest != null -> "最新版本：$latest（已是最新版本）"
                else -> "尚未檢查"
            }
            Text(
                status,
                color = if (state.updateAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (state.updateAvailable) FontWeight.Bold else FontWeight.Normal,
            )

            val dl = state.downloadState
            if (dl is DownloadState.Running) {
                if (dl.total > 0) {
                    LinearProgressIndicator(
                        progress = { (dl.downloaded.toFloat() / dl.total).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("下載中 ${dl.downloaded * 100 / dl.total}%（${mb(dl.downloaded)} / ${mb(dl.total)} MB）", style = MaterialTheme.typography.bodySmall)
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("下載中 ${mb(dl.downloaded)} MB", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { state.cancelDownload() }) { Text("取消下載") }
            } else {
                if (dl is DownloadState.Failed) {
                    Text(dl.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else if (dl is DownloadState.Cancelled) {
                    Text("已取消下載", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        enabled = state.checkState != CheckState.Checking,
                        onClick = { scope.launch { state.manualCheck() } },
                    ) { Text("檢查更新") }
                    if (state.updateAvailable) {
                        Button(onClick = { state.onDownloadClick(scope) }) {
                            Text("下載並安裝 ${state.latestVersionLabel}")
                        }
                    }
                }
                if (state.updateAvailable) {
                    TextButton(onClick = { state.openReleasePage() }) { Text("在 GitHub 查看發佈頁") }
                }
            }
            Text(
                "每天最多自動檢查一次；有新版本時只會在右上角顯示小紅點，不會跳出提示打斷你。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (state.showUnknownSourcesDialog) {
        AlertDialog(
            onDismissRequest = { state.showUnknownSourcesDialog = false },
            title = { Text("需要允許安裝應用程式") },
            text = {
                Text("要安裝更新，請先允許「手機條碼」安裝應用程式：按「前往設定」→ 開啟「允許來自此來源的應用程式」，再返回本 App 就會繼續下載。")
            },
            confirmButton = {
                TextButton(onClick = { state.openUnknownSourcesSettings() }) { Text("前往設定") }
            },
            dismissButton = {
                TextButton(onClick = { state.showUnknownSourcesDialog = false }) { Text("取消") }
            },
        )
    }
}

private fun mb(bytes: Long): String = String.format(Locale.US, "%.1f", bytes / 1048576.0)
