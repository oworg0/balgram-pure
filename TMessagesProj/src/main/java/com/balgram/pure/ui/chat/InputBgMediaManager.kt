package com.balgram.pure.ui.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.telegram.messenger.AndroidUtilities
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

/**
 * Copies user-selected photo/video into app internal storage (filesDir/input_bg/)
 * so permissions persist across restarts, and caches a sampled Bitmap for instant photo rendering.
 */
object InputBgMediaManager {

    private const val DIR_NAME = "input_bg"
    private const val MAX_FILE_BYTES = 60L * 1024L * 1024L // 60 MB safety cap

    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-input-bg-io").apply { isDaemon = true }
    }

    data class MediaInfo(
        val path: String,
        val isVideo: Boolean,
        val sizeBytes: Long
    )

    @Volatile
    private var cachedPath: String = ""

    @Volatile
    private var cachedModified: Long = -1L

    @Volatile
    private var cachedBitmap: Bitmap? = null

    @JvmStatic
    fun hasValidCustomMedia(): Boolean {
        val path = BalgramConfig.getInputBgMediaPath()
        if (path.isEmpty()) return false
        val f = File(path)
        return f.exists() && f.isFile && f.length() > 0L
    }

    @JvmStatic
    fun isCustomMediaActive(): Boolean {
        return BalgramConfig.getInputBgStyle() == BalgramConfig.InputBgStyle.CUSTOM_MEDIA &&
            hasValidCustomMedia()
    }

    @JvmStatic
    fun savePickedMedia(
        context: Context,
        uri: Uri,
        callback: (Result<MediaInfo>) -> Unit
    ) {
        val appCtx = context.applicationContext
        ioExecutor.execute {
            try {
                val cr = appCtx.contentResolver
                val mime = (cr.getType(uri) ?: "").lowercase()
                val isVideo = when {
                    mime.startsWith("video/") -> true
                    mime.startsWith("image/") -> false
                    else -> {
                        val str = uri.toString().lowercase()
                        str.endsWith(".mp4") || str.endsWith(".webm") || str.endsWith(".mkv") || str.endsWith(".mov")
                    }
                }
                val extFromMime = if (mime.isNotEmpty()) {
                    MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                } else null
                val safeExt = extFromMime?.takeIf { it.isNotBlank() && it.length <= 6 }
                    ?: if (isVideo) "mp4" else "jpg"

                val dir = File(appCtx.filesDir, DIR_NAME)
                if (!dir.exists() && !dir.mkdirs()) {
                    throw IllegalStateException(
                        BalgramLocale.tr(
                            "Не удалось создать папку для фона ввода",
                            "Failed to create folder for input background"
                        )
                    )
                }

                val target = File(dir, "bg_${System.currentTimeMillis()}.$safeExt")
                var totalBytes = 0L
                val input = cr.openInputStream(uri)
                    ?: throw IllegalStateException(
                        BalgramLocale.tr(
                            "Не удалось прочитать выбранный файл",
                            "Failed to read selected file"
                        )
                    )

                input.use { src ->
                    FileOutputStream(target).use { dst ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = src.read(buf)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_FILE_BYTES) {
                                target.delete()
                                throw IllegalStateException(
                                    BalgramLocale.tr(
                                        "Файл слишком большой (максимум 60 МБ)",
                                        "File is too large (maximum 60 MB)"
                                    )
                                )
                            }
                            dst.write(buf, 0, read)
                        }
                        dst.flush()
                    }
                }

                if (totalBytes <= 0L) {
                    target.delete()
                    throw IllegalStateException(
                        BalgramLocale.tr("Выбранный файл пуст", "Selected file is empty")
                    )
                }

                // Delete previous copied files to keep storage clean
                dir.listFiles()?.forEach { f ->
                    if (f.absolutePath != target.absolutePath) {
                        try {
                            f.delete()
                        } catch (_: Throwable) {
                        }
                    }
                }

                clearBitmapCache()

                AndroidUtilities.runOnUIThread {
                    BalgramConfig.setInputBgMediaPath(target.absolutePath)
                    BalgramConfig.setInputBgMediaVideo(isVideo)
                    BalgramConfig.setInputBgStyle(BalgramConfig.InputBgStyle.CUSTOM_MEDIA)
                    PureGraphicsHelper.notifyUiReload(false)
                    callback(Result.success(MediaInfo(target.absolutePath, isVideo, totalBytes)))
                }
            } catch (e: Throwable) {
                AndroidUtilities.runOnUIThread {
                    callback(Result.failure(e))
                }
            }
        }
    }

    @JvmStatic
    fun clearMedia(context: Context) {
        val oldPath = BalgramConfig.getInputBgMediaPath()
        clearBitmapCache()
        BalgramConfig.setInputBgMediaPath("")
        BalgramConfig.setInputBgMediaVideo(false)
        if (BalgramConfig.getInputBgStyle() == BalgramConfig.InputBgStyle.CUSTOM_MEDIA) {
            BalgramConfig.setInputBgStyle(BalgramConfig.InputBgStyle.STOCK)
        }
        val appCtx = context.applicationContext
        ioExecutor.execute {
            try {
                if (oldPath.isNotEmpty()) {
                    File(oldPath).delete()
                }
                val dir = File(appCtx.filesDir, DIR_NAME)
                if (dir.exists()) {
                    dir.listFiles()?.forEach { f ->
                        try {
                            f.delete()
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
        PureGraphicsHelper.notifyUiReload(false)
    }

    @JvmStatic
    fun loadCachedBitmap(path: String, reqWidth: Int, reqHeight: Int, onReady: (Bitmap?) -> Unit) {
        val file = File(path)
        if (!file.exists() || !file.isFile) {
            onReady(null)
            return
        }
        val mod = file.lastModified()
        val existing = cachedBitmap
        if (existing != null && !existing.isRecycled && cachedPath == path && cachedModified == mod) {
            onReady(existing)
            return
        }
        ioExecutor.execute {
            val decoded = decodeSampledBitmap(path, reqWidth.coerceAtLeast(320), reqHeight.coerceAtLeast(120))
            if (decoded != null) {
                cachedPath = path
                cachedModified = mod
                cachedBitmap = decoded
            }
            AndroidUtilities.runOnUIThread {
                onReady(decoded)
            }
        }
    }

    @JvmStatic
    fun getCachedBitmapIfMatches(path: String): Bitmap? {
        val b = cachedBitmap
        return if (b != null && !b.isRecycled && cachedPath == path) b else null
    }

    private fun clearBitmapCache() {
        cachedPath = ""
        cachedModified = -1L
        cachedBitmap = null
    }

    private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w <= 0 || h <= 0) return null

            var inSampleSize = 1
            val maxDim = maxOf(reqWidth, reqHeight).coerceAtLeast(720)
            while ((w / inSampleSize) > maxDim * 2 || (h / inSampleSize) > maxDim * 2) {
                inSampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Throwable) {
            null
        }
    }

    @JvmStatic
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return BalgramLocale.tr("0 КБ", "0 KB")
        return if (bytes >= 1024L * 1024L) {
            BalgramLocale.trFmt("%.1f МБ", "%.1f MB", bytes / (1024.0 * 1024.0))
        } else {
            BalgramLocale.trFmt("%d КБ", "%d KB", (bytes / 1024L).coerceAtLeast(1L))
        }
    }
}
