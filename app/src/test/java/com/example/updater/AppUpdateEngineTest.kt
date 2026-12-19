package com.example.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppUpdateEngineTest {

    @Test
    fun `numeric version comparison handles 1_2 vs 1_10 and prefixes`() {
        assertTrue(AppUpdateEngine.compareVersions("1.10", "1.2") > 0)
        assertTrue(AppUpdateEngine.compareVersions("1.2", "1.10") < 0)
        assertTrue(AppUpdateEngine.isNewerVersion("1.2", "1.10"))
        assertFalse(AppUpdateEngine.isNewerVersion("1.10", "1.2"))
        assertEquals(0, AppUpdateEngine.compareVersions("v1.2", "1.2.0"))
        assertTrue(AppUpdateEngine.isNewerVersion("v1.9.9", "v1.10.0"))
        assertTrue(AppUpdateEngine.isNewerVersion("1.2-beta", "1.2"))
        assertFalse(AppUpdateEngine.isNewerVersion("1.2", "1.2-beta"))
        assertFalse(AppUpdateEngine.isNewerVersion("1.1", "1.1"))
    }

    @Test
    fun `pure json parser handles nested objects arrays escapes and unicode`() {
        val raw = """
            {
              "tag_name": "v1.10",
              "name": "Versi\u00f3n \"Pro\"",
              "draft": false,
              "prerelease": false,
              "body": "L\u00ednea 1\nL\u00ednea 2",
              "html_url": "https://github.com/jesus823/carrosHW_AP/releases/tag/v1.10",
              "assets": [
                {
                  "name": "notes.txt",
                  "browser_download_url": "https://github.com/jesus823/carrosHW_AP/releases/download/v1.10/notes.txt",
                  "size": 128,
                  "content_type": "text/plain"
                },
                {
                  "name": "NachoCarros-v1.10.apk",
                  "browser_download_url": "https://github.com/jesus823/carrosHW_AP/releases/download/v1.10/NachoCarros-v1.10.apk",
                  "size": 12345678,
                  "content_type": "application/vnd.android.package-archive"
                }
              ],
              "extra": null
            }
        """.trimIndent()

        val info = AppUpdateEngine.parseLatestReleaseJson(raw)
        assertEquals("v1.10", info.tagName)
        assertEquals("1.10", info.versionName)
        assertEquals("Versión \"Pro\"", info.title)
        assertEquals("Línea 1\nLínea 2", info.body)
        assertFalse(info.isDraft)
        assertFalse(info.isPrerelease)
        assertNotNull(info.apkAsset)
        assertEquals("NachoCarros-v1.10.apk", info.apkAsset?.name)
        assertEquals(12345678L, info.apkAsset?.sizeBytes)
    }

    @Test
    fun `parseLatestReleaseJson returns null asset when no apk is present`() {
        val raw = """
            {
              "tag_name": "v1.3",
              "assets": [
                { "name": "source.zip", "browser_download_url": "https://github.com/jesus823/carrosHW_AP/archive/v1.3.zip", "size": 500 }
              ]
            }
        """.trimIndent()

        val info = AppUpdateEngine.parseLatestReleaseJson(raw)
        assertNull(info.apkAsset)
    }

    @Test(expected = JsonParseException::class)
    fun `pure json parser rejects malformed json`() {
        PureJsonParser.parse("{ \"tag_name\": \"v1.2\", }")
    }

    @Test
    fun `url allowlist permits only https github hosts`() {
        assertTrue(AppUpdateEngine.isAllowedHttpsUrl("https://api.github.com/repos/jesus823/carrosHW_AP/releases/latest"))
        assertTrue(AppUpdateEngine.isAllowedHttpsUrl("https://github.com/jesus823/carrosHW_AP/releases/download/v1.2/app.apk"))
        assertTrue(AppUpdateEngine.isAllowedHttpsUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertTrue(AppUpdateEngine.isAllowedHttpsUrl("https://release-assets.githubusercontent.com/file.apk"))

        assertFalse(AppUpdateEngine.isAllowedHttpsUrl("http://github.com/jesus823/carrosHW_AP/releases"))
        assertFalse(AppUpdateEngine.isAllowedHttpsUrl("https://evil.example.com/app.apk"))
        assertFalse(AppUpdateEngine.isAllowedHttpsUrl("https://user:pass@github.com/jesus823/carrosHW_AP"))
        assertFalse(AppUpdateEngine.isAllowedHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun `zip header validation detects valid PK header and rejects invalid files`() {
        assertTrue(AppUpdateEngine.hasValidZipHeader(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)))
        assertFalse(AppUpdateEngine.hasValidZipHeader(byteArrayOf(0x3C, 0x21, 0x44, 0x4F, 0x43, 0x54)))
        assertFalse(AppUpdateEngine.hasValidZipHeader(byteArrayOf(0x50, 0x4B)))

        val tempValid = File.createTempFile("valid_apk", ".apk")
        val tempInvalid = File.createTempFile("invalid_apk", ".apk")
        try {
            tempValid.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x00))
            tempInvalid.writeBytes("<html>404 Not Found</html>".toByteArray())
            assertTrue(AppUpdateEngine.hasValidZipHeader(tempValid))
            assertFalse(AppUpdateEngine.hasValidZipHeader(tempInvalid))
        } finally {
            tempValid.delete()
            tempInvalid.delete()
        }
    }

    @Test
    fun `fixed repository config points to jesus823 carrosHW_AP`() {
        assertEquals("jesus823/carrosHW_AP", AppUpdateConfig.GITHUB_REPOSITORY)
        assertEquals("https://github.com/jesus823/carrosHW_AP/releases", AppUpdateConfig.RELEASES_PAGE_URL)
        assertEquals(5, AppUpdateConfig.MAX_REDIRECTS)
    }
}
