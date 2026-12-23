package com.tutouch.app.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val sha256DownloadUrl: String?,
)

sealed interface ReleaseCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : ReleaseCheckResult
    data class UpToDate(val currentVersion: String) : ReleaseCheckResult
    data class Error(val message: String) : ReleaseCheckResult
}

/**
 * Lightweight zero-dependency GitHub Releases checker querying /releases/latest.
 */
object GitHubReleaseChecker {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/rylacdang/tutouch/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/rylacdang/tutouch/releases"

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    suspend fun checkLatestRelease(currentVersion: String): ReleaseCheckResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "TuTouch-Android/$currentVersion")
                }

                when (val status = connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = connection.inputStream.bufferedReader().use { it.readText() }
                        val release = parseReleaseJson(body)
                            ?: return@withContext ReleaseCheckResult.Error(
                                "Received an unexpected response from GitHub.",
                            )

                        if (SemVerComparator.isNewerVersion(release.tagName, currentVersion)) {
                            ReleaseCheckResult.UpdateAvailable(release)
                        } else {
                            ReleaseCheckResult.UpToDate(currentVersion)
                        }
                    }

                    HttpURLConnection.HTTP_NOT_FOUND -> ReleaseCheckResult.UpToDate(currentVersion)

                    HttpURLConnection.HTTP_FORBIDDEN -> ReleaseCheckResult.Error(
                        "GitHub rate limit reached. Try again later.",
                    )

                    else -> ReleaseCheckResult.Error(
                        "Update check failed (HTTP $status).",
                    )
                }
            } catch (_: IOException) {
                ReleaseCheckResult.Error("Unable to reach GitHub. Check your internet connection.")
            } catch (_: Exception) {
                ReleaseCheckResult.Error("Unable to check for updates right now.")
            } finally {
                connection?.disconnect()
            }
        }

    internal fun parseReleaseJson(jsonText: String): ReleaseInfo? = runCatching {
        val root = JSONObject(jsonText)
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
            return null
        }

        val tagName = root.optString("tag_name").trim().takeIf { it.isNotEmpty() } ?: return null
        val releaseName = root.optString("name").trim().ifEmpty { "TuTouch ${SemVerComparator.formatTag(tagName)}" }
        val releaseNotes = root.optString("body").trim()
        val htmlUrl = root.optString("html_url").trim()
            .takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_URL

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        var sha256Url: String? = null

        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (!downloadUrl.startsWith("https://")) continue

                if (apkUrl == null && name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = downloadUrl
                    apkName = name
                    apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                } else if (sha256Url == null && name.endsWith(".sha256", ignoreCase = true)) {
                    sha256Url = downloadUrl
                }
            }
        }

        ReleaseInfo(
            tagName = tagName,
            releaseName = releaseName,
            releaseNotes = releaseNotes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize,
            sha256DownloadUrl = sha256Url,
        )
    }.getOrNull()
}
