package com.balgram.pure.data.ayu

import android.content.Context
import android.os.StatFs
import org.telegram.messenger.FileLoader
import org.telegram.messenger.FileLog
import org.telegram.tgnet.TLRPC
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Safely copies and caches media files of intercepted/deleted messages into
 * context.filesDir/ayu_media/ with disk-space and size safeguards.
 */
object AyuMediaManager {
    private const val MEDIA_DIR_NAME = "ayu_media"
    private const val MIN_FREE_BYTES_MARGIN = 64L * 1024L * 1024L // 64 MB safety reserve
    private const val MAX_SINGLE_FILE_BYTES = 64L * 1024L * 1024L // 64 MB per cached file

    @Volatile
    private var mediaDir: File? = null

    @JvmStatic
    fun init(context: Context) {
        if (mediaDir == null) {
            synchronized(this) {
                if (mediaDir == null) {
                    val dir = File(context.applicationContext.filesDir, MEDIA_DIR_NAME)
                    if (!dir.exists()) {
                        try {
                            dir.mkdirs()
                        } catch (t: Throwable) {
                            FileLog.e("AyuMedia mkdirs failed", t)
                        }
                    }
                    mediaDir = dir
                }
            }
        }
    }

    private fun ensureDir(): File? {
        val dir = mediaDir ?: return null
        if (!dir.exists()) {
            try {
                dir.mkdirs()
            } catch (t: Throwable) {
                return null
            }
        }
        return if (dir.exists() && dir.canWrite()) dir else null
    }

    private fun hasEnoughSpace(requiredBytes: Long, targetDir: File): Boolean {
        return try {
            val stat = StatFs(targetDir.absolutePath)
            val available = stat.availableBlocksLong * stat.blockSizeLong
            available > requiredBytes + MIN_FREE_BYTES_MARGIN
        } catch (t: Throwable) {
            // Fallback to File.getUsableSpace
            try {
                targetDir.usableSpace > requiredBytes + MIN_FREE_BYTES_MARGIN
            } catch (_: Throwable) {
                false
            }
        }
    }

    data class CachedMediaResult(
        val path: String,
        val mime: String,
        val size: Long
    )

    @JvmStatic
    fun cacheMessageMedia(account: Int, dialogId: Long, msg: TLRPC.Message): CachedMediaResult? {
        val dir = ensureDir() ?: return null
        val sourceFile = resolveLocalMediaFile(account, msg) ?: return null
        if (!sourceFile.exists() || !sourceFile.isFile) return null

        val size = try {
            sourceFile.length()
        } catch (_: Throwable) {
            0L
        }
        if (size <= 0L || size > MAX_SINGLE_FILE_BYTES) {
            return null
        }
        if (!hasEnoughSpace(size, dir)) {
            FileLog.e("AyuMedia skipped caching due to low disk space (need=$size)")
            return null
        }

        val mime = resolveMimeType(msg)
        val ext = guessExtension(sourceFile.name, mime)
        val targetName = "a${account}_d${dialogId}_m${msg.id}$ext"
        val targetFile = File(dir, targetName)
        if (targetFile.exists() && targetFile.length() == size) {
            return CachedMediaResult(targetFile.absolutePath, mime, size)
        }

        val tmpFile = File(dir, "$targetName.tmp")
        return try {
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            CachedMediaResult(targetFile.absolutePath, mime, targetFile.length())
        } catch (t: Throwable) {
            try {
                if (tmpFile.exists()) tmpFile.delete()
            } catch (_: Throwable) {
            }
            FileLog.e("AyuMedia copy failed", t)
            null
        }
    }

    private fun resolveLocalMediaFile(account: Int, msg: TLRPC.Message): File? {
        try {
            if (!msg.attachPath.isNullOrEmpty()) {
                val attached = File(msg.attachPath)
                if (attached.exists() && attached.isFile) {
                    return attached
                }
            }
            val media = msg.media ?: return null
            val loader = FileLoader.getInstance(account)
            val file: File? = when (media) {
                is TLRPC.TL_messageMediaPhoto -> media.photo?.let { loader.getPathToAttach(it, true) }
                is TLRPC.TL_messageMediaDocument -> media.document?.let { loader.getPathToAttach(it, true) }
                else -> null
            }
            if (file != null && file.exists() && file.isFile) {
                return file
            }
            val fallbackFile: File? = when (media) {
                is TLRPC.TL_messageMediaPhoto -> media.photo?.let { loader.getPathToAttach(it, false) }
                is TLRPC.TL_messageMediaDocument -> media.document?.let { loader.getPathToAttach(it, false) }
                else -> null
            }
            if (fallbackFile != null && fallbackFile.exists() && fallbackFile.isFile) {
                return fallbackFile
            }
        } catch (t: Throwable) {
            FileLog.e("AyuMedia resolveLocalMediaFile error", t)
        }
        return null
    }

    private fun resolveMimeType(msg: TLRPC.Message): String {
        val media = msg.media ?: return ""
        return when (media) {
            is TLRPC.TL_messageMediaPhoto -> "image/jpeg"
            is TLRPC.TL_messageMediaDocument -> media.document?.mime_type ?: "application/octet-stream"
            else -> ""
        }
    }

    private fun guessExtension(name: String, mime: String): String {
        val dot = name.lastIndexOf('.')
        if (dot > 0 && dot < name.length - 1 && name.length - dot <= 6) {
            return name.substring(dot)
        }
        return when {
            mime == "image/jpeg" -> ".jpg"
            mime == "image/png" -> ".png"
            mime == "image/webp" -> ".webp"
            mime == "video/mp4" -> ".mp4"
            mime == "audio/ogg" -> ".ogg"
            mime == "audio/mpeg" -> ".mp3"
            else -> ".bin"
        }
    }

    @JvmStatic
    fun getCacheSizeBytes(): Long {
        val dir = mediaDir ?: return 0L
        if (!dir.exists()) return 0L
        return try {
            dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        } catch (_: Throwable) {
            0L
        }
    }

    @JvmStatic
    fun getCacheFileCount(): Int {
        val dir = mediaDir ?: return 0
        if (!dir.exists()) return 0
        return try {
            dir.listFiles()?.count { it.isFile } ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    @JvmStatic
    fun clearCache() {
        val dir = mediaDir ?: return
        if (!dir.exists()) return
        try {
            dir.listFiles()?.forEach { file ->
                try {
                    if (file.isFile) file.delete()
                } catch (_: Throwable) {
                }
            }
        } catch (t: Throwable) {
            FileLog.e("AyuMedia clearCache error", t)
        }
    }
}
