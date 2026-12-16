package com.bistu.allthebistu.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.bistu.allthebistu.data.notes.NoteGeometry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/**
 * AI 提问图片附件的本地持久化与压缩编码工具。
 *
 * - 独立「AI 提问」与笔记 AI 浮窗/停靠面板按 [sessionTag] 分目录存储（`files/ai_attachments/<tag>/`），
 *   互不覆盖；清空对话时整目录清理，不留孤儿文件。
 * - 拍照临时文件落在 `cacheDir/camera_captures/` 并通过已有 FileProvider 授权，无需相机权限。
 * - 历史 JSON 仅存轻量本地路径，重启 App 后可直接加载缩略图，避免巨型 Base64 拖慢 JSON 读写。
 */
object AiAttachmentStore {

    const val SESSION_MAIN = "main"
    const val SESSION_NOTE_FLOAT = "note_float"

    /** 单条消息最多附带图片数（与历史裁剪上限自洽） */
    const val MAX_IMAGES_PER_MESSAGE = 3

    fun sessionDir(context: Context, sessionTag: String): File =
        File(File(context.filesDir, "ai_attachments"), sessionTag)

    /** 创建系统相机拍照输出 URI（需在 file_paths.xml 声明 `camera_captures/`） */
    fun createCameraOutput(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "cap_${System.currentTimeMillis()}_${newId()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    /**
     * 从相册/相机 Uri 解码、等比缩放到长边 <= [maxLongEdge] 并压缩为 JPEG 落盘。
     * 返回落盘绝对路径；失败返回 null。
     */
    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        sessionTag: String,
        maxLongEdge: Int = 1280,
        jpegQuality: Int = 88
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > maxLongEdge * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            val (targetW, targetH) = NoteGeometry.scaledDimensions(
                decoded.width,
                decoded.height,
                maxLongEdge = maxLongEdge
            )
            val finalBitmap = if (targetW != decoded.width || targetH != decoded.height) {
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val dir = sessionDir(context, sessionTag).apply { mkdirs() }
            val outFile = File(dir, "img_${System.currentTimeMillis()}_${newId()}.jpg")
            outFile.outputStream().use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, fos)
            }
            finalBitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /**
     * 把裁剪后的截图（圈画提问 / 即圈即问）缩放到长边 <= [maxLongEdge] 的 PNG 落盘，
     * 返回落盘绝对路径。
     */
    suspend fun saveCroppedPng(
        context: Context,
        bitmap: Bitmap,
        sessionTag: String,
        maxLongEdge: Int = 1024
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val (targetW, targetH) = NoteGeometry.scaledDimensions(
                bitmap.width,
                bitmap.height,
                maxLongEdge = maxLongEdge
            )
            val scaled = if (targetW != bitmap.width || targetH != bitmap.height) {
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } else {
                bitmap
            }
            val dir = sessionDir(context, sessionTag).apply { mkdirs() }
            val outFile = File(dir, "lasso_${System.currentTimeMillis()}_${newId()}.png")
            outFile.outputStream().use { fos ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (scaled !== bitmap) scaled.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /** 读取本地附件文件并编码为 OpenAI 兼容的 `data:image/(png|jpeg);base64,...` */
    fun readAsDataUri(path: String): String? = runCatching {
        if (path.startsWith("data:image/")) return@runCatching path
        val file = File(path)
        if (!file.exists() || !file.isFile) return@runCatching null
        val bytes = file.readBytes()
        if (bytes.isEmpty()) return@runCatching null
        val mime = if (file.name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        "data:$mime;base64,$b64"
    }.getOrNull()

    /** 加载用于缩略图显示的降采样 Bitmap */
    fun loadThumbnailBitmap(path: String, maxEdge: Int = 480): Bitmap? = runCatching {
        val file = File(path)
        if (!file.exists()) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > maxEdge * 2) {
            sample *= 2
        }
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }.getOrNull()

    fun deleteFileQuietly(path: String) {
        runCatching { File(path).delete() }
    }

    /** 清空某个会话的全部附件图片 */
    suspend fun clearSession(context: Context, sessionTag: String) = withContext(Dispatchers.IO) {
        runCatching {
            val dir = sessionDir(context, sessionTag)
            if (dir.exists()) dir.deleteRecursively()
        }
        Unit
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(10)
}
