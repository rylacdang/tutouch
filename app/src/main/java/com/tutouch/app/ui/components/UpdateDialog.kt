package com.tutouch.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutouch.app.ui.theme.TuTouchTokens
import com.tutouch.app.update.ApkUpdater
import com.tutouch.app.update.ReleaseInfo
import com.tutouch.app.update.SemVerComparator
import com.tutouch.app.update.UpdateDownloadState
import java.io.File
import java.util.Locale

@Composable
fun UpdateAvailableDialog(
    currentVersion: String,
    release: ReleaseInfo,
    downloadState: UpdateDownloadState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit,
) {
    val context = LocalContext.current
    val hw = TuTouchTokens.colors
    val formattedTag = remember(release.tagName) { SemVerComparator.formatTag(release.tagName) }
    val cleanedNotes = remember(release.releaseNotes) { cleanMarkdownForDialog(release.releaseNotes) }

    var pendingInstallFile by remember { mutableStateOf<File?>(null) }
    var needsInstallPermission by remember { mutableStateOf(false) }

    // Auto-launch native Android installer once verified APK is ready
    LaunchedEffect(downloadState) {
        if (downloadState is UpdateDownloadState.ReadyToInstall &&
            pendingInstallFile != downloadState.apkFile
        ) {
            pendingInstallFile = downloadState.apkFile
            if (ApkUpdater.canRequestPackageInstalls(context)) {
                needsInstallPermission = false
                launchApkInstaller(context, downloadState.apkFile)
            } else {
                needsInstallPermission = true
            }
        }
    }

    val isDownloading = downloadState is UpdateDownloadState.Downloading ||
        downloadState is UpdateDownloadState.Verifying

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onLater()
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Update available ($formattedTag)",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Installed: ${SemVerComparator.formatTag(currentVersion)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (cleanedNotes.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = cleanedNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = "A newer signed release of TuTouch is available on GitHub Releases.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                when (downloadState) {
                    is UpdateDownloadState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (downloadState.progressFraction != null) {
                                LinearProgressIndicator(
                                    progress = { downloadState.progressFraction },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                text = formatProgressLabel(
                                    downloadState.bytesDownloaded,
                                    downloadState.totalBytes,
                                    downloadState.progressFraction,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }

                    UpdateDownloadState.Verifying -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Verifying SHA-256 signature checksum…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }

                    is UpdateDownloadState.ReadyToInstall -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = hw.statusConnected,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (needsInstallPermission) {
                                    "APK verified. Allow TuTouch to install updates in Android settings, then tap Install APK."
                                } else if (downloadState.verifiedSha256) {
                                    "SHA-256 verified · Ready to install."
                                } else {
                                    "APK downloaded · Ready to install."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (needsInstallPermission) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    hw.statusConnected
                                },
                            )
                        }
                    }

                    is UpdateDownloadState.Failed -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    UpdateDownloadState.Idle -> Unit
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Primary CTA
                when {
                    downloadState is UpdateDownloadState.ReadyToInstall && needsInstallPermission -> {
                        SkeuoActionButton(
                            contentDescriptionText = "Allow installing updates",
                            shape = RoundedCornerShape(999.dp),
                            topColor = hw.vermilionTop,
                            bottomColor = hw.vermilionBottom,
                            rimColor = hw.vermilionRim,
                            borderBottomColor = hw.vermilionBottom,
                            shadowElevation = 3.dp,
                            onClick = {
                                if (ApkUpdater.canRequestPackageInstalls(context)) {
                                    needsInstallPermission = false
                                    launchApkInstaller(context, downloadState.apkFile)
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            ApkUpdater.buildUnknownSourcesSettingsIntent(context),
                                        )
                                    }
                                    needsInstallPermission = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Allow & Install",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }

                    downloadState is UpdateDownloadState.ReadyToInstall -> {
                        SkeuoActionButton(
                            contentDescriptionText = "Install downloaded APK",
                            shape = RoundedCornerShape(999.dp),
                            topColor = hw.vermilionTop,
                            bottomColor = hw.vermilionBottom,
                            rimColor = hw.vermilionRim,
                            borderBottomColor = hw.vermilionBottom,
                            shadowElevation = 3.dp,
                            onClick = {
                                if (ApkUpdater.canRequestPackageInstalls(context)) {
                                    launchApkInstaller(context, downloadState.apkFile)
                                } else {
                                    needsInstallPermission = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Install APK",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }

                    release.apkDownloadUrl != null && !isDownloading -> {
                        SkeuoActionButton(
                            contentDescriptionText = "Download and install update",
                            shape = RoundedCornerShape(999.dp),
                            topColor = hw.vermilionTop,
                            bottomColor = hw.vermilionBottom,
                            rimColor = hw.vermilionRim,
                            borderBottomColor = hw.vermilionBottom,
                            shadowElevation = 3.dp,
                            onClick = onStartDownload,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (downloadState is UpdateDownloadState.Failed) {
                                        "Retry Download"
                                    } else {
                                        "Update Now"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }

                    !isDownloading -> {
                        SkeuoActionButton(
                            contentDescriptionText = "Open release on GitHub",
                            shape = RoundedCornerShape(999.dp),
                            topColor = hw.vermilionTop,
                            bottomColor = hw.vermilionBottom,
                            rimColor = hw.vermilionRim,
                            borderBottomColor = hw.vermilionBottom,
                            shadowElevation = 3.dp,
                            onClick = { openBrowserUrl(context, release.htmlUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Download on GitHub",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }

                // Always offer browser fallback when direct download is present
                if (release.apkDownloadUrl != null && !isDownloading) {
                    TextButton(
                        onClick = { openBrowserUrl(context, release.htmlUrl) },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = "Open GitHub Releases in browser",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isDownloading) {
                TextButton(onClick = onCancelDownload) {
                    Text(text = "Cancel")
                }
            } else {
                TextButton(onClick = onLater) {
                    Text(text = "Later")
                }
            }
        },
        dismissButton = if (!isDownloading) {
            {
                TextButton(onClick = onSkipVersion) {
                    Text(
                        text = "Skip version",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            null
        },
    )
}

private fun launchApkInstaller(context: Context, apkFile: File) {
    runCatching {
        context.startActivity(ApkUpdater.buildInstallIntent(context, apkFile))
    }
}

private fun openBrowserUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

private fun formatProgressLabel(downloaded: Long, total: Long, fraction: Float?): String {
    val downloadedMb = downloaded / (1024f * 1024f)
    return if (total > 0L && fraction != null) {
        val totalMb = total / (1024f * 1024f)
        val pct = (fraction * 100).toInt()
        String.format(Locale.US, "Downloading… %.1f / %.1f MB (%d%%)", downloadedMb, totalMb, pct)
    } else {
        String.format(Locale.US, "Downloading… %.1f MB", downloadedMb)
    }
}

private fun cleanMarkdownForDialog(raw: String): String =
    raw.lineSequence()
        .map { line ->
            line.trim()
                .replace(Regex("^#{1,6}\\s*"), "")
                .replace("**", "")
                .replace("`", "")
        }
        .filter { it != "---" }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
