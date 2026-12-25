package com.github.toober77.mobilebarcode

import org.json.JSONException
import org.json.JSONObject

/**
 * 檢查更新用的純邏輯（版本比較、24 小時節流、GitHub Release JSON 解析）。
 * 不依賴 Android framework，可直接單元測試。
 */
object UpdateLogic {
    const val CHECK_INTERVAL_MS: Long = 24L * 60 * 60 * 1000
    const val LATEST_RELEASE_URL = "https://api.github.com/repos/toober77/MobileBarcode/releases/latest"

    /** 語意化版本：major.minor.patch（缺少的段視為 0） */
    data class SemVer(val major: Int, val minor: Int, val patch: Int) : Comparable<SemVer> {
        override fun compareTo(other: SemVer): Int =
            compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

        override fun toString(): String = "$major.$minor.$patch"
    }

    /**
     * 解析版本字串：可有前導 v/V，1～3 段數字；忽略 "-" 或 "+" 之後的預發／建置資訊。
     * 格式不正確（空字串、非數字、超過 3 段、數字過大）回傳 null。
     */
    fun parseVersion(raw: String?): SemVer? {
        if (raw == null) return null
        var s = raw.trim()
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1)
        s = s.substringBefore('-').substringBefore('+')
        if (s.isEmpty()) return null
        val parts = s.split('.')
        if (parts.size > 3) return null
        val nums = parts.map { p ->
            if (p.isEmpty() || p.length > 9 || !p.all { it in '0'..'9' }) return null
            p.toInt()
        }
        return SemVer(nums[0], nums.getOrElse(1) { 0 }, nums.getOrElse(2) { 0 })
    }

    /** latest 是否比 current 新；任一邊無法解析時回傳 false（不誤報新版本） */
    fun isNewer(latest: String?, current: String?): Boolean {
        val l = parseVersion(latest) ?: return false
        val c = parseVersion(current) ?: return false
        return l > c
    }

    /** 顯示用：去掉前導 v 後加上小寫 v，例如 "V1.6.0" → "v1.6.0" */
    fun displayVersion(raw: String): String {
        val s = raw.trim()
        return "v" + if (s.startsWith("v") || s.startsWith("V")) s.substring(1) else s
    }

    /**
     * 自動檢查是否該執行：從未檢查過、距離上次已滿 24 小時，
     * 或上次時間在未來（系統時間被往回調）時執行。
     */
    fun shouldAutoCheck(lastCheckMs: Long, nowMs: Long, intervalMs: Long = CHECK_INTERVAL_MS): Boolean {
        if (lastCheckMs <= 0L) return true
        if (lastCheckMs > nowMs) return true
        return nowMs - lastCheckMs >= intervalMs
    }

    /** GitHub Release 資訊 */
    data class ReleaseInfo(
        val tagName: String,
        val htmlUrl: String?,
        /** APK 下載網址；Release 沒有 APK 附件時為 null */
        val apkUrl: String?,
        val apkName: String?,
    )

    /**
     * 解析 releases/latest 的 JSON。
     * APK 附件優先選檔名以 "MobileBarcode" 開頭（不分大小寫）的 .apk，否則取第一個 .apk。
     * JSON 無效或缺少 tag_name 時回傳 null。
     */
    fun parseLatestRelease(json: String?): ReleaseInfo? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(json)
            val tag = obj.optString("tag_name", "").trim()
            if (tag.isEmpty()) return null
            val html = obj.optString("html_url", "").trim().ifEmpty { null }
            var preferred: Pair<String, String>? = null
            var fallback: Pair<String, String>? = null
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "").trim()
                    val url = a.optString("browser_download_url", "").trim()
                    if (!name.endsWith(".apk", ignoreCase = true) || url.isEmpty()) continue
                    if (preferred == null && name.startsWith("MobileBarcode", ignoreCase = true)) {
                        preferred = name to url
                    }
                    if (fallback == null) fallback = name to url
                }
            }
            val apk = preferred ?: fallback
            ReleaseInfo(tag, html, apk?.second, apk?.first)
        } catch (e: JSONException) {
            null
        }
    }
}
