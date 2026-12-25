package com.github.toober77.mobilebarcode

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 與 GitHub 的網路存取（請在背景執行緒呼叫） */
object UpdateNetwork {
    const val USER_AGENT = "MobileBarcode-Android"
    private const val TIMEOUT_MS = 10_000
    private const val MAX_REDIRECTS = 6

    class HttpStatusException(val code: Int) : IOException("HTTP $code")

    /** 取得 releases/latest 的 JSON 內容；非 200 時丟出 HttpStatusException */
    fun fetchLatestReleaseJson(): String {
        val conn = open(URL(UpdateLogic.LATEST_RELEASE_URL))
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw HttpStatusException(code)
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: URL): HttpURLConnection =
        (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", USER_AGENT)
        }

    class DownloadCancelledException : IOException("cancelled")

    /**
     * 下載 APK 到 [dest]。自行處理轉址（GitHub 會從 github.com 轉到
     * objects.githubusercontent.com／release-assets.githubusercontent.com），只允許 https。
     * [onProgress] 參數為已下載位元組與總大小（未知時為 -1）。
     * [isCancelled] 回傳 true 時中止並丟出 DownloadCancelledException。
     */
    fun download(
        url: String,
        dest: File,
        isCancelled: () -> Boolean,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ) {
        var current = URL(url)
        repeat(MAX_REDIRECTS + 1) {
            if (current.protocol != "https") throw IOException("只允許 https 下載")
            val conn = open(current)
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location") ?: throw IOException("轉址缺少 Location")
                    current = URL(current, location)
                    return@repeat
                }
                if (code != HttpURLConnection.HTTP_OK) throw HttpStatusException(code)
                val total = conn.contentLengthLong
                dest.parentFile?.mkdirs()
                var downloaded = 0L
                conn.inputStream.use { input ->
                    dest.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        var lastReport = 0L
                        onProgress(0, total)
                        while (true) {
                            if (isCancelled()) throw DownloadCancelledException()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 150) {
                                lastReport = now
                                onProgress(downloaded, total)
                            }
                        }
                    }
                }
                if (total > 0 && downloaded != total) throw IOException("下載不完整")
                onProgress(downloaded, total)
                return
            } catch (e: Exception) {
                dest.delete()
                throw e
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("轉址次數過多")
    }
}
