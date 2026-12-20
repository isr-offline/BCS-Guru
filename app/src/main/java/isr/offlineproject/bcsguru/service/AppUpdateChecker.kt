package isr.offlineproject.bcsguru.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.work.*
import com.google.gson.Gson
import isr.offlineproject.bcsguru.R
import isr.offlineproject.bcsguru.MainActivity
import isr.offlineproject.bcsguru.utils.NetworkGate
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight offline-capable auto-update checker for BCS Guru.
 *
 * - Checks version.json from GitHub (or custom URL) against installed versionCode
 * - Downloads APK with real byte-level progress reporting
 * - Installs via FileProvider Intent
 * - Supports periodic background checking via WorkManager
 *
 * No extra dependencies — uses only java.net.HttpURLConnection + Gson.
 */
class AppUpdateChecker(private val context: Context) {

    var updateManifestUrl: String = UPDATE_MANIFEST_URL
    var githubApiUrl: String = GITHUB_API_URL
    var githubReleasesUrl: String = GITHUB_RELEASES_URL

    private val gson = Gson()
    private val pendingDownloads = mutableSetOf<String>()

    /** A single release note entry. */
    data class ReleaseNote(
        val versionName: String,
        val releaseNotes: String,
        val releaseDate: String
    )

    data class UpdateManifest(
        val versionCode: Int = 0,
        val versionName: String = "",
        val downloadUrl: String = "",
        val downloadSizeMb: Double = 0.0,
        val releaseNotes: String = "",
        val releaseDate: String = ""
    )

    data class UpdateCheckResult(
        val hasUpdate: Boolean,
        val manifest: UpdateManifest? = null,
        val error: String? = null
    )

    fun getInstalledVersionCode(): Int {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode
            }
        } catch (t: Throwable) { 1 }
    }

    fun getInstalledVersionName(): String {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pkgInfo.versionName ?: "1.0"
        } catch (e: Exception) { "1.0" }
    }

    /**
     * Compare two dot-separated version strings (e.g., "1.0.4" vs "1.0.3").
     * Returns true if `latest` is strictly newer than `installed`.
     */
    fun isVersionNewer(latest: String, installed: String): Boolean {
        fun parseParts(v: String): List<Int> =
            v.trim().removePrefix("v").removePrefix("V")
                .split(".")
                .mapNotNull { seg -> Regex("^\\d+").find(seg.trim())?.value?.toIntOrNull() }
        val l = parseParts(latest)
        val i = parseParts(installed)
        for (idx in 0 until maxOf(l.size, i.size)) {
            val lv = l.getOrElse(idx) { 0 }
            val iv = i.getOrElse(idx) { 0 }
            if (lv != iv) return lv > iv
        }
        return false
    }

    /**
     * Check for updates: tries GitHub Releases API first (auto-discovers latest tag),
     * falls back to the static version.json on the main branch.
     */
    fun checkForUpdates(): UpdateCheckResult {
        // Developer network kill switch: never touch the network.
        if (NetworkGate.isBlocked()) return UpdateCheckResult(false, error = BengaliErrors.KILL_SWITCH)
        // Try GitHub Releases API first (rich release notes + exact byte size)
        val githubResult = checkViaGitHubApi()
        if (githubResult != null) return githubResult

        // Fallback 1: GitHub web release redirect (immune to unauthenticated 60/hr API rate limits)
        val webResult = checkViaGitHubWebRelease()
        if (webResult != null) return webResult

        // Fallback 2: check static version.json
        return checkViaStaticManifest()
    }

    /**
     * Check via GitHub Releases API — auto-discovers the latest release tag
     * without needing to maintain a separate version.json file.
     */
    private fun checkViaGitHubApi(): UpdateCheckResult? {
        return try {
            val url = URL(githubApiUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BCS-Guru/${getInstalledVersionName()} (Android)")
                requestMethod = "GET"
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return checkViaGitHubReleasesList()
            }

            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            val release = gson.fromJson(jsonString, Map::class.java) ?: return checkViaGitHubReleasesList()
            parseGitHubRelease(release) ?: checkViaGitHubReleasesList()
        } catch (_: Exception) {
            null // fallback to static manifest
        }
    }

    private fun checkViaGitHubReleasesList(): UpdateCheckResult? {
        return try {
            val url = URL(githubReleasesUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BCS-Guru/${getInstalledVersionName()} (Android)")
                requestMethod = "GET"
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            val list = gson.fromJson(jsonString, List::class.java) ?: return null
            val firstRelease = list.firstOrNull() as? Map<*, *> ?: return null
            parseGitHubRelease(firstRelease)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseGitHubRelease(release: Map<*, *>): UpdateCheckResult? {
        val tagName = release["tag_name"] as? String ?: return null
        val versionName = tagName.trim().removePrefix("v").removePrefix("V")
        val body = (release["body"] as? String) ?: ""
        val htmlUrl = (release["html_url"] as? String) ?: ""

        val assets = release["assets"] as? List<*>
        val apkAsset = assets?.firstOrNull { asset ->
            val name = (asset as? Map<*, *>)?.get("name") as? String ?: ""
            name.endsWith(".apk", ignoreCase = true)
        } as? Map<*, *>

        val downloadUrl = (apkAsset?.get("browser_download_url") as? String) ?: htmlUrl
        if (downloadUrl.isBlank()) return null
        val sizeBytes = (apkAsset?.get("size") as? Number)?.toLong() ?: 0L
        val sizeMb = sizeBytes / (1024.0 * 1024.0)

        val manifest = UpdateManifest(
            versionCode = 0, // compared via versionName
            versionName = versionName,
            downloadUrl = downloadUrl,
            downloadSizeMb = Math.round(sizeMb * 10.0) / 10.0,
            releaseNotes = normalizeMarkdown(body).take(500),
            releaseDate = (release["published_at"] as? String ?: "").take(10)
        )

        return UpdateCheckResult(
            hasUpdate = isVersionNewer(versionName, getInstalledVersionName()),
            manifest = manifest
        )
    }

    /**
     * Rate-limit-free fallback using GitHub's public web release redirect:
     * /releases/latest -> /releases/tag/<tag>, then /releases/expanded_assets/<tag>
     * to discover the attached .apk asset URL.
     */
    private fun checkViaGitHubWebRelease(): UpdateCheckResult? {
        return try {
            val latestUrl = URL("https://github.com/isr-offline/BCS-Guru/releases/latest")
            val conn = (latestUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "BCS-Guru/${getInstalledVersionName()} (Android)")
                requestMethod = "GET"
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val finalUrl = conn.url.toString()
            conn.inputStream.close()

            val tagMatch = Regex("""/releases/tag/([^/?#]+)""").find(finalUrl) ?: return null
            val rawTag = java.net.URLDecoder.decode(tagMatch.groupValues[1], "UTF-8").trim()
            val versionName = rawTag.removePrefix("v").removePrefix("V")

            var downloadUrl = finalUrl
            var releaseNotes = ""
            try {
                val assetsUrl = URL("https://github.com/isr-offline/BCS-Guru/releases/expanded_assets/$rawTag")
                val aConn = (assetsUrl.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "BCS-Guru/${getInstalledVersionName()} (Android)")
                }
                if (aConn.responseCode == HttpURLConnection.HTTP_OK) {
                    val html = aConn.inputStream.bufferedReader().use { it.readText() }
                    val apkMatch = Regex("""href="([^"]*?/releases/download/[^"]+?\.apk)"""").find(html)
                    if (apkMatch != null) {
                        val href = apkMatch.groupValues[1]
                        downloadUrl = if (href.startsWith("http")) href else "https://github.com$href"
                    }
                }
            } catch (_: Exception) {}

            val manifest = UpdateManifest(
                versionCode = 0,
                versionName = versionName,
                downloadUrl = downloadUrl,
                downloadSizeMb = 0.0,
                releaseNotes = releaseNotes,
                releaseDate = ""
            )
            UpdateCheckResult(
                hasUpdate = isVersionNewer(versionName, getInstalledVersionName()),
                manifest = manifest
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Fallback: fetch static version.json from the main branch. */
    private fun checkViaStaticManifest(): UpdateCheckResult {
        return try {
            val url = URL(updateManifestUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "BCS-Guru/${getInstalledVersionName()}")
            connection.requestMethod = "GET"

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                    UpdateCheckResult(false)
                } else {
                    UpdateCheckResult(false, error = BengaliErrors.httpError(responseCode))
                }
            }

            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            val manifest = gson.fromJson(jsonString, UpdateManifest::class.java)
                ?: return UpdateCheckResult(false, error = BengaliErrors.INVALID_MANIFEST)

            val installedCode = getInstalledVersionCode()
            // Compare both versionCode AND versionName — version.json must be manually
            // bumped, so the versionName comparison catches cases where the file
            // on the main branch wasn't updated yet but versionCode was.
            val hasUpdateByCode = manifest.versionCode > installedCode
            val hasUpdateByName = manifest.versionName.isNotBlank() &&
                isVersionNewer(manifest.versionName, getInstalledVersionName())
            UpdateCheckResult(
                hasUpdate = hasUpdateByCode || hasUpdateByName,
                manifest = manifest,
                error = if (manifest.downloadUrl.isBlank()) BengaliErrors.NO_DOWNLOAD_URL else null
            )
        } catch (e: java.net.UnknownHostException) {
            UpdateCheckResult(false, error = BengaliErrors.NO_INTERNET)
        } catch (e: java.net.SocketTimeoutException) {
            UpdateCheckResult(false, error = BengaliErrors.TIMEOUT)
        } catch (e: Exception) {
            UpdateCheckResult(false, error = BengaliErrors.GENERIC + (e.message ?: ""))
        }
    }

    /**
     * Normalize Markdown release notes to clean plain text for display.
     * Strips headings, bold/italic, links, list markers, code fences,
     * blockquotes, horizontal rules, and HTML tags.
     */
    private fun normalizeMarkdown(md: String): String {
        return md
            .replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "")       // # Heading → text (all 6 levels)
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")                   // **bold** → bold
            .replace(Regex("\\*(.*?)\\*"), "$1")                           // *italic* → italic
            .replace(Regex("~~(.*?)~~"), "$1")                               // ~~strikethrough~~ → strikethrough
            .replace(Regex("`{1,3}[^`]*`{1,3}"), "")                        // `code` → ""
            .replace(Regex("\\[([^]]+)\\]\\([^)]+\\)"), "$1")            // [text](url) → text
            .replace(Regex("^[-*+]\\s+", RegexOption.MULTILINE), "")        // - list → list
            .replace(Regex("^\\d+\\.\\s+", RegexOption.MULTILINE), "")    // 1. list → list
            .replace(Regex("^>\\s?", RegexOption.MULTILINE), "")            // > quote → quote
            .replace(Regex("^[-*_]{3,}$", RegexOption.MULTILINE), "")       // --- → ""
            .replace(Regex("<[^>]+>"), "")                                   // <html> → ""
            .replace(Regex("```[\\s\\S]*?```"), "")                         // code fences → ""
            .replace(Regex("\n{3,}"), "\n\n")                                // 3+ newlines → 2
            .trim()
    }

    /**
     * Download APK with real byte-level progress reporting.
     * @param downloadUrl The URL to download from
     * @param onProgress Called on the calling thread: (bytesDownloaded, totalBytes)
     * @return The downloaded File, or null on failure
     */
    fun downloadApk(
        downloadUrl: String,
        onProgress: ((Long, Long) -> Unit)? = null
    ): File? {
        if (NetworkGate.isBlocked()) return null
        if (pendingDownloads.contains(downloadUrl)) return null
        pendingDownloads.add(downloadUrl)

        return try {
            val url = URL(downloadUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.connect()

            val totalBytes = connection.contentLengthLong.coerceAtLeast(0)
            val apkFile = File(context.cacheDir, "bcsguru_update_${System.currentTimeMillis()}.apk")

            connection.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalRead: Long = 0
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        if (totalBytes > 0) {
                            onProgress?.invoke(totalRead, totalBytes)
                        }
                    }
                }
            }

            pendingDownloads.remove(downloadUrl)
            apkFile
        } catch (e: Exception) {
            pendingDownloads.remove(downloadUrl)
            null
        }
    }

    /** Install the downloaded APK via FileProvider Intent. */
    fun installApk(apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) { false }
    }

    // ── Background Periodic Check ──

    /**
     * Fetch release notes for the last N releases from GitHub API.
     * Returns a list of (versionName, releaseNotes, releaseDate) sorted newest-first.
     * Falls back to an empty list on any error.
     */
    fun fetchRecentReleaseNotes(count: Int = 3): List<ReleaseNote> {
        if (NetworkGate.isBlocked()) return emptyList()
        return try {
            val url = URL("$githubReleasesUrl?per_page=${count.coerceAtLeast(1)}")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "BCS-Guru/${getInstalledVersionName()}")
            connection.requestMethod = "GET"

            if (connection.responseCode != HttpURLConnection.HTTP_OK) return emptyList()

            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            val type = object : com.google.gson.reflect.TypeToken<List<Map<String, Any>>>() {}.type
            val releases: List<Map<String, Any>> = gson.fromJson(jsonString, type) ?: return emptyList()

            releases.mapNotNull { release ->
                val tag = release["tag_name"] as? String ?: return@mapNotNull null
                val versionName = tag.removePrefix("v")
                val body = (release["body"] as? String)?.take(500) ?: ""
                val date = (release["published_at"] as? String ?: "").take(10)
                ReleaseNote(versionName, normalizeMarkdown(body), date)
            }.filter { note ->
                versionNameComparator(note.versionName, getInstalledVersionName()) >= 0
            }.take(count)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Compare two version strings. Returns negative if v1 < v2, 0 if equal, positive if v1 > v2. */
    private fun versionNameComparator(v1: String, v2: String): Int {
        val p1 = v1.split(".").mapNotNull { it.toIntOrNull() }
        val p2 = v2.split(".").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(p1.size, p2.size)) {
            val a = p1.getOrElse(i) { 0 }
            val b = p2.getOrElse(i) { 0 }
            if (a != b) return a - b
        }
        return 0
    }

    /**
     * Download a database file with byte-level progress reporting.
     * Reuses the same HttpURLConnection + chunked-write pattern as downloadApk.
     * @param downloadUrl Direct URL to the .db file
     * @param onProgress Called with (bytesDownloaded, totalBytes)
     * @return The downloaded File, or null on failure
     */
    fun downloadDatabase(
        downloadUrl: String,
        onProgress: ((Long, Long) -> Unit)? = null
    ): File? {
        if (NetworkGate.isBlocked()) return null
        if (pendingDownloads.contains(downloadUrl)) return null
        pendingDownloads.add(downloadUrl)

        return try {
            val url = URL(downloadUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.connect()

            val totalBytes = connection.contentLengthLong.coerceAtLeast(0)
            val dbFile = File(context.cacheDir, "bcsguru_db_update_${System.currentTimeMillis()}.db")

            connection.inputStream.use { input ->
                FileOutputStream(dbFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalRead: Long = 0
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        if (totalBytes > 0) {
                            onProgress?.invoke(totalRead, totalBytes)
                        }
                    }
                }
            }

            pendingDownloads.remove(downloadUrl)
            dbFile
        } catch (e: Exception) {
            pendingDownloads.remove(downloadUrl)
            null
        }
    }

    /**
     * Data class for database update manifest (fetched from GitHub).
     */
    data class DbUpdateManifest(
        val version: Int = 0,
        val versionName: String = "",
        val downloadUrl: String = "",
        val downloadSizeMb: Double = 0.0,
        val releaseNotes: String = "",
        val releaseDate: String = ""
    )

    /**
     * Check for database updates via GitHub API.
     * Looks for a release asset matching *db.zip or *database.zip.
     * Falls back to checking the static "db_version.json" manifest.
     */
    fun checkForDbUpdates(): DbUpdateManifest? {
        if (NetworkGate.isBlocked()) return null
        // Try GitHub Releases API first
        val githubResult = checkDbViaGitHubApi()
        if (githubResult != null) return githubResult

        // Fallback: static db_version.json
        return checkDbViaStaticManifest()
    }

    private fun checkDbViaGitHubApi(): DbUpdateManifest? {
        return try {
            val url = URL(githubApiUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "BCS-Guru-DB/${getInstalledVersionName()}")

            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null

            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            val release = gson.fromJson(jsonString, Map::class.java) ?: return null
            val tagName = release["tag_name"] as? String ?: return null
            val versionName = tagName.removePrefix("v")
            val body = (release["body"] as? String) ?: ""

            // Find database asset (look for .db.zip or .db files)
            val assets = release["assets"] as? List<*> ?: return null
            val matched = assets.firstOrNull { asset ->
                val name = (asset as? Map<*, *>)?.get("name") as? String ?: ""
                name.contains("db", ignoreCase = true) &&
                    (name.endsWith(".db") || name.endsWith(".zip") || name.endsWith(".db.zip"))
            } ?: return null
            val dbAsset = matched as? Map<*, *> ?: return null

            val downloadUrl = dbAsset["browser_download_url"] as? String ?: return null
            val sizeBytes = (dbAsset["size"] as? Number)?.toLong() ?: 0L
            val sizeMb = sizeBytes / (1024.0 * 1024.0)

            DbUpdateManifest(
                version = 0,
                versionName = versionName,
                downloadUrl = downloadUrl,
                downloadSizeMb = Math.round(sizeMb * 10.0) / 10.0,
                releaseNotes = normalizeMarkdown(body).take(500),
                releaseDate = (release["published_at"] as? String ?: "").take(10)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun checkDbViaStaticManifest(): DbUpdateManifest? {
        return try {
            val url = URL(DATABASE_MANIFEST_URL)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "BCS-Guru-DB/${getInstalledVersionName()}")

            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null

            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            gson.fromJson(jsonString, DbUpdateManifest::class.java)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Direct download URL for the latest pre-seeded database.
     * Users can also manually download from this link in their browser.
     */
    var databaseDownloadUrl: String = DATABASE_DOWNLOAD_URL

    companion object {
        const val UPDATE_MANIFEST_URL =
            "https://raw.githubusercontent.com/isr-offline/BCS-Guru/main/version.json"
        const val GITHUB_API_URL =
            "https://api.github.com/repos/isr-offline/BCS-Guru/releases/latest"
        const val GITHUB_RELEASES_URL =
            "https://api.github.com/repos/isr-offline/BCS-Guru/releases"
        const val DATABASE_MANIFEST_URL =
            "https://raw.githubusercontent.com/isr-offline/BCS-Guru/main/db_version.json"
        /**
         * Direct URL to download the latest pre-seeded SQLite database.
         * Hosted on Proton Drive (encrypted, privacy-respecting file hosting).
         * The app opens this URL in the browser for manual download.
         */
        const val DATABASE_DOWNLOAD_URL =
            "https://drive.proton.me/urls/JGEVHNHCH4#YKkliYW6iqxC"
        private const val PREFS_NAME = "bcs_guru_update_prefs"
        private const val KEY_BACKGROUND_CHECK_ENABLED = "background_update_check"
        private const val WORK_NAME = "bcs_guru_update_check"
        private const val CHANNEL_ID = "bcs_guru_updates"
        private const val NOTIFICATION_ID = 1001

        fun isBackgroundCheckEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_BACKGROUND_CHECK_ENABLED, false)
        }

        fun setBackgroundCheckEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_BACKGROUND_CHECK_ENABLED, enabled).apply()
            if (enabled) {
                schedulePeriodicCheck(context)
            } else {
                cancelPeriodicCheck(context)
            }
        }

        private fun schedulePeriodicCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, java.util.concurrent.TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        private fun cancelPeriodicCheck(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        /** Show a system notification when a background check finds an update. */
        fun showUpdateNotification(context: Context, versionName: String) {
            createNotificationChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("📦 BCS Guru আপডেট")
                .setContentText("নতুন সংস্করণ v$versionName পাওয়া গেছে! সেটিংসে গিয়ে ডাউনলোড করুন।")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        }

        private fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "BCS Guru আপডেট",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "নতুন আপডেট সম্পর্কে নোটিফিকেশন"
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(channel)
            }
        }
    }
}

/** Bengali error messages for the update checker. */
object BengaliErrors {
    const val NO_INTERNET = "ইন্টারনেট সংযোগ নেই"
    const val KILL_SWITCH = "নেটওয়ার্ক কিল সুইচ চালু আছে — অ্যাপটি ইন্টারনেট থেকে বিচ্ছিন্ন"
    const val TIMEOUT = "সংযোগের সময় শেষ"
    const val NO_DOWNLOAD_URL = "ডাউনলোড লিংক নেই"
    const val INVALID_MANIFEST = "আপডেট তথ্য পাওয়া যায়নি"
    const val GENERIC = "ত্রুটি: "
    fun httpError(code: Int) = "সার্ভার ত্রুটি (HTTP $code)"
}
