package com.upwatch.app.data.remote

import com.upwatch.app.testing.FakeSettingsStore
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckerTest {

    private val checker = UpdateChecker(OkHttpClient(), FakeSettingsStore())

    private fun releaseJson(assetName: String? = "app-release.apk"): String {
        val assets = if (assetName == null) {
            "[]"
        } else {
            """[{"name":"$assetName","browser_download_url":"https://example.com/$assetName","size":3718415}]"""
        }
        return """{"tag_name":"v1.5.0","html_url":"https://github.com/x/y/releases/tag/v1.5.0","draft":false,"body":"- Fitur A: deskripsi\n- Fitur B","assets":$assets}"""
    }

    @Test
    fun `release with apk asset exposes apk url and notes`() {
        val available = checker.parseRelease(releaseJson(), "1.4.0") as UpdateCheckResult.Available
        assertEquals("1.5.0", available.info.version)
        assertEquals("https://example.com/app-release.apk", available.info.apkUrl)
        assertEquals(3718415L, available.info.sizeBytes)
        assertEquals(listOf("Fitur A: deskripsi", "Fitur B"), available.info.releaseNotes)
    }

    @Test
    fun `release without apk leaves apk url null`() {
        val available = checker.parseRelease(releaseJson(assetName = null), "1.4.0") as UpdateCheckResult.Available
        assertNull(available.info.apkUrl)
        assertEquals("https://github.com/x/y/releases/tag/v1.5.0", available.info.downloadUrl)
    }

    @Test
    fun `same version is up to date`() {
        assertEquals(UpdateCheckResult.UpToDate, checker.parseRelease(releaseJson(), "1.5.0"))
    }
}
