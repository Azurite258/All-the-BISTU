package com.bistu.allthebistu.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.bistu.allthebistu.data.log.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String?
)

data class UpdateRelease(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val versionCode: Int?,
    val asset: ReleaseAsset
)

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersionName: String, val latestTag: String? = null) : UpdateCheckResult
    data class Available(val release: UpdateRelease) : UpdateCheckResult
    data class Error(
        val message: String,
        val detail: String = "",
        val releasePageUrl: String = AppUpdater.RELEASES_PAGE_URL
    ) : UpdateCheckResult
}

/**
 * GitHub Releases 解析、版本比较与自动检查节流的纯逻辑（无 Android 依赖，供 JVM 单测直接覆盖）。
 */
internal object AppUpdateParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val sha256HexRegex = Regex("^[0-9a-f]{64}$")
    private val versionCodeRegex = Regex(
        pattern = "(?:versionCode\\s*[:=]?\\s*|\\bvc\\s*[:=]?\\s*)(\\d+)",
        option = RegexOption.IGNORE_CASE
    )
    private val semverTupleRegex = Regex("(\\d+(?:\\.\\d+)+)")

    const val AUTO_CHECK_INTERVAL_MS: Long = 24L * 60L * 60L * 1000L

    fun shouldAutoCheck(
        enabled: Boolean,
        lastCheckedAtMs: Long,
        nowMs: Long,
        intervalMs: Long = AUTO_CHECK_INTERVAL_MS
    ): Boolean {
        if (!enabled) return false
        if (lastCheckedAtMs <= 0L) return true
        return (nowMs - lastCheckedAtMs) >= intervalMs
    }

    fun parseSha256Digest(raw: String?): String? {
        val cleaned = raw?.trim()?.lowercase()?.removePrefix("sha256:")?.trim() ?: return null
        return cleaned.takeIf { sha256HexRegex.matches(it) }
    }

    fun extractVersionCode(tagName: String, name: String, body: String): Int? {
        for (source in listOf(name, tagName, body)) {
            val match = versionCodeRegex.find(source)
            val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (parsed != null && parsed > 0) return parsed
        }
        return null
    }

    fun parseVersionTuple(raw: String): List<Int>? {
        val match = semverTupleRegex.find(raw) ?: return null
        return match.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }.takeIf { it.isNotEmpty() }
    }

    fun isRemoteNewer(
        currentVersionCode: Int,
        currentVersionName: String,
        remoteVersionCode: Int?,
        remoteTagName: String,
        remoteName: String
    ): Boolean {
        if (remoteVersionCode != null) {
            return remoteVersionCode > currentVersionCode
        }
        val remoteTuple = parseVersionTuple(remoteTagName) ?: parseVersionTuple(remoteName) ?: return false
        val currentTuple = parseVersionTuple(currentVersionName) ?: return false
        val maxLen = maxOf(remoteTuple.size, currentTuple.size)
        for (i in 0 until maxLen) {
            val r = remoteTuple.getOrElse(i) { 0 }
            val c = currentTuple.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun selectApkAsset(assets: List<ReleaseAsset>): ReleaseAsset? {
        val apks = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && it.downloadUrl.isNotBlank()
        }
        if (apks.isEmpty()) return null
        return apks.firstOrNull { !it.name.contains("debug", ignoreCase = true) } ?: apks.first()
    }

    fun parseLatestRelease(
        jsonBody: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult {
        val root = runCatching { json.parseToJsonElement(jsonBody).jsonObject }.getOrNull()
            ?: return UpdateCheckResult.Error("解析更新信息失败", "服务端返回格式异常")

        val isDraft = root["draft"]?.jsonPrimitive?.booleanOrNull == true
        val isPrerelease = root["prerelease"]?.jsonPrimitive?.booleanOrNull == true
        val tagName = root["tag_name"]?.jsonPrimitive?.content.orEmpty().trim()
        val name = root["name"]?.jsonPrimitive?.content.orEmpty().trim()
        val body = root["body"]?.jsonPrimitive?.content.orEmpty().trim()
        val htmlUrl = root["html_url"]?.jsonPrimitive?.content.orEmpty().trim()
            .ifBlank { AppUpdater.RELEASES_PAGE_URL }

        if (isDraft || isPrerelease || tagName.isBlank()) {
            return UpdateCheckResult.UpToDate(currentVersionName, tagName.ifBlank { null })
        }

        val remoteVc = extractVersionCode(tagName, name, body)
        if (!isRemoteNewer(currentVersionCode, currentVersionName, remoteVc, tagName, name)) {
            return UpdateCheckResult.UpToDate(currentVersionName, tagName)
        }

        val assets = root["assets"]?.jsonArray.orEmpty().mapNotNull { el ->
            val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            val assetName = obj["name"]?.jsonPrimitive?.content.orEmpty().trim()
            val url = obj["browser_download_url"]?.jsonPrimitive?.content.orEmpty().trim()
            val size = obj["size"]?.jsonPrimitive?.longOrNull ?: 0L
            val digest = parseSha256Digest(obj["digest"]?.jsonPrimitive?.content)
            if (assetName.isBlank() || url.isBlank()) null
            else ReleaseAsset(name = assetName, downloadUrl = url, sizeBytes = size, sha256 = digest)
        }
        val apk = selectApkAsset(assets)
            ?: return UpdateCheckResult.Error(
                message = "发现新版本 $tagName，但未找到 APK 安装包",
                detail = "可点击下方按钮前往 GitHub Release 页面查看",
                releasePageUrl = htmlUrl
            )

        return UpdateCheckResult.Available(
            UpdateRelease(
                tagName = tagName,
                title = name.ifBlank { tagName },
                notes = body.ifBlank { "本次更新未填写详细说明。" },
                htmlUrl = htmlUrl,
                versionCode = remoteVc,
                asset = apk
            )
        )
    }
}

/**
 * 基于 GitHub Releases 的应用内检查更新、下载、完整性/签名校验与系统安装器唤起。
 *
 * - 公开仓库 API 无需 Token，不上传任何设备或用户隐私信息；
 * - 仅接受正式 Release（忽略 draft / prerelease）；
 * - 下载后校验 SHA-256（若提供）与 APK 签名证书一致性，防止损坏或签名不匹配。
 */
object AppUpdater {
    private const val TAG = "AppUpdater"
    const val REPO_SLUG = "Azurite258/All-the-BISTU"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_SLUG/releases"

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkLatest(
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "All-the-BISTU/$currentVersionName")
                .get()
                .build()
            apiClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 404) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersionName)
                }
                if (resp.code == 403 || resp.code == 429) {
                    return@withContext UpdateCheckResult.Error(
                        message = "GitHub 接口请求受限，请稍后再试",
                        detail = "HTTP ${resp.code}"
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckResult.Error(
                        message = "检查更新失败（HTTP ${resp.code}）",
                        detail = "可前往 GitHub Release 页面手动查看"
                    )
                }
                AppUpdateParser.parseLatestRelease(
                    jsonBody = body,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            AppLog.w(TAG, "检查更新超时: ${e.message}")
            UpdateCheckResult.Error("连接 GitHub 超时", "请检查网络，或直接打开 Release 页面手动下载")
        } catch (e: UnknownHostException) {
            AppLog.w(TAG, "检查更新无法解析域名: ${e.message}")
            UpdateCheckResult.Error("无法连接到 GitHub", "请检查网络，或稍后重试")
        } catch (e: IOException) {
            AppLog.w(TAG, "检查更新网络错误: ${e.message}")
            UpdateCheckResult.Error("网络请求失败", e.message.orEmpty().take(80))
        } catch (e: Exception) {
            AppLog.w(TAG, "检查更新异常: ${e.message}")
            UpdateCheckResult.Error("检查更新出错", e.message.orEmpty().take(80))
        }
    }

    suspend fun downloadAndVerify(
        context: Context,
        release: UpdateRelease,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        val safeTag = release.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val partFile = File(updatesDir, "All-the-BISTU-$safeTag.apk.part")
        val finalFile = File(updatesDir, "All-the-BISTU-$safeTag.apk")
        partFile.delete()

        try {
            val req = Request.Builder()
                .url(release.asset.downloadUrl)
                .header("User-Agent", "All-the-BISTU")
                .get()
                .build()
            val call = downloadClient.newCall(req)
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IOException("下载失败（HTTP ${resp.code}）"))
                }
                val body = resp.body ?: return@withContext Result.failure(IOException("响应体为空"))
                val total = body.contentLength().takeIf { it > 0L } ?: release.asset.sizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastReportMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 80L || (total > 0L && downloaded >= total)) {
                                lastReportMs = now
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloaded, total.coerceAtLeast(downloaded))

                // 1) SHA-256 完整性校验（若 GitHub Release asset 提供了 digest）
                val expectedSha = release.asset.sha256
                if (expectedSha != null) {
                    val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                        partFile.delete()
                        return@withContext Result.failure(
                            IllegalStateException("安装包 SHA-256 校验未通过，已删除损坏文件")
                        )
                    }
                }

                // 2) APK 签名证书一致性校验（防止签名不匹配导致覆盖安装失败或被篡改）
                if (!verifyApkSignatureMatchesCurrentApp(context, partFile)) {
                    partFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("安装包签名与当前已安装版本不一致，已中止安装")
                    )
                }

                // 清理旧版本缓存并落盘最终文件
                updatesDir.listFiles()?.forEach { f ->
                    if (f != partFile && f.isFile) f.delete()
                }
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                Result.success(finalFile)
            }
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            AppLog.w(TAG, "下载更新失败: ${e.message}")
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    fun openUnknownSourcesSettings(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openReleasePage(context: Context, url: String = RELEASES_PAGE_URL) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun currentVersionInfo(context: Context): Pair<Int, String> = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
        code to (info.versionName ?: "unknown")
    }.getOrDefault(0 to "unknown")

    private fun verifyApkSignatureMatchesCurrentApp(context: Context, apkFile: File): Boolean {
        return runCatching {
            val pm = context.packageManager
            val flags = PackageManager.GET_SIGNING_CERTIFICATES
            val currentInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false
            if (archiveInfo.packageName != context.packageName) return false

            val currentDigests = signingDigestsOf(currentInfo.signingInfo)
            val archiveDigests = signingDigestsOf(archiveInfo.signingInfo)
            currentDigests.isNotEmpty() && currentDigests == archiveDigests
        }.getOrDefault(false)
    }

    private fun signingDigestsOf(signingInfo: android.content.pm.SigningInfo?): Set<String> {
        if (signingInfo == null) return emptySet()
        val sigs = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        }
        if (sigs.isNullOrEmpty()) return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return sigs.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
