package com.tutouch.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(
        val progressFraction: Float?,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : UpdateDownloadState

    data object Verifying : UpdateDownloadState
    data class ReadyToInstall(
        val apkFile: File,
        val verifiedSha256: Boolean,
    ) : UpdateDownloadState

    data class Failed(val message: String) : UpdateDownloadState
}

/**
 * Downloads a signed release APK into cacheDir/updates/, verifies its published SHA-256
 * checksum when available, and builds a FileProvider install intent.
 */
object ApkUpdater {

    private const val UPDATES_SUBDIR = "updates"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val BUFFER_SIZE = 16 * 1024
    private const val PROGRESS_EMIT_INTERVAL_MS = 80L
    private const val MAX_CHECKSUM_BYTES = 4 * 1024

    private val SHA256_REGEX = Regex("\\b([0-9a-fA-F]{64})\\b")

    fun extractExpectedSha256(checksumText: String?): String? {
        if (checksumText.isNullOrBlank()) return null
        return SHA256_REGEX.find(checksumText.trim())?.groupValues?.getOrNull(1)?.lowercase()
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    suspend fun downloadAndVerify(
        context: Context,
        release: ReleaseInfo,
        onState: (UpdateDownloadState) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val apkUrl = release.apkDownloadUrl
        if (apkUrl.isNullOrBlank() || !apkUrl.startsWith("https://")) {
            onState(UpdateDownloadState.Failed("No direct APK asset found. Use Open GitHub instead."))
            return@withContext
        }

        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_SUBDIR).apply {
            mkdirs()
        }
        // Clean up older cached APKs before downloading a fresh release
        updatesDir.listFiles()?.forEach { existing ->
            runCatching { existing.delete() }
        }

        val safeTag = release.tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val partFile = File(updatesDir, "tutouch-$safeTag.apk.part")
        val finalFile = File(updatesDir, "tutouch-$safeTag.apk")

        var connection: HttpURLConnection? = null
        try {
            onState(
                UpdateDownloadState.Downloading(
                    progressFraction = if (release.apkSizeBytes > 0L) 0f else null,
                    bytesDownloaded = 0L,
                    totalBytes = release.apkSizeBytes,
                ),
            )

            connection = openHttpsConnection(apkUrl)
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                onState(UpdateDownloadState.Failed("Download failed (HTTP $status)."))
                return@withContext
            }

            val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastEmitMs = 0L
            val buffer = ByteArray(BUFFER_SIZE)

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = SystemClock.uptimeMillis()
                        if (now - lastEmitMs >= PROGRESS_EMIT_INTERVAL_MS) {
                            lastEmitMs = now
                            val fraction = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            onState(
                                UpdateDownloadState.Downloading(
                                    progressFraction = fraction,
                                    bytesDownloaded = downloaded,
                                    totalBytes = contentLength,
                                ),
                            )
                        }
                    }
                    output.flush()
                }
            }

            currentCoroutineContext().ensureActive()
            onState(UpdateDownloadState.Verifying)

            var verifiedSha256 = false
            val shaUrl = release.sha256DownloadUrl
            if (!shaUrl.isNullOrBlank() && shaUrl.startsWith("https://")) {
                val expected = fetchChecksum(shaUrl)
                if (expected == null) {
                    runCatching { partFile.delete() }
                    onState(
                        UpdateDownloadState.Failed(
                            "Could not download SHA-256 checksum. Use Open GitHub to download safely.",
                        ),
                    )
                    return@withContext
                }
                val actual = computeFileSha256(partFile)
                if (!actual.equals(expected, ignoreCase = true)) {
                    runCatching { partFile.delete() }
                    onState(
                        UpdateDownloadState.Failed(
                            "APK integrity check failed (SHA-256 mismatch). Please download from GitHub directly.",
                        ),
                    )
                    return@withContext
                }
                verifiedSha256 = true
            }

            if (finalFile.exists()) {
                finalFile.delete()
            }
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            onState(UpdateDownloadState.ReadyToInstall(apkFile = finalFile, verifiedSha256 = verifiedSha256))
        } catch (cancelled: CancellationException) {
            runCatching { partFile.delete() }
            throw cancelled
        } catch (_: IOException) {
            runCatching { partFile.delete() }
            onState(UpdateDownloadState.Failed("Download interrupted. Check your connection and retry."))
        } catch (_: Exception) {
            runCatching { partFile.delete() }
            onState(UpdateDownloadState.Failed("Could not prepare the update APK."))
        } finally {
            connection?.disconnect()
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean = runCatching {
        context.packageManager.canRequestPackageInstalls()
    }.getOrDefault(false)

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun openHttpsConnection(urlString: String): HttpURLConnection =
        (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "TuTouch-Android-Updater")
        }

    private fun fetchChecksum(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = openHttpsConnection(urlString)
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val bytes = connection.inputStream.use { input ->
                val raw = ByteArray(MAX_CHECKSUM_BYTES)
                val read = input.read(raw)
                if (read > 0) String(raw, 0, read, Charsets.UTF_8) else ""
            }
            extractExpectedSha256(bytes)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
