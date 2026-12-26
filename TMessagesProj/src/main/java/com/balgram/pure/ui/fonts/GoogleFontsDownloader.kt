package com.balgram.pure.ui.fonts

import android.content.Context
import com.balgram.pure.i18n.BalgramLocale
import okhttp3.OkHttpClient
import okhttp3.Request
import org.telegram.messenger.AndroidUtilities
import java.io.File
import java.io.FileOutputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Background downloader for Google Fonts catalog using OkHttp.
 * Supports fallback URLs, progress reporting, SFNT + Typeface validation, and clear Russian errors.
 */
object GoogleFontsDownloader {

    interface Callback {
        fun onProgress(fontId: String, progressPercent: Int)
        fun onSuccess(fontId: String, family: InstalledFontFamily)
        fun onError(fontId: String, message: String)
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val executor = Executors.newFixedThreadPool(2)
    private val activeProgress = ConcurrentHashMap<String, Int>()

    @JvmStatic
    fun isDownloading(fontId: String): Boolean = activeProgress.containsKey(fontId)

    @JvmStatic
    fun getProgress(fontId: String): Int = activeProgress[fontId] ?: -1

    private fun downloadSingleFile(
        url: String,
        dest: File,
        onFraction: (Float) -> Unit
    ) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "balGram-Pure/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException(BalgramLocale.trFmt("Сервер вернул ошибку HTTP %d", "Server returned HTTP %d", resp.code))
            }
            val body = resp.body ?: throw IllegalStateException(BalgramLocale.tr("Пустой ответ сервера", "Empty server response"))
            val contentLength = body.contentLength()
            var readTotal = 0L
            var lastReported = -1

            body.byteStream().use { input ->
                FileOutputStream(dest).use { output ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        val frac = if (contentLength > 0) {
                            (readTotal.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                        } else {
                            (readTotal / (readTotal + 250_000f)).coerceIn(0f, 0.95f)
                        }
                        val pct = (frac * 100f).toInt()
                        if (pct != lastReported && (pct - lastReported >= 2 || pct >= 99)) {
                            lastReported = pct
                            onFraction(frac)
                        }
                    }
                }
            }
        }
    }

    @JvmStatic
    fun download(context: Context, entry: GoogleFontsCatalog.CatalogFont, callback: Callback) {
        if (activeProgress.putIfAbsent(entry.id, 0) != null) return
        val appContext = context.applicationContext

        executor.execute {
            val tasks = ArrayList<Pair<FontWeight, String>>()
            tasks.add(FontWeight.REGULAR to entry.regularUrl)
            entry.boldUrl?.let { tasks.add(FontWeight.BOLD to it) }
            entry.italicUrl?.let { tasks.add(FontWeight.ITALIC to it) }

            val targetDir = File(PureFontManager.getFontsRootDir(appContext), entry.id)
            val tempDir = File(PureFontManager.getFontsRootDir(appContext), ".dl_${entry.id}_${System.currentTimeMillis()}")
            tempDir.mkdirs()

            try {
                val downloaded = LinkedHashMap<FontWeight, File>()
                var actualIsVariable = entry.isVariable
                val totalFiles = tasks.size

                for ((index, pair) in tasks.withIndex()) {
                    val (weight, url) = pair
                    val fileName = if (entry.isVariable) "${weight.fileStem}_var.ttf" else "${weight.fileStem}.ttf"
                    val tmpFile = File(tempDir, fileName)

                    val reportProgress: (Float) -> Unit = { frac ->
                        val overall = (((index + frac) / totalFiles.toFloat()) * 100f).toInt().coerceIn(0, 99)
                        activeProgress[entry.id] = overall
                        AndroidUtilities.runOnUIThread {
                            callback.onProgress(entry.id, overall)
                        }
                    }

                    try {
                        downloadSingleFile(url, tmpFile, reportProgress)
                    } catch (primaryError: Throwable) {
                        val fallback = if (weight == FontWeight.REGULAR) entry.fallbackRegularUrl else null
                        if (fallback != null) {
                            tmpFile.delete()
                            actualIsVariable = false
                            val fallbackFile = File(tempDir, "${weight.fileStem}.ttf")
                            downloadSingleFile(fallback, fallbackFile, reportProgress)
                            val err = PureFontManager.validateFontFile(fallbackFile)
                            if (err != null) throw IllegalStateException(err)
                            downloaded[weight] = fallbackFile
                            continue
                        } else if (weight == FontWeight.REGULAR) {
                            throw primaryError
                        } else {
                            tmpFile.delete()
                            continue
                        }
                    }

                    val err = PureFontManager.validateFontFile(tmpFile)
                    if (err != null) {
                        if (weight == FontWeight.REGULAR) {
                            throw IllegalStateException(BalgramLocale.trFmt("Файл не прошёл проверку: %s", "File validation failed: %s", err))
                        }
                        tmpFile.delete()
                        continue
                    }
                    downloaded[weight] = tmpFile
                }

                if (!downloaded.containsKey(FontWeight.REGULAR)) {
                    throw IllegalStateException(BalgramLocale.tr("Основной файл шрифта не загружен", "Primary font file failed to download"))
                }

                if (targetDir.exists()) targetDir.deleteRecursively()
                targetDir.mkdirs()

                val finalVariants = LinkedHashMap<FontWeight, File>()
                for ((weight, tmpFile) in downloaded) {
                    val dest = File(targetDir, tmpFile.name)
                    if (!tmpFile.renameTo(dest)) {
                        tmpFile.copyTo(dest, overwrite = true)
                        tmpFile.delete()
                    }
                    finalVariants[weight] = dest
                }

                PureFontManager.saveMeta(
                    dir = targetDir,
                    displayName = entry.displayName,
                    source = "google",
                    category = entry.category.key,
                    isVariable = actualIsVariable,
                    variants = finalVariants
                )
                PureFontManager.invalidateInstalledCache()
                val installed = PureFontManager.getFamily(entry.id, appContext)
                    ?: throw IllegalStateException(BalgramLocale.tr("Не удалось зарегистрировать шрифт", "Failed to register font"))

                activeProgress.remove(entry.id)
                AndroidUtilities.runOnUIThread {
                    callback.onProgress(entry.id, 100)
                    callback.onSuccess(entry.id, installed)
                }
            } catch (t: Throwable) {
                activeProgress.remove(entry.id)
                val msg = when (t) {
                    is UnknownHostException -> BalgramLocale.tr("Нет подключения к интернету или сервер недоступен", "No internet connection or server unavailable")
                    is SocketTimeoutException -> BalgramLocale.tr("Превышено время ожидания загрузки", "Download timed out")
                    else -> t.message?.takeIf { it.isNotBlank() } ?: BalgramLocale.tr("Не удалось скачать шрифт", "Failed to download font")
                }
                AndroidUtilities.runOnUIThread {
                    callback.onError(entry.id, msg)
                }
            } finally {
                tempDir.deleteRecursively()
            }
        }
    }
}
