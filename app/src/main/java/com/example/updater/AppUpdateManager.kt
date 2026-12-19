package com.example.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection

class AppUpdateManager(private val context: Context) {

    private val updatesDir: File
        get() = File(context.cacheDir, AppUpdateConfig.UPDATES_CACHE_SUBDIR).apply {
            if (!exists()) mkdirs()
        }

    fun getDownloadedApkFile(): File {
        val dir = updatesDir.canonicalFile
        val target = File(dir, AppUpdateConfig.DOWNLOADED_APK_FILENAME).canonicalFile
        check(target.path.startsWith(dir.path + File.separator)) {
            "APK path escaped updates cache directory"
        }
        return target
    }

    fun clearCachedApk() {
        runCatching {
            val dir = updatesDir
            dir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    suspend fun fetchLatestRelease(): ReleaseInfo = withContext(Dispatchers.IO) {
        val connection = AppUpdateEngine.openHttpsConnectionWithRedirects(
            initialUrl = AppUpdateConfig.LATEST_RELEASE_API_URL,
            acceptHeader = "application/vnd.github+json"
        )
        try {
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                throw AppUpdateException(UpdateErrorReason.NO_RELEASES, "No releases published yet")
            }
            if (code !in 200..299) {
                throw AppUpdateException(UpdateErrorReason.NETWORK, "GitHub API HTTP $code")
            }
            val bodyBytes = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > AppUpdateConfig.MAX_API_JSON_BYTES) {
                        throw AppUpdateException(UpdateErrorReason.UNKNOWN, "API response too large")
                    }
                    bodyBytes.write(buffer, 0, read)
                }
            }
            val jsonText = bodyBytes.toString(Charsets.UTF_8.name())
            try {
                AppUpdateEngine.parseLatestReleaseJson(jsonText)
            } catch (e: JsonParseException) {
                throw AppUpdateException(UpdateErrorReason.UNKNOWN, "Invalid release JSON", e)
            }
        } catch (e: AppUpdateException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw AppUpdateException(UpdateErrorReason.NETWORK, "Failed to query latest release", e)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun downloadAndVerifyApk(
        asset: ReleaseAsset,
        onProgress: (percent: Int?) -> Unit,
        isCancelled: () -> Boolean
    ): File = withContext(Dispatchers.IO) {
        if (!AppUpdateEngine.isAllowedHttpsUrl(asset.downloadUrl)) {
            throw AppUpdateException(
                UpdateErrorReason.INSECURE_URL,
                "Blocked non-HTTPS or untrusted APK URL"
            )
        }

        val finalApk = getDownloadedApkFile()
        val tempApk = File(updatesDir.canonicalFile, "${AppUpdateConfig.DOWNLOADED_APK_FILENAME}.part")
        if (tempApk.exists()) tempApk.delete()

        val connection = AppUpdateEngine.openHttpsConnectionWithRedirects(
            initialUrl = asset.downloadUrl,
            acceptHeader = "application/octet-stream",
            isCancelled = isCancelled
        )

        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw AppUpdateException(UpdateErrorReason.NETWORK, "Download HTTP $code")
            }

            val contentLength = connection.contentLengthLong.takeIf { it > 0L }
                ?: asset.sizeBytes.takeIf { it > 0L }
                ?: -1L
            if (contentLength > AppUpdateConfig.MAX_APK_BYTES) {
                throw AppUpdateException(UpdateErrorReason.INVALID_APK, "APK exceeds max size")
            }

            var totalRead = 0L
            var lastReported = -1
            onProgress(if (contentLength > 0L) 0 else null)

            connection.inputStream.use { input ->
                FileOutputStream(tempApk).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (isCancelled()) {
                            throw CancellationException("APK download cancelled")
                        }
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalRead += read
                        if (totalRead > AppUpdateConfig.MAX_APK_BYTES) {
                            throw AppUpdateException(UpdateErrorReason.INVALID_APK, "APK exceeds max size")
                        }
                        output.write(buffer, 0, read)
                        if (contentLength > 0L) {
                            val percent = ((totalRead * 100L) / contentLength).toInt().coerceIn(0, 100)
                            if (percent != lastReported) {
                                lastReported = percent
                                onProgress(percent)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (isCancelled()) {
                throw CancellationException("APK download cancelled")
            }

            // 1. Validate ZIP local file header magic bytes (PK\x03\x04)
            if (!AppUpdateEngine.hasValidZipHeader(tempApk)) {
                tempApk.delete()
                throw AppUpdateException(
                    UpdateErrorReason.INVALID_APK,
                    "Downloaded file is missing valid ZIP/APK header"
                )
            }

            // 2. Validate packageName inside APK archive matches this installed app
            val archivePackageName = readApkPackageName(tempApk)
            if (archivePackageName.isNullOrBlank()) {
                tempApk.delete()
                throw AppUpdateException(
                    UpdateErrorReason.INVALID_APK,
                    "Could not read APK package archive info"
                )
            }
            if (archivePackageName != context.packageName) {
                tempApk.delete()
                throw AppUpdateException(
                    UpdateErrorReason.PACKAGE_MISMATCH,
                    "APK package '$archivePackageName' != '${context.packageName}'"
                )
            }

            if (finalApk.exists()) finalApk.delete()
            if (!tempApk.renameTo(finalApk)) {
                tempApk.copyTo(finalApk, overwrite = true)
                tempApk.delete()
            }
            finalApk
        } catch (e: CancellationException) {
            tempApk.delete()
            throw e
        } catch (e: AppUpdateException) {
            tempApk.delete()
            throw e
        } catch (e: Exception) {
            tempApk.delete()
            throw AppUpdateException(UpdateErrorReason.NETWORK, "Failed to download APK", e)
        } finally {
            connection.disconnect()
        }
    }

    private fun readApkPackageName(apkFile: File): String? {
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
            info?.packageName
        }.getOrNull()
    }

    fun buildInstallIntent(apkFile: File): Intent {
        val dir = updatesDir.canonicalFile
        val canonicalApk = apkFile.canonicalFile
        check(canonicalApk.path.startsWith(dir.path + File.separator)) {
            "APK must reside inside cache/updates/"
        }
        val authority = "${context.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(context, authority, canonicalApk)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
