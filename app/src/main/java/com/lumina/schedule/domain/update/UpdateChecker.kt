package com.lumina.schedule.domain.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String,
    val proxyApkDownloadUrl: String? = null
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: ReleaseUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/865988/LuminaSchedule/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/865988/LuminaSchedule/releases"
    const val GH_PROXY_PREFIX = "https://gh-proxy.com/"

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "LuminaSchedule-Android/$currentVersion")
                }
                try {
                    val code = conn.responseCode
                    if (code != HttpURLConnection.HTTP_OK) {
                        return@withContext UpdateCheckResult.Failed("检查更新失败（HTTP $code）")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val info = parseReleaseJson(body)
                        ?: return@withContext UpdateCheckResult.Failed("解析版本信息失败")

                    if (isNewerVersion(remoteTag = info.tagName, currentVersion = currentVersion)) {
                        UpdateCheckResult.UpdateAvailable(info)
                    } else {
                        UpdateCheckResult.UpToDate(currentVersion)
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { err ->
                UpdateCheckResult.Failed("网络连接失败：${err.localizedMessage ?: "请检查网络后重试"}")
            }
        }

    fun parseReleaseJson(rawJson: String): ReleaseUpdateInfo? {
        val root = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return null
        val tagName = root.str("tag_name")
        if (tagName.isBlank()) return null

        val releaseTitle = root.str("name").ifBlank { "拾光课表 $tagName" }
        val releaseNotes = root.str("body").ifBlank { "包含功能优化与问题修复。" }
        val htmlUrl = root.str("html_url").ifBlank { RELEASES_PAGE_URL }

        val assets = root["assets"] as? JsonArray
        val apkAssetUrl = assets
            ?.mapNotNull { it as? JsonObject }
            ?.firstOrNull { asset ->
                asset.str("name").endsWith(".apk", ignoreCase = true)
            }
            ?.str("browser_download_url")
            ?.takeIf { it.isNotBlank() }

        return ReleaseUpdateInfo(
            tagName = tagName,
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkAssetUrl ?: htmlUrl,
            proxyApkDownloadUrl = apkAssetUrl?.let { buildProxyDownloadUrl(it) }
        )
    }

    fun buildProxyDownloadUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith(GH_PROXY_PREFIX)) return trimmed
        val isGitHubFileUrl = trimmed.startsWith("https://github.com/") &&
            (trimmed.contains("/releases/download/") || trimmed.endsWith(".apk", ignoreCase = true))
        return if (isGitHubFileUrl) "$GH_PROXY_PREFIX$trimmed" else null
    }

    /**
     * Compares semantic versions like "v1.0.5" vs "1.0.4".
     * Returns true strictly when [remoteTag] is newer than [currentVersion].
     */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)
            ?.takeIf { it.isString || it.content != "null" }
            ?.content
            ?.trim()
            .orEmpty()
}
