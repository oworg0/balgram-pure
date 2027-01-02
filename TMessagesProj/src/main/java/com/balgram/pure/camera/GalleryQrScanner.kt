package com.balgram.pure.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.balgram.pure.security.BalgramRedactor
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.telegram.messenger.FileLog
import org.telegram.ui.CameraScanActivity
import java.util.EnumMap

/**
 * Safe gallery QR code decoder backed by `com.google.zxing:core` (already linked in the repo).
 *
 * - Downsamples large gallery images to at most [MAX_DECODE_DIMENSION] before decoding to prevent OOM.
 * - Accepts only `content://` and `file://` URIs.
 * - Sanitizes decoded payloads (strips control characters, enforces [MAX_QR_PAYLOAD_LENGTH]).
 * - Routes all error logging through [BalgramRedactor].
 *
 * TODO(13.5.0, needs-device-verify): Verify HEIC/high-res photo decoding, orientation, and
 * `CameraScanActivity` gallery picker result handling on physical devices.
 */
object GalleryQrScanner {

    const val MAX_DECODE_DIMENSION = 1280
    const val MAX_QR_PAYLOAD_LENGTH = 4096

    private val CONTROL_CHARS_REGEX = Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]""")
    private val URI_OR_PATH_REGEX = Regex("""(?:content|file)://[^\s:;,)'"]+|(?:/[^\s:;,)'"]+)+""")

    private fun logError(stage: String, t: Throwable) {
        val safeMsg = BalgramRedactor.redactExceptionText(t.message).replace(URI_OR_PATH_REGEX, "[PATH]")
        FileLog.e("GalleryQrScanner[$stage]: ${t.javaClass.simpleName}: $safeMsg")
    }

    /**
     * Pure helper: returns true only for local gallery URI schemes (`content`, `file`).
     */
    @JvmStatic
    fun isAllowedUriScheme(scheme: String?): Boolean {
        val normalized = scheme?.trim()?.lowercase() ?: return false
        return normalized == "content" || normalized == "file"
    }

    /**
     * Pure helper: computes a power-of-two `inSampleSize` so neither dimension exceeds [maxDim]
     * by more than a factor of 2x while keeping memory usage bounded.
     */
    @JvmStatic
    @JvmOverloads
    fun calculateInSampleSize(
        width: Int,
        height: Int,
        maxDim: Int = MAX_DECODE_DIMENSION
    ): Int {
        if (width <= 0 || height <= 0 || maxDim <= 0) return 1
        var sampleSize = 1
        val maxSide = maxOf(width, height)
        while ((maxSide / sampleSize) > maxDim) {
            sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }

    /**
     * Pure helper: trims and strips control characters from a decoded QR payload, returning
     * null if empty or invalid. Payloads exceeding [MAX_QR_PAYLOAD_LENGTH] are safely capped.
     */
    @JvmStatic
    @JvmOverloads
    fun sanitizeQrResult(
        raw: String?,
        maxLength: Int = MAX_QR_PAYLOAD_LENGTH
    ): String? {
        if (raw.isNullOrEmpty() || maxLength <= 0) return null
        val cleaned = CONTROL_CHARS_REGEX.replace(raw, "").trim()
        if (cleaned.isEmpty()) return null
        return if (cleaned.length > maxLength) cleaned.substring(0, maxLength) else cleaned
    }

    /**
     * Pure helper: redacts sensitive tokens, query parameters, and paths from a URI string for logs.
     */
    @JvmStatic
    fun sanitizeUriForLog(uriString: String?): String {
        if (uriString.isNullOrBlank()) return "[EMPTY_URI]"
        val withoutQuery = uriString.substringBefore('?').substringBefore('#')
        val redacted = BalgramRedactor.redactExceptionText(withoutQuery)
        return redacted.replace(URI_OR_PATH_REGEX, "[URI]")
    }

    /**
     * Minimal delegation entrypoint for `CameraScanActivity.onActivityResultFragment`.
     * Returns true when a valid QR code was decoded and forwarded to [delegate].
     */
    @JvmStatic
    fun tryHandleGalleryResult(
        context: Context?,
        uri: Uri?,
        delegate: CameraScanActivity.CameraScanActivityDelegate?
    ): Boolean {
        if (context == null || uri == null) return false
        val decoded = decodeFromUri(context, uri) ?: return false
        if (delegate != null) {
            delegate.didFindQr(decoded)
        }
        return true
    }

    /**
     * Safely downsamples an image from [uri] and attempts QR decoding via ZXing.
     */
    @JvmStatic
    @JvmOverloads
    fun decodeFromUri(
        context: Context?,
        uri: Uri?,
        maxDim: Int = MAX_DECODE_DIMENSION
    ): String? {
        if (context == null || uri == null) return null
        if (!isAllowedUriScheme(uri.scheme)) {
            FileLog.e("GalleryQrScanner[scheme]: rejected scheme=${sanitizeUriForLog(uri.scheme)}")
            return null
        }
        var bitmap: Bitmap? = null
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = false
            }
            bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
            decodeFromBitmap(bitmap)
        } catch (oom: OutOfMemoryError) {
            logError("oom", oom)
            null
        } catch (t: Throwable) {
            logError("uri", t)
            null
        } finally {
            if (bitmap != null && !bitmap.isRecycled) {
                try {
                    bitmap.recycle()
                } catch (_: Throwable) {
                }
            }
        }
    }

    /**
     * Decodes a QR code from an already-loaded [bitmap] using ZXing's [QRCodeReader].
     * Tries [HybridBinarizer] first, then falls back to [GlobalHistogramBinarizer].
     */
    @JvmStatic
    fun decodeFromBitmap(bitmap: Bitmap?): String? {
        if (bitmap == null || bitmap.isRecycled) return null
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        return try {
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
                put(DecodeHintType.TRY_HARDER, true)
                put(DecodeHintType.CHARACTER_SET, "UTF-8")
            }
            val reader = QRCodeReader()
            val text = try {
                reader.decode(BinaryBitmap(HybridBinarizer(source)), hints)?.text
            } catch (_: NotFoundException) {
                reader.reset()
                try {
                    reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints)?.text
                } catch (_: NotFoundException) {
                    null
                }
            }
            sanitizeQrResult(text)
        } catch (oom: OutOfMemoryError) {
            logError("bitmap_oom", oom)
            null
        } catch (t: Throwable) {
            logError("bitmap", t)
            null
        }
    }
}
