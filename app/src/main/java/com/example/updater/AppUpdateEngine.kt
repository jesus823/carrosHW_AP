package com.example.updater

import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object AppUpdateConfig {
    const val GITHUB_REPOSITORY = "jesus823/carrosHW_AP"
    const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_REPOSITORY/releases"
    const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/$GITHUB_REPOSITORY/releases/latest"
    const val MAX_REDIRECTS = 5
    const val CONNECT_TIMEOUT_MS = 15_000
    const val READ_TIMEOUT_MS = 30_000
    const val MAX_APK_BYTES = 180L * 1024L * 1024L
    const val MAX_API_JSON_BYTES = 2 * 1024 * 1024
    const val UPDATES_CACHE_SUBDIR = "updates"
    const val DOWNLOADED_APK_FILENAME = "update.apk"
}

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val body: String,
    val htmlUrl: String,
    val apkAsset: ReleaseAsset?,
    val isDraft: Boolean,
    val isPrerelease: Boolean
)

enum class UpdateErrorReason {
    NETWORK,
    NO_RELEASES,
    NO_APK_ASSET,
    INSECURE_URL,
    TOO_MANY_REDIRECTS,
    INVALID_APK,
    PACKAGE_MISMATCH,
    INSTALL_LAUNCH_FAILED,
    UNKNOWN
}

class AppUpdateException(
    val reason: UpdateErrorReason,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

object AppUpdateEngine {
    private val ZIP_LOCAL_FILE_HEADER = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    private val ALLOWED_EXACT_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "codeload.github.com"
    )

    fun normalizeVersion(rawVersion: String): String {
        val trimmed = rawVersion.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) {
            trimmed.substring(1).trim()
        } else {
            trimmed
        }
    }

    /**
     * Numeric dot-separated comparison: "1.10" > "1.2", "1.2.0" == "1.2", "v2.0" > "1.99.9".
     * Ignores build/pre-release suffixes when comparing core numeric segments, and treats
     * a clean release ("1.2") as newer than a pre-release of the same core ("1.2-beta").
     */
    fun compareVersions(leftRaw: String, rightRaw: String): Int {
        val leftClean = normalizeVersion(leftRaw)
        val rightClean = normalizeVersion(rightRaw)

        val leftCore = leftClean.substringBefore('-').substringBefore('+')
        val rightCore = rightClean.substringBefore('-').substringBefore('+')

        val leftParts = leftCore.split('.').map { it.trim().toLongOrNull() ?: 0L }
        val rightParts = rightCore.split('.').map { it.trim().toLongOrNull() ?: 0L }

        val maxLen = maxOf(leftParts.size, rightParts.size)
        for (i in 0 until maxLen) {
            val l = leftParts.getOrElse(i) { 0L }
            val r = rightParts.getOrElse(i) { 0L }
            if (l != r) return l.compareTo(r)
        }

        val leftHasPrerelease = leftClean.substringBefore('+').contains('-')
        val rightHasPrerelease = rightClean.substringBefore('+').contains('-')
        return when {
            leftHasPrerelease == rightHasPrerelease -> 0
            leftHasPrerelease -> -1
            else -> 1
        }
    }

    fun isNewerVersion(currentVersion: String, candidateVersion: String): Boolean {
        return compareVersions(candidateVersion, currentVersion) > 0
    }

    fun parseLatestReleaseJson(json: String): ReleaseInfo {
        val root = PureJsonParser.parse(json) as? JsonValue.JsonObject
            ?: throw JsonParseException("Expected JSON object for GitHub release")

        val tagName = root.stringOrNull("tag_name")?.trim().orEmpty()
        if (tagName.isEmpty()) {
            throw JsonParseException("Missing tag_name in GitHub release JSON")
        }

        val versionName = normalizeVersion(tagName)
        val title = root.stringOrNull("name")?.trim().takeUnless { it.isNullOrEmpty() } ?: tagName
        val body = root.stringOrNull("body").orEmpty().trim()
        val htmlUrl = root.stringOrNull("html_url")?.trim()
            .takeUnless { it.isNullOrEmpty() }
            ?: AppUpdateConfig.RELEASES_PAGE_URL
        val isDraft = root.booleanOrNull("draft") ?: false
        val isPrerelease = root.booleanOrNull("prerelease") ?: false

        val assetsArray = root.arrayOrNull("assets").orEmpty()
        val apkAsset = assetsArray
            .mapNotNull { it as? JsonValue.JsonObject }
            .mapNotNull { asset ->
                val name = asset.stringOrNull("name")?.trim().orEmpty()
                val downloadUrl = asset.stringOrNull("browser_download_url")?.trim().orEmpty()
                val sizeBytes = asset.longOrNull("size") ?: 0L
                val contentType = asset.stringOrNull("content_type")?.lowercase().orEmpty()
                val isApk = name.endsWith(".apk", ignoreCase = true) ||
                    contentType == "application/vnd.android.package-archive"
                if (isApk && downloadUrl.isNotEmpty()) {
                    ReleaseAsset(
                        name = name,
                        downloadUrl = downloadUrl,
                        sizeBytes = sizeBytes
                    )
                } else {
                    null
                }
            }
            .firstOrNull()

        return ReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            title = title,
            body = body,
            htmlUrl = htmlUrl,
            apkAsset = apkAsset,
            isDraft = isDraft,
            isPrerelease = isPrerelease
        )
    }

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.rawUserInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        if (host.isEmpty()) return false
        return host in ALLOWED_EXACT_HOSTS || host.endsWith(".githubusercontent.com")
    }

    fun hasValidZipHeader(bytes: ByteArray): Boolean {
        if (bytes.size < ZIP_LOCAL_FILE_HEADER.size) return false
        for (i in ZIP_LOCAL_FILE_HEADER.indices) {
            if (bytes[i] != ZIP_LOCAL_FILE_HEADER[i]) return false
        }
        return true
    }

    fun hasValidZipHeader(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < ZIP_LOCAL_FILE_HEADER.size) {
            return false
        }
        val header = ByteArray(ZIP_LOCAL_FILE_HEADER.size)
        val bytesRead = runCatching {
            FileInputStream(file).use { it.read(header) }
        }.getOrDefault(-1)
        return bytesRead == ZIP_LOCAL_FILE_HEADER.size && hasValidZipHeader(header)
    }

    fun resolveRedirectUrl(baseUrl: String, locationHeader: String): String {
        val base = URI(baseUrl)
        return base.resolve(locationHeader.trim()).toString()
    }

    fun openHttpsConnectionWithRedirects(
        initialUrl: String,
        acceptHeader: String,
        maxRedirects: Int = AppUpdateConfig.MAX_REDIRECTS,
        isCancelled: () -> Boolean = { false }
    ): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0

        while (true) {
            if (isCancelled()) {
                throw AppUpdateException(UpdateErrorReason.NETWORK, "Cancelled")
            }
            if (!isAllowedHttpsUrl(currentUrl)) {
                throw AppUpdateException(
                    UpdateErrorReason.INSECURE_URL,
                    "Blocked non-HTTPS or untrusted URL host"
                )
            }

            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = AppUpdateConfig.CONNECT_TIMEOUT_MS
                readTimeout = AppUpdateConfig.READ_TIMEOUT_MS
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "NachoCarros-AndroidUpdater")
            }

            val code = try {
                connection.responseCode
            } catch (e: Exception) {
                connection.disconnect()
                throw AppUpdateException(UpdateErrorReason.NETWORK, "Network error", e)
            }

            val isRedirect = code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308

            if (!isRedirect) {
                return connection
            }

            val location = connection.getHeaderField("Location")
            connection.disconnect()

            if (location.isNullOrBlank()) {
                throw AppUpdateException(UpdateErrorReason.NETWORK, "Missing redirect location")
            }
            redirects++
            if (redirects > maxRedirects) {
                throw AppUpdateException(
                    UpdateErrorReason.TOO_MANY_REDIRECTS,
                    "Exceeded maximum of $maxRedirects redirects"
                )
            }
            currentUrl = try {
                resolveRedirectUrl(currentUrl, location)
            } catch (e: Exception) {
                throw AppUpdateException(UpdateErrorReason.INSECURE_URL, "Invalid redirect URL", e)
            }
        }
    }
}
