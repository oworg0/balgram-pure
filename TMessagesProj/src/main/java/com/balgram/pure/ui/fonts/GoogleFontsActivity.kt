package com.balgram.pure.ui.fonts

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.fonts.GoogleFontsCatalog.CatalogFont
import com.balgram.pure.ui.fonts.GoogleFontsCatalog.Category
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView
import java.util.Locale

/**
 * Curated Cyrillic-ready Google Fonts catalog screen with search, category filter chips,
 * background downloading with progress indicator, and one-tap apply for installed fonts.
 */
class GoogleFontsActivity : BaseFragment() {

    private companion object {
        const val MENU_SEARCH = 1
        const val MENU_FILTER = 2
    }

    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null
    private var chipContainer: LinearLayout? = null
    private var emptyView: TextView? = null
    private var searchItem: ActionBarMenuItem? = null

    private var selectedCategory: Category = Category.ALL
    private var searchQuery: String = ""
    private var filteredEntries: List<CatalogFont> = emptyList()

    override fun onFragmentCreate(): Boolean {
        PureFontManager.init(context)
        applyFilter()
        return super.onFragmentCreate()
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Google Fonts", "Google Fonts"))
        searchItem?.setSearchFieldHint(BalgramLocale.tr("Поиск шрифта…", "Search fonts…"))
        emptyView?.text = BalgramLocale.tr("Ничего не найдено", "Nothing found")
        parentActivity?.let { rebuildChips(it) }
        applyFilter()
        listAdapter?.notifyDataSetChanged()
    }

    private fun applyFilter() {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        filteredEntries = GoogleFontsCatalog.ENTRIES.filter { entry ->
            val installed = PureFontManager.isFamilyInstalled(entry.id, parentActivity)
            val catMatch = when (selectedCategory) {
                Category.ALL -> true
                Category.INSTALLED -> installed
                else -> entry.category == selectedCategory
            }
            val queryMatch = q.isEmpty() ||
                entry.displayName.lowercase(Locale.ROOT).contains(q) ||
                entry.subtitle.lowercase(Locale.ROOT).contains(q) ||
                entry.category.title.lowercase(Locale.ROOT).contains(q)
            catMatch && queryMatch
        }
        emptyView?.visibility = if (filteredEntries.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Google Fonts")

        val menu = actionBar.createMenu()
        searchItem = menu.addItem(MENU_SEARCH, R.drawable.outline_header_search)
            .setIsSearchField(true)
            .setActionBarMenuItemSearchListener(object : ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                override fun onSearchCollapse() {
                    searchQuery = ""
                    applyFilter()
                    listAdapter?.notifyDataSetChanged()
                }

                override fun onTextChanged(editText: EditText) {
                    searchQuery = editText.text?.toString() ?: ""
                    applyFilter()
                    listAdapter?.notifyDataSetChanged()
                }
            })
        searchItem?.setSearchFieldHint(BalgramLocale.tr("Поиск шрифта…", "Search fonts…"))

        menu.addItem(MENU_FILTER, R.drawable.menu_tag_filter)

        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    MENU_FILTER -> showFilterDialog()
                }
            }
        })
        PureUiStyleHelper.applyActionBarStyle(actionBar)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PureUiStyleHelper.getScreenBackgroundColor())
        }
        fragmentView = root

        // Horizontal category filter chips
        val chipScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(8f))
            clipToPadding = false
        }
        chipContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chipScroll.addView(chipContainer)
        root.addView(chipScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        rebuildChips(context)

        val listWrapper = FrameLayout(context)
        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            adapter = listAdapter
            setOnItemClickListener { _, position ->
                val entry = filteredEntries.getOrNull(position) ?: return@setOnItemClickListener
                handleEntryClick(entry)
            }
        }
        listWrapper.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))

        emptyView = TextView(context).apply {
            text = BalgramLocale.tr("Ничего не найдено", "Nothing found")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(Theme.getColor(Theme.key_emptyListPlaceholder))
            gravity = Gravity.CENTER
            visibility = if (filteredEntries.isEmpty()) View.VISIBLE else View.GONE
        }
        listWrapper.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER))

        root.addView(listWrapper, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f))
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bottom = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.navigationBars() or androidx.core.view.WindowInsetsCompat.Type.ime()
            ).bottom
            listView?.setPadding(0, 0, 0, bottom + AndroidUtilities.dp(16f))
            insets
        }
        return root
    }

    private fun rebuildChips(context: Context) {
        val container = chipContainer ?: return
        container.removeAllViews()
        val accent = PureThemeManager.getEffectiveAccentColor()
        val onAccent = PureThemeManager.getOnAccentColor(accent)
        val surface = PureUiStyleHelper.getCardBackgroundColor()
        val textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText)

        for (category in Category.values()) {
            val isSelected = category == selectedCategory
            val chip = TextView(context).apply {
                text = category.title
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                typeface = if (isSelected) AndroidUtilities.bold() else Typeface.DEFAULT
                setTextColor(if (isSelected) onAccent else textSecondary)
                setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(7f), AndroidUtilities.dp(14f), AndroidUtilities.dp(7f))
                background = PureDrawableFactory.createPill(if (isSelected) accent else surface, 18f)
                setOnClickListener {
                    selectedCategory = category
                    rebuildChips(context)
                    applyFilter()
                    listAdapter?.notifyDataSetChanged()
                }
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(8f)
            }
            container.addView(chip, lp)
        }
    }

    private fun showFilterDialog() {
        val activity = parentActivity ?: return
        val cats = Category.values()
        val names = cats.map { it.title }.toTypedArray()
        AlertDialog.Builder(activity).apply {
            setTitle(BalgramLocale.tr("Фильтр шрифтов", "Filter Fonts"))
            setItems(names) { _, which ->
                selectedCategory = cats[which]
                rebuildChips(activity)
                applyFilter()
                listAdapter?.notifyDataSetChanged()
            }
            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        }.show()
    }

    private fun handleEntryClick(entry: CatalogFont) {
        val activity = parentActivity ?: return
        if (GoogleFontsDownloader.isDownloading(entry.id)) return

        val installed = PureFontManager.getFamily(entry.id, activity)
        if (installed != null) {
            PureFontManager.applyFontSelection(BalgramConfig.FONT_MODE_CUSTOM, installed.id, activity)
            listAdapter?.notifyDataSetChanged()
            Toast.makeText(activity, BalgramLocale.trFmt("Шрифт «%s» применён", "Font “%s” applied", installed.displayName), Toast.LENGTH_SHORT).show()
            return
        }

        GoogleFontsDownloader.download(activity, entry, object : GoogleFontsDownloader.Callback {
            override fun onProgress(fontId: String, progressPercent: Int) {
                val idx = filteredEntries.indexOfFirst { it.id == fontId }
                if (idx >= 0) listAdapter?.notifyItemChanged(idx)
            }

            override fun onSuccess(fontId: String, family: InstalledFontFamily) {
                applyFilter()
                listAdapter?.notifyDataSetChanged()
                Toast.makeText(activity, BalgramLocale.trFmt("«%s» установлен. Нажмите, чтобы применить.", "“%s” installed. Tap to apply.", family.displayName), Toast.LENGTH_SHORT).show()
            }

            override fun onError(fontId: String, message: String) {
                listAdapter?.notifyDataSetChanged()
                Toast.makeText(activity, BalgramLocale.trFmt("Ошибка: %s", "Error: %s", message), Toast.LENGTH_LONG).show()
            }
        })
        val idx = filteredEntries.indexOfFirst { it.id == entry.id }
        if (idx >= 0) listAdapter?.notifyItemChanged(idx)
    }

    private class CatalogFontCell(context: Context) : FrameLayout(context) {
        private val previewBox: TextView
        private val titleView: TextView
        private val subtitleView: TextView
        private val badgeView: TextView
        private val downloadIcon: ImageView
        private val progressWrap: LinearLayout
        private val progressBar: ProgressBar
        private val progressText: TextView
        private val dividerView: View

        init {
            val minH = PureUiStyleHelper.adjustSettingsRowHeightDp(72)
            minimumHeight = AndroidUtilities.dp(minH.toFloat())
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))

            previewBox = TextView(context).apply {
                text = "Aa"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19f)
                isClickable = false
                isFocusable = false
            }
            addView(previewBox, LayoutHelper.createFrame(48, 48, Gravity.START or Gravity.CENTER_VERTICAL))

            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                isClickable = false
                isFocusable = false
            }
            titleView = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                typeface = AndroidUtilities.bold()
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            subtitleView = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }
            col.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            col.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 2f, 0f, 0f))

            progressWrap = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                visibility = View.GONE
            }
            progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                isIndeterminate = false
            }
            progressText = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
                typeface = AndroidUtilities.bold()
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
            progressWrap.addView(progressBar, LinearLayout.LayoutParams(0, AndroidUtilities.dp(4f), 1f))
            progressWrap.addView(progressText, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            })
            col.addView(progressWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 6f, 0f, 0f))

            addView(col, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), Gravity.CENTER_VERTICAL, 62f, 0f, 102f, 0f))

            badgeView = TextView(context).apply {
                text = BalgramLocale.tr("Установлен", "Installed")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
                typeface = AndroidUtilities.bold()
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(5f), AndroidUtilities.dp(10f), AndroidUtilities.dp(5f))
            }
            addView(badgeView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END or Gravity.CENTER_VERTICAL))

            downloadIcon = ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setImageResource(R.drawable.msg_download)
            }
            addView(downloadIcon, LayoutHelper.createFrame(24, 24f, Gravity.END or Gravity.CENTER_VERTICAL, 0f, 0f, 8f, 0f))

            dividerView = View(context)
            addView(dividerView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 1f, Gravity.BOTTOM, 62f, 0f, 0f, 0f))
        }

        fun bind(
            entry: CatalogFont,
            installed: InstalledFontFamily?,
            isActive: Boolean,
            progress: Int,
            needDivider: Boolean,
            isTop: Boolean,
            isBottom: Boolean
        ) {
            val accent = PureThemeManager.getEffectiveAccentColor()
            val textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
            val textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2)
            val blueBadge = if (PureThemeManager.isOverrideActive()) accent else 0xFF2481CC.toInt()
            val blueBadgeText = if (PureThemeManager.isOverrideActive()) PureThemeManager.getOnAccentColor(accent) else 0xFFFFFFFF.toInt()

            background = PureUiStyleHelper.createSectionCardBackground(14f, isTop, isBottom)
            val cardTf = if (installed != null) {
                PureFontManager.getTypefaceForFamily(installed, FontWeight.REGULAR) ?: Typeface.DEFAULT
            } else {
                when (entry.category) {
                    Category.SERIF -> Typeface.SERIF
                    Category.MONO -> Typeface.MONOSPACE
                    Category.HANDWRITING -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                    else -> Typeface.SANS_SERIF
                }
            }

            previewBox.background = PureDrawableFactory.createRoundedRect(
                if (isActive) blueBadge else PureThemePalette.withAlpha(blueBadge, 0x1A),
                PureUiStyleHelper.getCornerRadiusDp(12f)
            )
            previewBox.setTextColor(if (isActive) blueBadgeText else blueBadge)
            previewBox.typeface = cardTf

            titleView.text = entry.displayName
            titleView.setTextColor(textPrimary)
            titleView.typeface = if (installed != null) {
                PureFontManager.getTypefaceForFamily(installed, FontWeight.MEDIUM) ?: cardTf
            } else AndroidUtilities.bold()

            subtitleView.text = if (isActive) BalgramLocale.trFmt("Активный • %s", "Active • %s", entry.category.title) else entry.subtitle
            subtitleView.setTextColor(if (isActive) blueBadge else textSecondary)

            when {
                progress >= 0 -> {
                    badgeView.visibility = View.GONE
                    downloadIcon.visibility = View.GONE
                    progressWrap.visibility = View.VISIBLE
                    progressBar.progress = progress.coerceIn(0, 100)
                    progressBar.progressTintList = android.content.res.ColorStateList.valueOf(blueBadge)
                    progressText.text = "$progress%"
                    progressText.setTextColor(blueBadge)
                }
                installed != null -> {
                    progressWrap.visibility = View.GONE
                    downloadIcon.visibility = View.GONE
                    badgeView.visibility = View.VISIBLE
                    badgeView.text = if (isActive) BalgramLocale.tr("Активен", "Active") else BalgramLocale.tr("Установлен", "Installed")
                    badgeView.background = PureDrawableFactory.createPill(
                        if (isActive) blueBadge else PureThemePalette.withAlpha(blueBadge, 0x1E),
                        12f
                    )
                    badgeView.setTextColor(if (isActive) blueBadgeText else blueBadge)
                }
                else -> {
                    progressWrap.visibility = View.GONE
                    badgeView.visibility = View.GONE
                    downloadIcon.visibility = View.VISIBLE
                    downloadIcon.setColorFilter(blueBadge)
                }
            }

            dividerView.setBackgroundColor(Theme.getColor(Theme.key_divider))
            dividerView.visibility = if (needDivider && !PureUiStyleHelper.isMinimalPill()) View.VISIBLE else View.GONE
        }
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = filteredEntries.size

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean = true

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val cell = CatalogFontCell(context)
            cell.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(cell)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val entry = filteredEntries[position]
            val installed = PureFontManager.getFamily(entry.id, parentActivity)
            val isActive = BalgramConfig.getFontMode() == BalgramConfig.FONT_MODE_CUSTOM &&
                BalgramConfig.getCustomFontFamily() == entry.id
            val progress = GoogleFontsDownloader.getProgress(entry.id)
            val cell = holder.itemView as CatalogFontCell
            cell.bind(
                entry = entry,
                installed = installed,
                isActive = isActive,
                progress = progress,
                needDivider = position < filteredEntries.lastIndex,
                isTop = position == 0,
                isBottom = position == filteredEntries.lastIndex
            )
            if (PureUiStyleHelper.isMinimalPill()) {
                val lp = cell.layoutParams as? ViewGroup.MarginLayoutParams
                if (lp != null) {
                    val h = AndroidUtilities.dp(12f)
                    val v = AndroidUtilities.dp(3f)
                    lp.setMargins(h, v, h, v)
                    cell.layoutParams = lp
                }
            }
        }
    }
}
