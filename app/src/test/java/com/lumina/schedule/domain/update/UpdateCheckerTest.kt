package com.lumina.schedule.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun isNewerVersion_comparesSemverCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("v1.0.5", "1.0.4"))
        assertTrue(UpdateChecker.isNewerVersion("v1.1.0", "1.0.9"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.5", "1.0.5"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.3", "1.0.5"))
    }

    @Test
    fun parseReleaseJson_extractsDirectApkDownloadUrl() {
        val sample = """
            {
              "tag_name": "v1.0.6",
              "name": "拾光课表 LuminaSchedule v1.0.6",
              "body": "1. 新增检查更新\n2. 性能优化",
              "html_url": "https://github.com/865988/LuminaSchedule/releases/tag/v1.0.6",
              "assets": [
                {
                  "name": "LuminaSchedule-1.0.6.apk",
                  "browser_download_url": "https://github.com/865988/LuminaSchedule/releases/download/v1.0.6/LuminaSchedule-1.0.6.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = UpdateChecker.parseReleaseJson(sample)
        assertNotNull(parsed)
        assertEquals("v1.0.6", parsed!!.tagName)
        assertEquals(
            "https://github.com/865988/LuminaSchedule/releases/download/v1.0.6/LuminaSchedule-1.0.6.apk",
            parsed.apkDownloadUrl
        )
        assertEquals(
            "https://gh-proxy.com/https://github.com/865988/LuminaSchedule/releases/download/v1.0.6/LuminaSchedule-1.0.6.apk",
            parsed.proxyApkDownloadUrl
        )
    }

    @Test
    fun parseReleaseJson_withoutApkAsset_leavesProxyUrlNull() {
        val sample = """
            {
              "tag_name": "v1.0.7",
              "name": "拾光课表 v1.0.7",
              "body": "notes",
              "html_url": "https://github.com/865988/LuminaSchedule/releases/tag/v1.0.7",
              "assets": []
            }
        """.trimIndent()

        val parsed = UpdateChecker.parseReleaseJson(sample)
        assertNotNull(parsed)
        assertEquals("https://github.com/865988/LuminaSchedule/releases/tag/v1.0.7", parsed!!.apkDownloadUrl)
        assertEquals(null, parsed.proxyApkDownloadUrl)
    }

    @Test
    fun buildProxyDownloadUrl_handlesDuplicatePrefixAndNonFileUrl() {
        val direct = "https://github.com/865988/LuminaSchedule/releases/download/v1.0.15/LuminaSchedule-1.0.15.apk"
        val proxied = "https://gh-proxy.com/$direct"
        assertEquals(proxied, UpdateChecker.buildProxyDownloadUrl(direct))
        assertEquals(proxied, UpdateChecker.buildProxyDownloadUrl(proxied))
        assertEquals(null, UpdateChecker.buildProxyDownloadUrl("https://github.com/865988/LuminaSchedule/releases/tag/v1.0.15"))
    }
}
