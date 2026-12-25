package com.github.toober77.mobilebarcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    private val hour = 60L * 60 * 1000

    // ---- 版本解析 ----
    @Test fun parseWithAndWithoutPrefix() {
        assertEquals(UpdateLogic.SemVer(1, 6, 0), UpdateLogic.parseVersion("v1.6.0"))
        assertEquals(UpdateLogic.SemVer(1, 6, 0), UpdateLogic.parseVersion("V1.6.0"))
        assertEquals(UpdateLogic.SemVer(1, 6, 0), UpdateLogic.parseVersion("1.6.0"))
        assertEquals(UpdateLogic.SemVer(1, 6, 0), UpdateLogic.parseVersion("  v1.6.0 "))
    }

    @Test fun parseShortVersions() {
        assertEquals(UpdateLogic.SemVer(2, 0, 0), UpdateLogic.parseVersion("2"))
        assertEquals(UpdateLogic.SemVer(2, 3, 0), UpdateLogic.parseVersion("v2.3"))
    }

    @Test fun parseMalformed() {
        assertNull(UpdateLogic.parseVersion(null))
        assertNull(UpdateLogic.parseVersion(""))
        assertNull(UpdateLogic.parseVersion("v"))
        assertNull(UpdateLogic.parseVersion("abc"))
        assertNull(UpdateLogic.parseVersion("1.x.0"))
        assertNull(UpdateLogic.parseVersion("1..0"))
        assertNull(UpdateLogic.parseVersion("1.2.3.4"))
        assertNull(UpdateLogic.parseVersion("-1.0.0"))
        assertNull(UpdateLogic.parseVersion("99999999999.0.0"))
    }

    // ---- 版本比較 ----
    @Test fun newerVersions() {
        assertTrue(UpdateLogic.isNewer("v1.6.0", "1.5.0"))
        assertTrue(UpdateLogic.isNewer("1.5.1", "v1.5.0"))
        assertTrue(UpdateLogic.isNewer("v2.0.0", "1.9.9"))
        assertTrue(UpdateLogic.isNewer("v1.10.0", "v1.9.0")) // 數字比較，不是字串比較
        assertTrue(UpdateLogic.isNewer("v1.0.10", "v1.0.9"))
    }

    @Test fun equalOrOlderVersions() {
        assertFalse(UpdateLogic.isNewer("v1.6.0", "1.6.0"))
        assertFalse(UpdateLogic.isNewer("1.6", "v1.6.0"))
        assertFalse(UpdateLogic.isNewer("v1.5.0", "1.6.0"))
        assertFalse(UpdateLogic.isNewer("v1.9.9", "2.0.0"))
    }

    @Test fun malformedNeverNewer() {
        assertFalse(UpdateLogic.isNewer("latest", "1.0.0"))
        assertFalse(UpdateLogic.isNewer(null, "1.0.0"))
        assertFalse(UpdateLogic.isNewer("v2.0.0", "unknown"))
    }

    @Test fun displayVersion() {
        assertEquals("v1.6.0", UpdateLogic.displayVersion("V1.6.0"))
        assertEquals("v1.6.0", UpdateLogic.displayVersion("1.6.0"))
    }

    // ---- 24 小時節流 ----
    @Test fun throttleNeverChecked() {
        assertTrue(UpdateLogic.shouldAutoCheck(0L, 1_000_000L))
    }

    @Test fun throttleWithin24Hours() {
        val last = 100 * hour
        assertFalse(UpdateLogic.shouldAutoCheck(last, last + 1))
        assertFalse(UpdateLogic.shouldAutoCheck(last, last + 23 * hour))
        assertFalse(UpdateLogic.shouldAutoCheck(last, last + 24 * hour - 1))
    }

    @Test fun throttleAfter24Hours() {
        val last = 100 * hour
        assertTrue(UpdateLogic.shouldAutoCheck(last, last + 24 * hour))
        assertTrue(UpdateLogic.shouldAutoCheck(last, last + 48 * hour))
    }

    @Test fun throttleClockWentBackwards() {
        assertTrue(UpdateLogic.shouldAutoCheck(100 * hour, 50 * hour))
    }

    // ---- GitHub Release JSON ----
    private fun release(assets: String, tag: String = "v1.6.0") = """
        {"tag_name": "$tag", "html_url": "https://github.com/toober77/MobileBarcode/releases/tag/$tag",
         "name": "$tag", "assets": [$assets]}
    """.trimIndent()

    private fun asset(name: String) =
        """{"name": "$name", "browser_download_url": "https://github.com/toober77/MobileBarcode/releases/download/v1.6.0/$name"}"""

    @Test fun parseRelease() {
        val r = UpdateLogic.parseLatestRelease(release(asset("MobileBarcode-v1.6.0.apk")))!!
        assertEquals("v1.6.0", r.tagName)
        assertEquals("https://github.com/toober77/MobileBarcode/releases/tag/v1.6.0", r.htmlUrl)
        assertEquals("MobileBarcode-v1.6.0.apk", r.apkName)
        assertEquals("https://github.com/toober77/MobileBarcode/releases/download/v1.6.0/MobileBarcode-v1.6.0.apk", r.apkUrl)
        assertTrue(UpdateLogic.isNewer(r.tagName, "1.5.0"))
    }

    @Test fun prefersMobileBarcodeApk() {
        val r = UpdateLogic.parseLatestRelease(
            release(listOf(asset("mapping.txt"), asset("other.apk"), asset("MobileBarcode-v1.6.0.apk")).joinToString(",")),
        )!!
        assertEquals("MobileBarcode-v1.6.0.apk", r.apkName)
    }

    @Test fun fallsBackToAnyApk() {
        val r = UpdateLogic.parseLatestRelease(release(asset("app-release.apk")))!!
        assertEquals("app-release.apk", r.apkName)
    }

    @Test fun missingApkAsset() {
        val r = UpdateLogic.parseLatestRelease(release(asset("source.zip")))!!
        assertEquals("v1.6.0", r.tagName)
        assertNull(r.apkUrl)
        val none = UpdateLogic.parseLatestRelease(release(""))!!
        assertNull(none.apkUrl)
    }

    @Test fun invalidJson() {
        assertNull(UpdateLogic.parseLatestRelease(null))
        assertNull(UpdateLogic.parseLatestRelease(""))
        assertNull(UpdateLogic.parseLatestRelease("not json"))
        assertNull(UpdateLogic.parseLatestRelease("""{"message": "Not Found"}"""))
        assertNull(UpdateLogic.parseLatestRelease("[]"))
    }
}
