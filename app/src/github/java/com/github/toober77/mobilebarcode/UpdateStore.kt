package com.github.toober77.mobilebarcode

import android.content.Context

/** 記住上次檢查時間與最後已知的 Release 資訊（獨立的 SharedPreferences 檔） */
class UpdateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("updates", Context.MODE_PRIVATE)

    var lastCheckMs: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)
        set(v) = prefs.edit().putLong(KEY_LAST_CHECK, v).apply()

    var cachedRelease: UpdateLogic.ReleaseInfo?
        get() {
            val tag = prefs.getString(KEY_TAG, null) ?: return null
            return UpdateLogic.ReleaseInfo(
                tagName = tag,
                htmlUrl = prefs.getString(KEY_HTML, null),
                apkUrl = prefs.getString(KEY_APK_URL, null),
                apkName = prefs.getString(KEY_APK_NAME, null),
            )
        }
        set(v) {
            prefs.edit().apply {
                if (v == null) {
                    remove(KEY_TAG); remove(KEY_HTML); remove(KEY_APK_URL); remove(KEY_APK_NAME)
                } else {
                    putString(KEY_TAG, v.tagName)
                    if (v.htmlUrl != null) putString(KEY_HTML, v.htmlUrl) else remove(KEY_HTML)
                    if (v.apkUrl != null) putString(KEY_APK_URL, v.apkUrl) else remove(KEY_APK_URL)
                    if (v.apkName != null) putString(KEY_APK_NAME, v.apkName) else remove(KEY_APK_NAME)
                }
            }.apply()
        }

    private companion object {
        const val KEY_LAST_CHECK = "last_check_ms"
        const val KEY_TAG = "latest_tag"
        const val KEY_HTML = "latest_html_url"
        const val KEY_APK_URL = "latest_apk_url"
        const val KEY_APK_NAME = "latest_apk_name"
    }
}
