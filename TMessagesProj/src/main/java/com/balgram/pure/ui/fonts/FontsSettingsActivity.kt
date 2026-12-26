package com.balgram.pure.ui.fonts

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RadioButton
import org.telegram.ui.Components.RecyclerListView
import java.util.concurrent.Executors

/**
 * Fonts manager screen ("Шрифты"):
 * - Live chat preview card (incoming/outgoing bubbles, bold/italic/link/pangram)
 * - Built-in & System fonts with Aa badge and RadioButton
 * - Custom installed font families + "+ Добавить шрифт" (File picker multi-select / Google Fonts)
 * - Long-press menu on custom fonts (edit weights / share / delete)
 */
class FontsSettingsActivity : BaseFragment() {

    companion object {
        private const val REQ_PICK_FONT_FILES = 7101
        private const val REQ_PICK_VARIANT_FILE = 7102
    }

    private var rootLayout: FrameLayout? = null
    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null
    private var previewCard: FontPreviewCardView? = null

    private var installedFonts: List<InstalledFontFamily> = emptyList()
    private val ioExecutor = Executors.newSingleThreadExecutor()

    private var pendingVariantFamilyId: String? = null
    private var pendingVariantWeight: FontWeight? = null

    private var rowCount = 0
    private var previewRow = -1
    private var appFontsHeaderRow = -1
    private var builtinFontRow = -1
    private var systemFontRow = -1
    private var appFontsShadowRow = -1
    private var customHeaderRow = -1
    private var customStartRow = -1
    private var customEndRow = -1
    private var addFontRow = -1
    private var footerInfoRow = -1

    override fun onFragmentCreate(): Boolean {
        PureFontManager.init(context)
        reloadRows()
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        ioExecutor.shutdownNow()
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
    }

    private fun reloadRows() {
        installedFonts = PureFontManager.listInstalledFamilies(parentActivity)
        rowCount = 0
        previewRow = rowCount++
        appFontsHeaderRow = rowCount++
        builtinFontRow = rowCount++
        systemFontRow = rowCount++
        appFontsShadowRow = rowCount++
        customHeaderRow = rowCount++
        customStartRow = rowCount
        rowCount += installedFonts.size
        customEndRow = rowCount
        addFontRow = rowCount++
        footerInfoRow = rowCount++
    }

    private fun refreshAll() {
        reloadRows()
        actionBar?.setTitle(BalgramLocale.tr("Google Fonts и импорт TTF/OTF", "Google Fonts & TTF/OTF Import"))
        previewCard?.updateColorsAndFont(BalgramConfig.getFontMode(), BalgramConfig.getCustomFontFamily())
        listAdapter?.notifyDataSetChanged()
        rootLayout?.setBackgroundColor(PureUiStyleHelper.getScreenBackgroundColor())
        PureUiStyleHelper.applyActionBarStyle(actionBar)
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Google Fonts и импорт TTF/OTF", "Google Fonts & TTF/OTF Import"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })
        PureUiStyleHelper.applyActionBarStyle(actionBar)

        val frame = FrameLayout(context).apply {
            setBackgroundColor(PureUiStyleHelper.getScreenBackgroundColor())
        }
        rootLayout = frame
        fragmentView = frame

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            adapter = listAdapter

            setOnItemClickListener { _, position ->
                when (position) {
                    builtinFontRow -> selectFont(BalgramConfig.FONT_MODE_BUILTIN, "")
                    systemFontRow -> selectFont(BalgramConfig.FONT_MODE_SYSTEM, "")
                    addFontRow -> showAddFontSourceDialog()
                    in customStartRow until customEndRow -> {
                        val family = installedFonts.getOrNull(position - customStartRow) ?: return@setOnItemClickListener
                        selectFont(BalgramConfig.FONT_MODE_CUSTOM, family.id)
                    }
                }
            }

            setOnItemLongClickListener { _, position ->
                if (position in customStartRow until customEndRow) {
                    val family = installedFonts.getOrNull(position - customStartRow) ?: return@setOnItemLongClickListener false
                    showFontOptionsDialog(family)
                    return@setOnItemLongClickListener true
                }
                false
            }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(frame) { _, insets ->
            val bottom = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.navigationBars() or androidx.core.view.WindowInsetsCompat.Type.ime()
            ).bottom
            listView?.setPadding(0, 0, 0, bottom + AndroidUtilities.dp(20f))
            insets
        }
        return frame
    }

    private fun selectFont(mode: String, familyId: String) {
        PureFontManager.applyFontSelection(mode, familyId, parentActivity)
        previewCard?.updateColorsAndFont(mode, familyId)
        listAdapter?.notifyItemChanged(previewRow)
        listAdapter?.notifyDataSetChanged()
        val label = when (mode) {
            BalgramConfig.FONT_MODE_SYSTEM -> BalgramLocale.tr("Системный", "System")
            BalgramConfig.FONT_MODE_CUSTOM -> PureFontManager.getFamily(familyId, parentActivity)?.displayName ?: BalgramLocale.tr("Свой", "Custom")
            else -> BalgramLocale.tr("Встроенный", "Built-in")
        }
        parentActivity?.let {
            Toast.makeText(it, BalgramLocale.trFmt("Шрифт «%s» применён", "Font “%s” applied", label), Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAddFontSourceDialog() {
        val activity = parentActivity ?: return
        val items = arrayOf(
            BalgramLocale.tr("Из файла (TTF / OTF)", "From file (TTF / OTF)"),
            "Google Fonts"
        )
        AlertDialog.Builder(activity).apply {
            setTitle(BalgramLocale.tr("Добавить шрифт", "Add Font"))
            setItems(items) { _, which ->
                when (which) {
                    0 -> launchFontFilePicker(multiSelect = true, requestCode = REQ_PICK_FONT_FILES)
                    1 -> presentFragment(GoogleFontsActivity())
                }
            }
            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        }.show()
    }

    private fun launchFontFilePicker(multiSelect: Boolean, requestCode: Int) {
        val activity = parentActivity ?: return
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                    "font/ttf",
                    "font/otf",
                    "font/*",
                    "application/x-font-ttf",
                    "application/x-font-opentype",
                    "application/font-sfnt",
                    "application/octet-stream"
                ))
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiSelect)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivityForResult(intent, requestCode)
        } catch (t: Throwable) {
            Toast.makeText(activity, BalgramLocale.tr("Не удалось открыть выбор файлов", "Failed to open file picker"), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data == null) return
        val activity = parentActivity ?: return

        if (requestCode == REQ_PICK_FONT_FILES) {
            val uris = extractUris(data)
            if (uris.isEmpty()) return
            val defaultName = PureFontManager.inferFamilyNameFromFileName(
                PureFontManager.queryDisplayName(activity, uris.first())
            )
            promptFamilyNameAndImport(uris, defaultName)
        } else if (requestCode == REQ_PICK_VARIANT_FILE) {
            val uri = data.data ?: return
            val famId = pendingVariantFamilyId ?: return
            val weight = pendingVariantWeight ?: return
            pendingVariantFamilyId = null
            pendingVariantWeight = null

            ioExecutor.execute {
                val res = PureFontManager.addOrReplaceVariant(activity, famId, uri, weight)
                AndroidUtilities.runOnUIThread {
                    if (parentActivity == null) return@runOnUIThread
                    res.onSuccess { updated ->
                        refreshAll()
                        Toast.makeText(
                            activity,
                            BalgramLocale.trFmt("Начертание «%s» обновлено (%s)", "Weight “%s” updated (%s)", weight.title, updated.displayName),
                            Toast.LENGTH_SHORT
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(activity, err.message ?: BalgramLocale.tr("Ошибка загрузки файла", "Failed to load file"), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun extractUris(data: Intent): List<Uri> {
        val result = ArrayList<Uri>()
        val clip: ClipData? = data.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { result.add(it) }
            }
        } else {
            data.data?.let { result.add(it) }
        }
        return result
    }

    private fun promptFamilyNameAndImport(uris: List<Uri>, defaultName: String) {
        val activity = parentActivity ?: return
        val input = EditText(activity).apply {
            setText(defaultName)
            setSelection(text.length)
            hint = BalgramLocale.tr("Название семейства", "Family name")
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        val wrap = FrameLayout(activity).apply {
            val pad = AndroidUtilities.dp(22f)
            setPadding(pad, AndroidUtilities.dp(8f), pad, AndroidUtilities.dp(4f))
            addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        }
        AlertDialog.Builder(activity).apply {
            setTitle(BalgramLocale.trFmt("Импорт (%d файл.)", "Import (%d file(s))", uris.size))
            setMessage(
                BalgramLocale.tr(
                    "Введите название семейства шрифта. Начертания (Regular, Medium, Bold, Italic) определятся автоматически по именам файлов.",
                    "Enter the font family name. Weights (Regular, Medium, Bold, Italic) are detected automatically from file names."
                )
            )
            setView(wrap)
            setPositiveButton(BalgramLocale.tr("Импортировать", "Import")) { _, _ ->
                val name = input.text.toString().trim().ifEmpty { defaultName }
                importUrisInBackground(uris, name)
            }
            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        }.show()
    }

    private fun importUrisInBackground(uris: List<Uri>, familyName: String) {
        val activity = parentActivity ?: return
        val progress = AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER)
        progress.setCanCancel(false)
        progress.show()

        ioExecutor.execute {
            val res = PureFontManager.importFontUris(activity, uris, familyName)
            AndroidUtilities.runOnUIThread {
                try {
                    progress.dismiss()
                } catch (_: Throwable) {
                }
                if (parentActivity == null) return@runOnUIThread
                if (res.family != null) {
                    selectFont(BalgramConfig.FONT_MODE_CUSTOM, res.family.id)
                    refreshAll()
                    val msg = if (res.skippedErrors.isEmpty()) {
                        BalgramLocale.trFmt("Установлен «%s» (%d начерт.)", "Installed “%s” (%d weight(s))", res.family.displayName, res.importedCount)
                    } else {
                        BalgramLocale.trFmt(
                            "Установлен «%s» (%d), пропущено: %d",
                            "Installed “%s” (%d), skipped: %d",
                            res.family.displayName,
                            res.importedCount,
                            res.skippedErrors.size
                        )
                    }
                    Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                } else {
                    val details = res.skippedErrors.joinToString("\n").ifEmpty { BalgramLocale.tr("Некорректные файлы шрифта", "Invalid font files") }
                    AlertDialog.Builder(activity).apply {
                        setTitle(BalgramLocale.tr("Не удалось импортировать", "Import failed"))
                        setMessage(details)
                        setPositiveButton(BalgramLocale.tr("ОК", "OK"), null)
                    }.show()
                }
            }
        }
    }

    private fun showFontOptionsDialog(family: InstalledFontFamily) {
        val activity = parentActivity ?: return
        val options = arrayOf(
            BalgramLocale.tr("Изменить начертания", "Edit weights"),
            BalgramLocale.tr("Поделиться", "Share"),
            BalgramLocale.tr("Удалить", "Delete")
        )
        val icons = intArrayOf(
            R.drawable.msg_edit,
            R.drawable.msg_share,
            R.drawable.msg_delete
        )
        AlertDialog.Builder(activity).apply {
            setTitle(family.displayName)
            setItems(options, icons) { _, which ->
                when (which) {
                    0 -> showEditVariantsDialog(family)
                    1 -> {
                        if (!PureFontManager.shareFamily(activity, family.id)) {
                            Toast.makeText(activity, BalgramLocale.tr("Не удалось поделиться файлом шрифта", "Failed to share font file"), Toast.LENGTH_SHORT).show()
                        }
                    }
                    2 -> confirmDeleteFamily(family)
                }
            }
            setNegativeButton(BalgramLocale.tr("Закрыть", "Close"), null)
        }.show()
    }

    private fun showEditVariantsDialog(family: InstalledFontFamily) {
        val activity = parentActivity ?: return
        val weights = FontWeight.values()
        val labels = Array(weights.size + 1) { idx ->
            if (idx < weights.size) {
                val w = weights[idx]
                val file = family.variants[w]
                if (file != null) BalgramLocale.trFmt("%s — установлено", "%s — installed", w.title)
                else BalgramLocale.trFmt("%s — добавить", "%s — add", w.title)
            } else {
                BalgramLocale.tr("Переименовать семейство…", "Rename family…")
            }
        }
        AlertDialog.Builder(activity).apply {
            setTitle(BalgramLocale.trFmt("Начертания: %s", "Weights: %s", family.displayName))
            setItems(labels) { _, which ->
                if (which < weights.size) {
                    val w = weights[which]
                    val exists = family.variants.containsKey(w)
                    if (exists && family.variants.size > 1) {
                        AlertDialog.Builder(activity).apply {
                            setTitle(w.title)
                            setItems(arrayOf(BalgramLocale.tr("Заменить файл", "Replace file"), BalgramLocale.tr("Удалить начертание", "Remove weight"))) { _, action ->
                                if (action == 0) {
                                    pendingVariantFamilyId = family.id
                                    pendingVariantWeight = w
                                    launchFontFilePicker(multiSelect = false, requestCode = REQ_PICK_VARIANT_FILE)
                                } else {
                                    PureFontManager.removeVariant(activity, family.id, w)
                                    refreshAll()
                                }
                            }
                            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                        }.show()
                    } else {
                        pendingVariantFamilyId = family.id
                        pendingVariantWeight = w
                        launchFontFilePicker(multiSelect = false, requestCode = REQ_PICK_VARIANT_FILE)
                    }
                } else {
                    showRenameFamilyDialog(family)
                }
            }
            setNegativeButton(BalgramLocale.tr("Готово", "Done"), null)
        }.show()
    }

    private fun showRenameFamilyDialog(family: InstalledFontFamily) {
        val activity = parentActivity ?: return
        val input = EditText(activity).apply {
            setText(family.displayName)
            setSelection(text.length)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        val wrap = FrameLayout(activity).apply {
            val pad = AndroidUtilities.dp(22f)
            setPadding(pad, AndroidUtilities.dp(8f), pad, AndroidUtilities.dp(4f))
            addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        }
        AlertDialog.Builder(activity).apply {
            setTitle(BalgramLocale.tr("Переименовать шрифт", "Rename Font"))
            setView(wrap)
            setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                if (PureFontManager.renameFamily(activity, family.id, input.text.toString())) {
                    refreshAll()
                }
            }
            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        }.show()
    }

    private fun confirmDeleteFamily(family: InstalledFontFamily) {
        val activity = parentActivity ?: return
        AlertDialog.Builder(activity).apply {
            setTitle(BalgramLocale.tr("Удалить шрифт?", "Delete font?"))
            setMessage(BalgramLocale.trFmt("Семейство «%s» будет удалено с устройства.", "The family “%s” will be deleted from this device.", family.displayName))
            setPositiveButton(BalgramLocale.tr("Удалить", "Delete")) { _, _ ->
                PureFontManager.deleteFamily(activity, family.id)
                refreshAll()
                Toast.makeText(activity, BalgramLocale.trFmt("Шрифт «%s» удалён", "Font “%s” deleted", family.displayName), Toast.LENGTH_SHORT).show()
            }
            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        }.show()
    }

    private class FontOptionCell(context: Context) : FrameLayout(context) {
        private val badgeView: TextView
        private val titleView: TextView
        private val subtitleView: TextView
        private val radioButton: RadioButton
        private val dividerView: View

        init {
            val minH = PureUiStyleHelper.adjustSettingsRowHeightDp(64)
            minimumHeight = AndroidUtilities.dp(minH.toFloat())
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))

            badgeView = TextView(context).apply {
                text = "Aa"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
                isClickable = false
                isFocusable = false
            }
            addView(badgeView, LayoutHelper.createFrame(42, 42, Gravity.START or Gravity.CENTER_VERTICAL))

            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                isClickable = false
                isFocusable = false
            }
            titleView = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                isClickable = false
                isFocusable = false
            }
            subtitleView = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                isClickable = false
                isFocusable = false
            }
            textCol.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            textCol.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 2f, 0f, 0f))
            addView(textCol, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), Gravity.CENTER_VERTICAL, 56f, 0f, 40f, 0f))

            radioButton = RadioButton(context).apply {
                setSize(AndroidUtilities.dp(20f))
                isClickable = false
                isFocusable = false
            }
            addView(radioButton, LayoutHelper.createFrame(24, 24f, Gravity.END or Gravity.CENTER_VERTICAL, 0f, 0f, 2f, 0f))

            dividerView = View(context)
            addView(dividerView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 1f, Gravity.BOTTOM, 56f, 0f, 0f, 0f))
        }

        fun bind(
            title: String,
            subtitle: String,
            typeface: Typeface,
            selected: Boolean,
            needDivider: Boolean,
            isTop: Boolean,
            isBottom: Boolean
        ) {
            val accent = PureThemeManager.getEffectiveAccentColor()
            val textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
            val textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2)
            val badgeBg = if (selected) accent else PureThemePalette.withAlpha(accent, 0x1F)
            val badgeText = if (selected) PureThemeManager.getOnAccentColor(accent) else accent

            background = PureUiStyleHelper.createSectionCardBackground(16f, isTop, isBottom)
            badgeView.background = PureDrawableFactory.createRoundedRect(badgeBg, PureUiStyleHelper.getCornerRadiusDp(12f))
            badgeView.setTextColor(badgeText)
            badgeView.typeface = typeface

            titleView.text = title
            titleView.setTextColor(textPrimary)
            titleView.typeface = typeface

            subtitleView.text = subtitle
            subtitleView.setTextColor(textSecondary)

            radioButton.setColor(Theme.getColor(Theme.key_radioBackground), accent)
            radioButton.setChecked(selected, false)
            radioButton.invalidate()

            dividerView.setBackgroundColor(Theme.getColor(Theme.key_divider))
            dividerView.visibility = if (needDivider && !PureUiStyleHelper.isMinimalPill()) View.VISIBLE else View.GONE
        }
    }

    private class AddFontCell(context: Context) : FrameLayout(context) {
        private val iconView: ImageView
        private val textView: TextView

        init {
            val minH = PureUiStyleHelper.adjustSettingsRowHeightDp(52)
            minimumHeight = AndroidUtilities.dp(minH.toFloat())
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))

            iconView = ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setImageResource(R.drawable.msg_add)
            }
            addView(iconView, LayoutHelper.createFrame(24, 24f, Gravity.START or Gravity.CENTER_VERTICAL, 9f, 0f, 0f, 0f))

            textView = TextView(context).apply {
                text = BalgramLocale.tr("+ Добавить шрифт", "+ Add Font")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
            }
            addView(textView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), Gravity.CENTER_VERTICAL, 56f, 0f, 12f, 0f))
        }

        fun bind(isTop: Boolean, isBottom: Boolean) {
            val accent = PureThemeManager.getEffectiveAccentColor()
            background = PureUiStyleHelper.createSectionCardBackground(16f, isTop, isBottom)
            iconView.setColorFilter(accent)
            textView.text = BalgramLocale.tr("+ Добавить шрифт", "+ Add Font")
            textView.setTextColor(accent)
        }
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        private val TYPE_PREVIEW = 0
        private val TYPE_HEADER = 1
        private val TYPE_FONT_OPTION = 2
        private val TYPE_ADD = 3
        private val TYPE_SHADOW = 4
        private val TYPE_INFO = 5

        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            val pos = holder.adapterPosition
            return pos == builtinFontRow || pos == systemFontRow || pos == addFontRow || (pos in customStartRow until customEndRow)
        }

        override fun getItemViewType(position: Int): Int = when {
            position == previewRow -> TYPE_PREVIEW
            position == appFontsHeaderRow || position == customHeaderRow -> TYPE_HEADER
            position == builtinFontRow || position == systemFontRow || (position in customStartRow until customEndRow) -> TYPE_FONT_OPTION
            position == addFontRow -> TYPE_ADD
            position == appFontsShadowRow -> TYPE_SHADOW
            else -> TYPE_INFO
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_PREVIEW -> FontPreviewCardView(context, compact = false).also { previewCard = it }
                TYPE_HEADER -> HeaderCell(context)
                TYPE_FONT_OPTION -> FontOptionCell(context)
                TYPE_ADD -> AddFontCell(context)
                TYPE_SHADOW -> ShadowSectionCell(context, PureUiStyleHelper.adjustShadowHeightDp(10))
                else -> TextInfoPrivacyCell(context).apply {
                    setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(20f))
                }
            }
            view.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val activeMode = BalgramConfig.getFontMode()
            val activeFamilyId = BalgramConfig.getCustomFontFamily()

            when (position) {
                previewRow -> previewCard?.updateColorsAndFont(activeMode, activeFamilyId)
                appFontsHeaderRow -> {
                    val hc = holder.itemView as HeaderCell
                    hc.setText(BalgramLocale.tr("Шрифт приложения", "App Font"))
                    hc.setBackgroundColor(if (PureUiStyleHelper.isMinimalPill()) android.graphics.Color.TRANSPARENT else PureUiStyleHelper.getCardBackgroundColor())
                    hc.textView?.setTextColor(PureThemeManager.getEffectiveAccentColor())
                }
                builtinFontRow -> {
                    val cell = holder.itemView as FontOptionCell
                    cell.bind(
                        title = BalgramLocale.tr("Встроенный", "Built-in"),
                        subtitle = "Roboto",
                        typeface = PureFontManager.getBuiltinTypeface(FontWeight.REGULAR),
                        selected = activeMode == BalgramConfig.FONT_MODE_BUILTIN,
                        needDivider = true,
                        isTop = true,
                        isBottom = false
                    )
                    PureUiStyleHelper.applyCardItemMargins(cell)
                }
                systemFontRow -> {
                    val cell = holder.itemView as FontOptionCell
                    cell.bind(
                        title = BalgramLocale.tr("Системный", "System"),
                        subtitle = BalgramLocale.tr("Шрифт Android", "Android font"),
                        typeface = Typeface.DEFAULT,
                        selected = activeMode == BalgramConfig.FONT_MODE_SYSTEM,
                        needDivider = false,
                        isTop = false,
                        isBottom = true
                    )
                    PureUiStyleHelper.applyCardItemMargins(cell)
                }
                appFontsShadowRow -> {
                    holder.itemView.setBackgroundColor(if (PureUiStyleHelper.isMinimalPill()) android.graphics.Color.TRANSPARENT else Theme.getColor(Theme.key_windowBackgroundGray))
                }
                customHeaderRow -> {
                    val hc = holder.itemView as HeaderCell
                    hc.setText(BalgramLocale.tr("Свои шрифты", "Custom Fonts"))
                    hc.setBackgroundColor(if (PureUiStyleHelper.isMinimalPill()) android.graphics.Color.TRANSPARENT else PureUiStyleHelper.getCardBackgroundColor())
                    hc.textView?.setTextColor(PureThemeManager.getEffectiveAccentColor())
                }
                in customStartRow until customEndRow -> {
                    val idx = position - customStartRow
                    val family = installedFonts[idx]
                    val cell = holder.itemView as FontOptionCell
                    val tf = PureFontManager.getTypefaceForFamily(family, FontWeight.REGULAR) ?: Typeface.DEFAULT
                    cell.bind(
                        title = family.displayName,
                        subtitle = family.variantSummary() + if (family.source == "google") " • Google Fonts" else "",
                        typeface = tf,
                        selected = activeMode == BalgramConfig.FONT_MODE_CUSTOM && activeFamilyId == family.id,
                        needDivider = true,
                        isTop = idx == 0,
                        isBottom = false
                    )
                    PureUiStyleHelper.applyCardItemMargins(cell)
                }
                addFontRow -> {
                    val cell = holder.itemView as AddFontCell
                    cell.bind(
                        isTop = installedFonts.isEmpty(),
                        isBottom = true
                    )
                    PureUiStyleHelper.applyCardItemMargins(cell)
                }
                footerInfoRow -> {
                    val info = holder.itemView as TextInfoPrivacyCell
                    info.setText(BalgramLocale.tr("TTF/OTF, мультивыбор начертаний. Долгий тап — правка и удаление.", "TTF/OTF with multi-weight selection. Long-press to edit or delete."))
                    info.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText4))
                }
            }
        }
    }
}
