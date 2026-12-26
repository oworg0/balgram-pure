package com.balgram.pure.ui.fonts

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.NotificationCenter
import org.telegram.ui.ActionBar.Theme
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages installed TTF/OTF font families in context.filesDir/fonts/ with
 * strict validation, in-memory Typeface cache, and zero-overhead built-in passthrough.
 */
object PureFontManager {

    private const val META_FILE = "meta.json"
    private const val FONTS_DIR = "fonts"
    private const val MIN_FONT_SIZE_BYTES = 1024L
    private const val MAX_FONT_SIZE_BYTES = 40L * 1024L * 1024L

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    @Volatile
    private var installedFamiliesCache: List<InstalledFontFamily>? = null

    @Volatile
    private var initialized: Boolean = false

    @Volatile
    private var cachedMode: String = BalgramConfig.FONT_MODE_BUILTIN

    @Volatile
    private var cachedFamilyId: String = ""

    private val lock = Any()

    @JvmStatic
    fun init(context: Context? = null) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            if (!BalgramConfig.isInitialized()) return
            cachedMode = BalgramConfig.getFontMode()
            cachedFamilyId = BalgramConfig.getCustomFontFamily()
            BalgramConfig.addListener { key ->
                if (key == BalgramConfig.KEY_FONT_MODE || key == BalgramConfig.KEY_CUSTOM_FONT_FAMILY) {
                    cachedMode = BalgramConfig.getFontMode()
                    cachedFamilyId = BalgramConfig.getCustomFontFamily()
                    clearTypefaceCache()
                }
            }
            initialized = true
        }
    }

    @JvmStatic
    fun getFontsRootDir(context: Context? = null): File {
        val ctx = context ?: ApplicationLoader.applicationContext
        val dir = File(ctx.filesDir, FONTS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    @JvmStatic
    fun clearTypefaceCache() {
        typefaceCache.clear()
        try {
            AndroidUtilities.clearBalgramTypefaceCache()
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun invalidateInstalledCache() {
        installedFamiliesCache = null
        typefaceCache.clear()
    }

    @JvmStatic
    fun isCustomOrSystemFontActive(): Boolean {
        if (!initialized && BalgramConfig.isInitialized()) init()
        return cachedMode != BalgramConfig.FONT_MODE_BUILTIN
    }

    /**
     * Core hook invoked from AndroidUtilities.getTypeface(assetPath).
     * Returns null in built-in mode so stock Telegram behavior is completely untouched.
     */
    @JvmStatic
    fun resolveTypeface(assetPath: String?): Typeface? {
        if (!initialized) {
            if (!BalgramConfig.isInitialized()) return null
            init()
        }
        val mode = cachedMode
        if (mode == BalgramConfig.FONT_MODE_BUILTIN) return null

        // Keep numeric clock/counter font intact unless custom font explicitly replaces UI text
        if (assetPath != null && assetPath.contains("num.otf")) return null

        val weight = FontWeight.fromAssetPath(assetPath)
        val isMonoAsset = assetPath != null && assetPath.contains("rmono")

        if (mode == BalgramConfig.FONT_MODE_SYSTEM) {
            if (isMonoAsset) {
                return resolveSystemTypeface(FontWeight.REGULAR, mono = true)
            }
            return resolveSystemTypeface(weight, mono = false)
        }

        // Custom font mode
        val familyId = cachedFamilyId
        if (familyId.isEmpty()) return null
        val family = getFamily(familyId) ?: return null
        if (isMonoAsset && family.category != "mono") {
            return null // Keep readable monospace for code blocks if active font is non-mono
        }
        return getTypefaceForFamily(family, weight)
    }

    @JvmStatic
    fun resolveTypefaceForPreview(mode: String, familyId: String, weight: FontWeight): Typeface {
        return when (mode) {
            BalgramConfig.FONT_MODE_SYSTEM -> resolveSystemTypeface(weight, mono = false)
            BalgramConfig.FONT_MODE_CUSTOM -> {
                val family = getFamily(familyId)
                if (family != null) {
                    getTypefaceForFamily(family, weight) ?: getBuiltinTypeface(weight)
                } else {
                    getBuiltinTypeface(weight)
                }
            }
            else -> getBuiltinTypeface(weight)
        }
    }

    @JvmStatic
    fun getBuiltinTypeface(weight: FontWeight): Typeface {
        return when (weight) {
            FontWeight.REGULAR -> Typeface.DEFAULT
            FontWeight.MEDIUM -> loadStockAsset(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM) ?: Typeface.DEFAULT_BOLD
            FontWeight.BOLD -> loadStockAsset(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM) ?: Typeface.DEFAULT_BOLD
            FontWeight.ITALIC -> loadStockAsset("fonts/ritalic.ttf") ?: Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            FontWeight.MEDIUM_ITALIC -> loadStockAsset(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC)
                ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        }
    }

    private fun loadStockAsset(assetPath: String): Typeface? {
        val key = "builtin:$assetPath"
        typefaceCache[key]?.let { return it }
        return try {
            val ctx = ApplicationLoader.applicationContext ?: return null
            val tf = if (Build.VERSION.SDK_INT >= 26) {
                val builder = Typeface.Builder(ctx.assets, assetPath)
                if (assetPath.contains("medium") || assetPath.contains("rbold")) {
                    builder.setWeight(700)
                }
                if (assetPath.contains("italic")) {
                    builder.setItalic(true)
                }
                builder.build()
            } else {
                Typeface.createFromAsset(ctx.assets, assetPath)
            }
            if (tf != null) typefaceCache[key] = tf
            tf
        } catch (_: Throwable) {
            null
        }
    }

    @JvmStatic
    fun resolveSystemTypeface(weight: FontWeight, mono: Boolean = false): Typeface {
        val key = "system:${if (mono) "mono" else "sans"}:${weight.key}"
        typefaceCache[key]?.let { return it }
        val base = if (mono) Typeface.MONOSPACE else Typeface.SANS_SERIF
        val tf = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !mono) {
            Typeface.create(base, weight.cssWeight, weight.isItalic)
        } else {
            val style = when {
                weight.isItalic && weight.cssWeight >= 500 -> Typeface.BOLD_ITALIC
                weight.isItalic -> Typeface.ITALIC
                weight.cssWeight >= 500 -> Typeface.BOLD
                else -> Typeface.NORMAL
            }
            Typeface.create(base, style)
        }
        typefaceCache[key] = tf
        return tf
    }

    @JvmStatic
    fun getTypefaceForFamily(family: InstalledFontFamily, weight: FontWeight): Typeface? {
        val cacheKey = "custom:${family.id}:${weight.key}"
        typefaceCache[cacheKey]?.let { return it }

        val exactFile = family.variants[weight]
        val file = exactFile ?: family.bestFileFor(weight) ?: return null
        if (!file.exists() || !file.isFile) return null

        val isVar = family.isVariable || file.name.contains("_var") || file.name.contains("[")
        val loaded = loadTypefaceSafely(file, weight, isVar) ?: return null

        val result = if (exactFile == null && !isVar) {
            val wantBold = weight == FontWeight.BOLD || weight == FontWeight.MEDIUM || weight == FontWeight.MEDIUM_ITALIC
            val wantItalic = weight == FontWeight.ITALIC || weight == FontWeight.MEDIUM_ITALIC
            val style = when {
                wantBold && wantItalic -> Typeface.BOLD_ITALIC
                wantBold -> Typeface.BOLD
                wantItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            if (style != Typeface.NORMAL) Typeface.create(loaded, style) else loaded
        } else if (weight.isItalic && !file.name.contains("italic") && Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            Typeface.create(loaded, if (weight.cssWeight >= 500) Typeface.BOLD_ITALIC else Typeface.ITALIC)
        } else {
            loaded
        }

        typefaceCache[cacheKey] = result
        return result
    }

    private fun loadTypefaceSafely(file: File, weight: FontWeight, isVariable: Boolean): Typeface? {
        val base = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isVariable) {
                val builder = Typeface.Builder(file)
                builder.setFontVariationSettings("'wght' ${weight.cssWeight}")
                builder.setWeight(weight.cssWeight)
                builder.build() ?: Typeface.createFromFile(file)
            } else {
                Typeface.createFromFile(file)
            }
        } catch (_: Throwable) {
            try {
                Typeface.createFromFile(file)
            } catch (_: Throwable) {
                null
            }
        } ?: return null

        val fileLooksItalic = file.name.contains("italic", ignoreCase = true)
        return if (weight.isItalic && !fileLooksItalic) {
            Typeface.create(base, if (weight.cssWeight >= 500) Typeface.BOLD_ITALIC else Typeface.ITALIC)
        } else {
            base
        }
    }

    @JvmStatic
    fun getActiveFontDisplayName(context: Context? = null): String {
        if (!initialized && BalgramConfig.isInitialized()) init()
        return when (cachedMode) {
            BalgramConfig.FONT_MODE_SYSTEM -> BalgramLocale.tr("Системный", "System")
            BalgramConfig.FONT_MODE_CUSTOM -> {
                getFamily(cachedFamilyId, context)?.displayName ?: BalgramLocale.tr("Встроенный", "Built-in")
            }
            else -> BalgramLocale.tr("Встроенный", "Built-in")
        }
    }

    @JvmStatic
    fun listInstalledFamilies(context: Context? = null): List<InstalledFontFamily> {
        installedFamiliesCache?.let { return it }
        synchronized(lock) {
            installedFamiliesCache?.let { return it }
            val root = getFontsRootDir(context)
            val dirs = root.listFiles { f -> f.isDirectory && !f.name.startsWith(".") } ?: emptyArray()
            val list = ArrayList<InstalledFontFamily>(dirs.size)
            for (dir in dirs) {
                readFamilyFromDir(dir)?.let { list.add(it) }
            }
            list.sortBy { it.displayName.lowercase(Locale.ROOT) }
            installedFamiliesCache = list
            return list
        }
    }

    @JvmStatic
    fun getFamily(familyId: String, context: Context? = null): InstalledFontFamily? {
        if (familyId.isEmpty()) return null
        val cached = listInstalledFamilies(context).firstOrNull { it.id == familyId }
        if (cached != null) return cached
        // Check disk directly in case a family was just installed by another screen/thread
        val dir = File(getFontsRootDir(context), familyId)
        if (dir.exists() && dir.isDirectory) {
            invalidateInstalledCache()
            return listInstalledFamilies(context).firstOrNull { it.id == familyId }
        }
        return null
    }

    @JvmStatic
    fun isFamilyInstalled(familyId: String, context: Context? = null): Boolean {
        return getFamily(familyId, context) != null
    }

    private fun readFamilyFromDir(dir: File): InstalledFontFamily? {
        val metaFile = File(dir, META_FILE)
        var displayName = dir.name
        var source = "local"
        var category = "sans"
        var isVariable = false
        val variants = LinkedHashMap<FontWeight, File>()

        if (metaFile.exists()) {
            try {
                val json = JSONObject(metaFile.readText(Charsets.UTF_8))
                displayName = json.optString("displayName", dir.name).ifBlank { dir.name }
                source = json.optString("source", "local")
                category = json.optString("category", "sans")
                isVariable = json.optBoolean("isVariable", false)
                val vObj = json.optJSONObject("variants")
                if (vObj != null) {
                    val keys = vObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val w = FontWeight.fromKey(k) ?: continue
                        val fileName = vObj.optString(k, "")
                        if (fileName.isNotEmpty()) {
                            val f = File(dir, fileName)
                            if (f.exists() && f.length() >= MIN_FONT_SIZE_BYTES) {
                                variants[w] = f
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        if (variants.isEmpty()) {
            val fontFiles = dir.listFiles { f ->
                f.isFile && (f.name.endsWith(".ttf", true) || f.name.endsWith(".otf", true))
            } ?: return null
            for (f in fontFiles) {
                val w = FontWeight.guessFromFileName(f.name)
                if (!variants.containsKey(w)) {
                    variants[w] = f
                }
            }
        }

        if (variants.isEmpty()) return null
        return InstalledFontFamily(
            id = dir.name,
            displayName = displayName,
            source = source,
            category = category,
            isVariable = isVariable,
            directory = dir,
            variants = variants
        )
    }

    internal fun saveMeta(
        dir: File,
        displayName: String,
        source: String,
        category: String,
        isVariable: Boolean,
        variants: Map<FontWeight, File>
    ) {
        val vObj = JSONObject()
        for ((weight, file) in variants) {
            vObj.put(weight.key, file.name)
        }
        val json = JSONObject().apply {
            put("displayName", displayName)
            put("source", source)
            put("category", category)
            put("isVariable", isVariable)
            put("variants", vObj)
        }
        File(dir, META_FILE).writeText(json.toString(2), Charsets.UTF_8)
    }

    @JvmStatic
    fun sanitizeFamilyId(rawName: String): String {
        val base = rawName.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9а-яё_-]+"), "_")
            .trim('_')
        return if (base.isEmpty()) "font_${System.currentTimeMillis()}" else base.take(48)
    }

    @JvmStatic
    fun validateFontFile(file: File): String? {
        if (!file.exists() || !file.isFile) return BalgramLocale.tr("Файл не найден", "File not found")
        val size = file.length()
        if (size < MIN_FONT_SIZE_BYTES) return BalgramLocale.tr("Файл слишком маленький или пустой", "File is too small or empty")
        if (size > MAX_FONT_SIZE_BYTES) return BalgramLocale.tr("Файл слишком большой (>40 МБ)", "File is too large (>40 MB)")

        // Check SFNT header signature (TTF, OTF, TrueType collection)
        val magicOk = try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(4)
                if (fis.read(header) < 4) return@use false
                val b0 = header[0].toInt() and 0xFF
                val b1 = header[1].toInt() and 0xFF
                val b2 = header[2].toInt() and 0xFF
                val b3 = header[3].toInt() and 0xFF
                val asTag = String(header, Charsets.US_ASCII)
                (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) ||
                    asTag == "OTTO" ||
                    asTag == "true" ||
                    asTag == "typ1" ||
                    asTag == "ttcf"
            }
        } catch (_: Throwable) {
            false
        }
        if (!magicOk) return BalgramLocale.tr("Неподдерживаемый формат (ожидается TTF/OTF)", "Unsupported format (expected TTF/OTF)")

        return try {
            val tf = Typeface.createFromFile(file)
            if (tf == null) BalgramLocale.tr("Android не смог загрузить шрифт", "Android could not load this font") else null
        } catch (t: Throwable) {
            BalgramLocale.trFmt("Повреждённый шрифт: %s", "Corrupted font: %s", t.message ?: BalgramLocale.tr("ошибка чтения", "read error"))
        }
    }

    @JvmStatic
    fun queryDisplayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "font.ttf"
    }

    @JvmStatic
    fun inferFamilyNameFromFileName(fileName: String): String {
        val noExt = fileName.substringBeforeLast('.')
        val cleaned = noExt
            .replace(Regex("\\[.*?]"), "")
            .replace(
                Regex("(?i)[-_\\s]*(regular|medium|semibold|demibold|extrabold|bold|black|heavy|light|thin|italic|oblique|variablefont|wght|wdth|opsz)+"),
                " "
            )
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifEmpty { noExt.ifEmpty { "Custom Font" } }
    }

    data class ImportResult(
        val family: InstalledFontFamily?,
        val importedCount: Int,
        val skippedErrors: List<String>
    )

    @JvmStatic
    fun importFontUris(
        context: Context,
        uris: List<Uri>,
        requestedFamilyName: String? = null
    ): ImportResult {
        if (uris.isEmpty()) return ImportResult(null, 0, listOf(BalgramLocale.tr("Файлы не выбраны", "No files selected")))

        val tempDir = File(getFontsRootDir(context), ".tmp_${System.currentTimeMillis()}").apply { mkdirs() }
        val skipped = ArrayList<String>()
        val validatedEntries = ArrayList<Triple<FontWeight, File, String>>()
        var detectedName: String? = null

        try {
            for (uri in uris) {
                val origName = queryDisplayName(context, uri)
                if (detectedName == null) {
                    detectedName = inferFamilyNameFromFileName(origName)
                }
                val ext = origName.substringAfterLast('.', "ttf").lowercase(Locale.ROOT)
                if (ext != "ttf" && ext != "otf") {
                    skipped.add(BalgramLocale.trFmt("%s: нужен файл .ttf или .otf", "%s: expected a .ttf or .otf file", origName))
                    continue
                }

                val weight = FontWeight.guessFromFileName(origName)
                val tmpFile = File(tempDir, "${weight.fileStem}_${System.nanoTime()}.$ext")
                val copied = try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            val buf = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > MAX_FONT_SIZE_BYTES) {
                                    throw IllegalStateException(BalgramLocale.tr("Файл больше 40 МБ", "File exceeds 40 MB"))
                                }
                                output.write(buf, 0, read)
                            }
                        }
                    } != null
                } catch (t: Throwable) {
                    skipped.add(BalgramLocale.trFmt("%s: %s", "%s: %s", origName, t.message ?: BalgramLocale.tr("ошибка копирования", "copy error")))
                    tmpFile.delete()
                    false
                }
                if (!copied) continue

                val validationErr = validateFontFile(tmpFile)
                if (validationErr != null) {
                    skipped.add("$origName: $validationErr")
                    tmpFile.delete()
                    continue
                }

                validatedEntries.add(Triple(weight, tmpFile, ext))
            }

            if (validatedEntries.isEmpty()) {
                return ImportResult(null, 0, skipped.ifEmpty { listOf(BalgramLocale.tr("Не удалось импортировать ни одного файла", "Failed to import any files")) })
            }

            val displayName = requestedFamilyName?.trim()?.takeIf { it.isNotEmpty() }
                ?: detectedName
                ?: "Custom Font"
            val id = sanitizeFamilyId(displayName)
            val targetDir = File(getFontsRootDir(context), id).apply { mkdirs() }
            val variants = LinkedHashMap<FontWeight, File>()

            for ((weight, tmpFile, ext) in validatedEntries) {
                val dest = File(targetDir, "${weight.fileStem}.$ext")
                if (dest.exists()) dest.delete()
                if (!tmpFile.renameTo(dest)) {
                    tmpFile.copyTo(dest, overwrite = true)
                    tmpFile.delete()
                }
                variants[weight] = dest
            }

            saveMeta(targetDir, displayName, "local", "sans", false, variants)
            invalidateInstalledCache()
            val family = readFamilyFromDir(targetDir)
            return ImportResult(family, validatedEntries.size, skipped)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @JvmStatic
    fun addOrReplaceVariant(
        context: Context,
        familyId: String,
        uri: Uri,
        weight: FontWeight
    ): Result<InstalledFontFamily> {
        val family = getFamily(familyId, context)
            ?: return Result.failure(IllegalArgumentException(BalgramLocale.tr("Шрифт не найден", "Font not found")))
        val origName = queryDisplayName(context, uri)
        val ext = origName.substringAfterLast('.', "ttf").lowercase(Locale.ROOT)
        if (ext != "ttf" && ext != "otf") {
            return Result.failure(IllegalArgumentException(BalgramLocale.tr("Поддерживаются только TTF и OTF", "Only TTF and OTF files are supported")))
        }

        val tmpFile = File(getFontsRootDir(context), ".tmp_var_${System.nanoTime()}.$ext")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
            } ?: return Result.failure(IllegalStateException(BalgramLocale.tr("Не удалось прочитать файл", "Failed to read file")))

            val err = validateFontFile(tmpFile)
            if (err != null) return Result.failure(IllegalStateException(err))

            val dest = File(family.directory, "${weight.fileStem}.$ext")
            val oldFile = family.variants[weight]
            if (oldFile != null && oldFile != dest && oldFile.exists()) oldFile.delete()
            if (dest.exists()) dest.delete()
            if (!tmpFile.renameTo(dest)) {
                tmpFile.copyTo(dest, overwrite = true)
            }

            val updatedVariants = LinkedHashMap(family.variants)
            updatedVariants[weight] = dest
            saveMeta(family.directory, family.displayName, family.source, family.category, family.isVariable, updatedVariants)
            invalidateInstalledCache()
            if (cachedMode == BalgramConfig.FONT_MODE_CUSTOM && cachedFamilyId == familyId) {
                clearTypefaceCache()
                notifyFontChanged(context)
            }
            Result.success(readFamilyFromDir(family.directory)!!)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            if (tmpFile.exists()) tmpFile.delete()
        }
    }

    @JvmStatic
    fun removeVariant(context: Context, familyId: String, weight: FontWeight): Boolean {
        val family = getFamily(familyId, context) ?: return false
        if (family.variants.size <= 1) return false
        val target = family.variants[weight] ?: return false
        target.delete()
        val updated = LinkedHashMap(family.variants)
        updated.remove(weight)
        saveMeta(family.directory, family.displayName, family.source, family.category, family.isVariable, updated)
        invalidateInstalledCache()
        if (cachedMode == BalgramConfig.FONT_MODE_CUSTOM && cachedFamilyId == familyId) {
            clearTypefaceCache()
            notifyFontChanged(context)
        }
        return true
    }

    @JvmStatic
    fun renameFamily(context: Context, familyId: String, newName: String): Boolean {
        val clean = newName.trim()
        if (clean.isEmpty()) return false
        val family = getFamily(familyId, context) ?: return false
        saveMeta(family.directory, clean, family.source, family.category, family.isVariable, family.variants)
        invalidateInstalledCache()
        return true
    }

    @JvmStatic
    fun deleteFamily(context: Context, familyId: String): Boolean {
        val family = getFamily(familyId, context) ?: return false
        val deleted = family.directory.deleteRecursively()
        invalidateInstalledCache()
        if (cachedMode == BalgramConfig.FONT_MODE_CUSTOM && cachedFamilyId == familyId) {
            applyFontSelection(BalgramConfig.FONT_MODE_BUILTIN, "", context)
        }
        return deleted
    }

    @JvmStatic
    fun shareFamily(activity: Activity, familyId: String): Boolean {
        val family = getFamily(familyId, activity) ?: return false
        val files = family.variants.values.filter { it.exists() }.distinct()
        if (files.isEmpty()) return false
        return try {
            val authority = "${activity.packageName}.provider"
            if (files.size == 1) {
                val uri = FileProvider.getUriForFile(activity, authority, files.first())
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, family.displayName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                activity.startActivity(Intent.createChooser(intent, BalgramLocale.tr("Поделиться шрифтом", "Share font")))
            } else {
                val uris = ArrayList<Uri>(files.size)
                for (f in files) {
                    uris.add(FileProvider.getUriForFile(activity, authority, f))
                }
                val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "application/octet-stream"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    putExtra(Intent.EXTRA_SUBJECT, family.displayName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                activity.startActivity(Intent.createChooser(intent, BalgramLocale.tr("Поделиться шрифтом", "Share font")))
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun applyFontSelection(mode: String, familyId: String, context: Context?) {
        val ctx = context ?: ApplicationLoader.applicationContext
        val resolvedFamilyId = if (mode == BalgramConfig.FONT_MODE_CUSTOM) familyId.trim() else ""
        val finalMode = if (mode == BalgramConfig.FONT_MODE_CUSTOM && resolvedFamilyId.isEmpty()) {
            BalgramConfig.FONT_MODE_BUILTIN
        } else {
            mode
        }
        if (ctx != null && !BalgramConfig.isInitialized()) {
            BalgramConfig.init(ctx)
        }
        cachedMode = finalMode
        cachedFamilyId = resolvedFamilyId
        invalidateInstalledCache()
        clearTypefaceCache()
        if (BalgramConfig.isInitialized()) {
            BalgramConfig.setFontMode(finalMode)
            BalgramConfig.setCustomFontFamily(resolvedFamilyId)
        }
        clearTypefaceCache()
        notifyFontChanged(ctx)
    }

    private fun notifyFontChanged(context: Context?) {
        val ctx = context ?: ApplicationLoader.applicationContext ?: return
        AndroidUtilities.runOnUIThread {
            try {
                Theme.reloadAllResources(ctx)
            } catch (_: Throwable) {
            }
            val dark = com.balgram.pure.ui.theme.PureThemeManager.isDarkThemeOverride()
                ?: Theme.isCurrentThemeDark()
            val global = NotificationCenter.getGlobalInstance()
            global.postNotificationName(NotificationCenter.didSetNewTheme, dark, false)
            global.postNotificationName(NotificationCenter.reloadInterface)
        }
    }
}
