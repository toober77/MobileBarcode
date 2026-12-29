package com.github.toober77.mobilebarcode

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 主畫面的更新相關畫面（小紅點圖示與「應用程式更新」區塊）。
 * 檢查、下載與安裝流程由共用元件 AppUpdater 的預設更新視窗負責；
 * github 版查 GitHub Releases，play 版用 Google Play 應用程式內更新。
 */

/** 標題列右上角的低調更新圖示：有新版時右上角加小紅點，點擊開啟更新視窗 */
@Composable
fun UpdateHeaderButton(hasUpdate: Boolean, onClick: () -> Unit) {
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
        if (hasUpdate) {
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

/** 頁面最下方的「應用程式更新」區塊：「檢查更新」開啟更新視窗，「查看更新說明」顯示本版更新說明 */
@Composable
fun UpdateSection(
    currentVersion: String,
    hasUpdate: Boolean,
    latestVersion: String?,
    onCheckUpdate: () -> Unit,
    onShowReleaseNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("應用程式更新", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("目前版本：v$currentVersion")
            Text(
                when {
                    hasUpdate && latestVersion != null -> "發現新版本 $latestVersion"
                    hasUpdate -> "發現新版本"
                    else -> "沒有已知的新版本"
                },
                color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (hasUpdate) FontWeight.Bold else FontWeight.Normal,
                modifier = if (hasUpdate) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onCheckUpdate)
                        .padding(vertical = 4.dp)
                } else {
                    Modifier
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onCheckUpdate) { Text("檢查更新") }
                OutlinedButton(onClick = onShowReleaseNotes) { Text("查看更新說明") }
            }
            Text(
                "每天最多自動檢查一次；有新版本時只會在右上角顯示小紅點，不會跳出提示打斷你。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
