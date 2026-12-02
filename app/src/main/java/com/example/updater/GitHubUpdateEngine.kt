package com.example.updater

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import com.example.BuildConfig
import com.example.data.UpdateChannel
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String = "",
    @Json(name = "name") val name: String? = null,
    @Json(name = "body") val body: String? = null,
    @Json(name = "prerelease") val prerelease: Boolean = false,
    @Json(name = "draft") val draft: Boolean = false,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "assets") val assets: List<GitHubAssetDto> = emptyList()
)

data class GitHubAssetDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "browser_download_url") val downloadUrl: String = "",
    @Json(name = "size") val size: Long = 0L,
    @Json(name = "content_type") val contentType: String? = null
)

interface GitHubReleasesApi {
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubReleaseDto>

    @GET("repos/{owner}/{repo}/releases")
    suspend fun getAllReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<GitHubReleaseDto>>
}

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val publishedAt: String,
    val htmlUrl: String,
    val isPrerelease: Boolean,
    val apkAssetName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val sha256AssetUrl: String?
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo, val installedVersion: String) : UpdateCheckResult
    data class UpToDate(val installedVersion: String, val latestRelease: ReleaseInfo?) : UpdateCheckResult
    data class Offline(val lastKnownVersion: String) : UpdateCheckResult
    data class Error(val message: String, val isRateLimited: Boolean = false) : UpdateCheckResult
}

data class DownloadProgress(
    val bytesRead: Long,
    val totalBytes: Long,
    val percent: Int
)

data class VerifiedApkDownload(
    val apkFile: File,
    val computedSha256: String,
    val expectedSha256: String?,
    val checksumVerified: Boolean
)

/**
 * Real GitHub Releases REST API checker, Semantic Version comparator,
 * streaming APK downloader, and SHA-256 verifier.
 */
object GitHubUpdateEngine {

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "AUROX-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    private val api: GitHubReleasesApi by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubReleasesApi::class.java)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun checkForUpdate(
        context: Context,
        owner: String,
        repo: String,
        channel: UpdateChannel,
        lastKnownVersion: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable(context)) {
            return@withContext UpdateCheckResult.Offline(lastKnownVersion)
        }
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        if (cleanOwner.isEmpty() || cleanRepo.isEmpty()) {
            return@withContext UpdateCheckResult.Error("Configure a valid GitHub owner and repository name.")
        }

        try {
            val installed = BuildConfig.VERSION_NAME
            val releaseDto: GitHubReleaseDto? = if (channel == UpdateChannel.STABLE) {
                val resp = api.getLatestRelease(cleanOwner, cleanRepo)
                when {
                    resp.code() == 403 || resp.code() == 429 ->
                        return@withContext UpdateCheckResult.Error(
                            "GitHub API rate limit reached. Please try again later.",
                            isRateLimited = true
                        )
                    resp.code() == 404 ->
                        return@withContext UpdateCheckResult.Error(
                            "No published releases found for $cleanOwner/$cleanRepo yet."
                        )
                    !resp.isSuccessful ->
                        return@withContext UpdateCheckResult.Error("GitHub returned HTTP ${resp.code()}.")
                    else -> resp.body()?.takeIf { !it.draft && !it.prerelease }
                }
            } else {
                val resp = api.getAllReleases(cleanOwner, cleanRepo)
                when {
                    resp.code() == 403 || resp.code() == 429 ->
                        return@withContext UpdateCheckResult.Error(
                            "GitHub API rate limit reached. Please try again later.",
                            isRateLimited = true
                        )
                    resp.code() == 404 ->
                        return@withContext UpdateCheckResult.Error(
                            "Repository $cleanOwner/$cleanRepo or releases not found."
                        )
                    !resp.isSuccessful ->
                        return@withContext UpdateCheckResult.Error("GitHub returned HTTP ${resp.code()}.")
                    else -> resp.body()?.firstOrNull { !it.draft }
                }
            }

            if (releaseDto == null || releaseDto.tagName.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate(installed, null)
            }

            val apkAsset = releaseDto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            val shaAsset = releaseDto.assets.firstOrNull {
                it.name.endsWith(".sha256", ignoreCase = true) ||
                    it.name.endsWith(".sha256.txt", ignoreCase = true)
            }
            val remoteVersion = normalizeVersion(releaseDto.tagName)
            val info = ReleaseInfo(
                versionName = remoteVersion,
                tagName = releaseDto.tagName,
                title = releaseDto.name?.ifBlank { "AUROX ${releaseDto.tagName}" } ?: "AUROX ${releaseDto.tagName}",
                releaseNotes = releaseDto.body?.ifBlank { "Performance improvements and bug fixes." }
                    ?: "Performance improvements and bug fixes.",
                publishedAt = releaseDto.publishedAt?.substringBefore('T') ?: "",
                htmlUrl = releaseDto.htmlUrl.ifBlank { "https://github.com/$cleanOwner/$cleanRepo/releases" },
                isPrerelease = releaseDto.prerelease,
                apkAssetName = apkAsset?.name,
                apkDownloadUrl = apkAsset?.downloadUrl,
                apkSizeBytes = apkAsset?.size ?: 0L,
                sha256AssetUrl = shaAsset?.downloadUrl
            )

            // Strict SemVer comparison: never downgrade!
            if (isRemoteNewer(installed, remoteVersion)) {
                UpdateCheckResult.UpdateAvailable(info, installed)
            } else {
                UpdateCheckResult.UpToDate(installed, info)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unable to connect to GitHub Releases.")
        }
    }

    suspend fun downloadAndVerifyApk(
        release: ReleaseInfo,
        cacheDir: File,
        onProgress: (DownloadProgress) -> Unit
    ): Result<VerifiedApkDownload> = withContext(Dispatchers.IO) {
        runCatching {
            val url = release.apkDownloadUrl
                ?: error("This release does not contain an APK asset. Open GitHub Releases in browser.")
            require(url.startsWith("https://github.com/") || url.startsWith("https://objects.githubusercontent.com/")) {
                "Untrusted APK download URL blocked for security."
            }

            if (!cacheDir.exists()) cacheDir.mkdirs()

            // Verify available storage space
            val stat = StatFs(cacheDir.absolutePath)
            val freeBytes = stat.availableBytes
            val requiredBytes = (release.apkSizeBytes.coerceAtLeast(10L * 1024 * 1024)) + (20L * 1024 * 1024)
            require(freeBytes > requiredBytes) {
                "Insufficient storage space available to download update APK."
            }

            val fileName = release.apkAssetName?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                ?: "AUROX-${release.tagName}.apk"
            val destFile = File(cacheDir, fileName)
            val tempFile = File(cacheDir, "$fileName.part")

            val req = Request.Builder().url(url).build()
            val response = okHttpClient.newCall(req).execute()
            if (!response.isSuccessful) error("Download failed (HTTP ${response.code}).")

            val body = response.body ?: error("Empty response body.")
            val total = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L

            try {
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { out ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            val pct = if (total > 0) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                            onProgress(DownloadProgress(downloaded, total, pct))
                        }
                    }
                }
            } catch (e: Exception) {
                tempFile.delete()
                throw e
            }

            val computedSha = digest.digest().joinToString("") { String.format(Locale.US, "%02x", it) }

            // Fetch optional .sha256 release asset and verify checksum
            var expectedSha: String? = null
            var verified = false
            if (!release.sha256AssetUrl.isNullOrBlank()) {
                val shaResp = runCatching {
                    okHttpClient.newCall(Request.Builder().url(release.sha256AssetUrl).build()).execute()
                }.getOrNull()
                val shaText = shaResp?.takeIf { it.isSuccessful }?.body?.string()?.trim()
                if (!shaText.isNullOrBlank()) {
                    expectedSha = shaText.split(Regex("\\s+")).firstOrNull()?.lowercase(Locale.US)
                    if (expectedSha != null && expectedSha.length == 64) {
                        if (expectedSha != computedSha) {
                            tempFile.delete()
                            error("SHA-256 verification failed! Expected $expectedSha but got $computedSha.")
                        }
                        verified = true
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            VerifiedApkDownload(
                apkFile = destFile,
                computedSha256 = computedSha,
                expectedSha256 = expectedSha,
                checksumVerified = verified
            )
        }
    }

    fun normalizeVersion(tag: String): String = tag.trim().removePrefix("v").removePrefix("V")

    /**
     * Semantic version comparator (Major.Minor.Patch with optional -prerelease).
     * Returns true strictly if remote > installed (never downgrades).
     */
    fun isRemoteNewer(installedRaw: String, remoteRaw: String): Boolean {
        val inst = parseSemVer(installedRaw)
        val rem = parseSemVer(remoteRaw)
        if (rem.major != inst.major) return rem.major > inst.major
        if (rem.minor != inst.minor) return rem.minor > inst.minor
        if (rem.patch != inst.patch) return rem.patch > inst.patch
        // Same numeric core: stable (empty prerelease) > prerelease
        if (inst.prerelease.isEmpty() && rem.prerelease.isNotEmpty()) return false
        if (inst.prerelease.isNotEmpty() && rem.prerelease.isEmpty()) return true
        return rem.prerelease > inst.prerelease
    }

    private data class SemVer(val major: Int, val minor: Int, val patch: Int, val prerelease: String)

    private fun parseSemVer(raw: String): SemVer {
        val clean = normalizeVersion(raw)
        val core = clean.substringBefore('-')
        val pre = if (clean.contains('-')) clean.substringAfter('-') else ""
        val parts = core.split('.')
        return SemVer(
            major = parts.getOrNull(0)?.toIntOrNull() ?: 0,
            minor = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            patch = parts.getOrNull(2)?.toIntOrNull() ?: 0,
            prerelease = pre
        )
    }
}
