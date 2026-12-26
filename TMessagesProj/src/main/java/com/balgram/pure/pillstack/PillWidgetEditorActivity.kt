package com.balgram.pure.pillstack

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pill Widget constructor & editor matching the reference design:
 * - Pinned live search-bar preview at the top
 * - Appearance: icon badge selector + Name + 2-row color palette + custom HEX
 * - Data source: No request / Web request (URL, method, body, headers, secrets, interval, live test)
 * - Widget text: template input + quick-insert chips + JSON extractors
 * - Conditions: rule list to override color / icon / text
 * - On tap: action selector (Refresh / Open URL / Copy / Edit)
 */
class PillWidgetEditorActivity(
    private val existingWidgetId: String? = null,
    private val initialDraft: PillWidget? = null
) : BaseFragment() {

    private lateinit var draft: PillWidget
    private var testState: PillRuntimeState? = null
    private var testing = false

    private var previewBadge: PillStackBadgeView? = null
    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var templateEditRef: EditText? = null

    private val isNew: Boolean
        get() = existingWidgetId == null

    override fun onFragmentCreate(): Boolean {
        draft = when {
            existingWidgetId != null -> PillStackManager.getWidgetById(existingWidgetId) ?: PillStackPresets.createEmptyWidget()
            initialDraft != null -> initialDraft
            else -> PillStackPresets.createEmptyWidget()
        }
        testState = PillStackManager.getState(draft)
        return super.onFragmentCreate()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(
            if (isNew) BalgramLocale.tr("Новый виджет", "New widget")
            else BalgramLocale.tr("Изменить виджет", "Edit widget")
        )
        actionBar.setOccupyStatusBar(true)
        PureUiStyleHelper.applyActionBarStyle(actionBar)
        val menu = actionBar.createMenu()
        menu.addItem(1, R.drawable.ic_ab_done)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) {
                    finishFragment()
                } else if (id == 1) {
                    saveAndFinish(context)
                }
            }
        })

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        }

        // Pinned live search bar preview right below ActionBar
        val previewBarWrap = FrameLayout(context).apply {
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(8f))
        }
        val fakeSearchBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val isDark = BalgramSettingsUi.isDark()
            val barBg = if (isDark) 0xFF1E1E21.toInt() else 0xFFEAECEF.toInt()
            background = PureDrawableFactory.createPill(barBg, 21f)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(5f), AndroidUtilities.dp(6f), AndroidUtilities.dp(5f))
            minimumHeight = AndroidUtilities.dp(42f)
        }
        fakeSearchBar.addView(ImageView(context).apply {
            setImageResource(R.drawable.outline_search_1_24)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(BalgramSettingsUi.textSecondary())
        }, LinearLayout.LayoutParams(AndroidUtilities.dp(20f), AndroidUtilities.dp(20f)).apply {
            rightMargin = AndroidUtilities.dp(10f)
        })
        fakeSearchBar.addView(TextView(context).apply {
            text = BalgramLocale.tr("Поиск чатов", "Search chats")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val pillPreview = PillStackBadgeView(context, this, null, isPreview = true)
        previewBadge = pillPreview
        fakeSearchBar.addView(pillPreview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        previewBarWrap.addView(fakeSearchBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        root.addView(previewBarWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, null, bottomExtraDp = 36)
        rootScroll = scroll
        contentLayout = content
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        fragmentView = root

        rebuildUi(context)
        updateLivePreview()
        return root
    }

    private fun updateLivePreview() {
        val state = if (draft.sourceType == PillSourceType.NONE) {
            PillStackManager.getState(draft)
        } else {
            val base = testState ?: PillRuntimeState(text = "—")
            val rendered = if (base.updatedAtMs > 0L) {
                var out = draft.template.ifBlank { "—" }
                out = out.replace("{status_code}", if (base.statusCode > 0) base.statusCode.toString() else "—")
                    .replace("{latency}", if (base.latencyMs > 0L) base.latencyMs.toString() else "—")
                    .replace("{updated}", SimpleDateFormat("HH:mm", Locale.US).format(Date(base.updatedAtMs)))
                    .replace("{response}", base.rawBody.trim().take(24))
                base.values.forEach { (k, v) -> out = out.replace("{$k}", v) }
                out.replace(Regex("\\{[^}]+\\}"), "—").ifBlank { "—" }
            } else "—"
            base.copy(text = rendered, colorArgb = draft.colorArgb, iconKey = draft.iconKey)
        }
        previewBadge?.updatePreview(draft, state)
    }

    private fun saveAndFinish(context: Context) {
        val trimmedName = draft.name.trim().ifEmpty { BalgramLocale.tr("Виджет", "Widget") }
        val toSave = draft.copy(
            name = trimmedName,
            nameEn = if (isNew && draft.nameEn.isBlank()) trimmedName else draft.nameEn
        )
        PillStackManager.upsertWidget(toSave)
        Toast.makeText(
            context,
            BalgramLocale.tr("Виджет сохранён", "Widget saved"),
            Toast.LENGTH_SHORT
        ).show()
        finishFragment()
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // 1. Внешний вид
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Внешний вид", "Appearance"), topDp = 12f))
        val appearCard = BalgramSettingsUi.createCard(context)

        val nameRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
        }
        val iconBtn = PillStackIcons.createBadgeView(
            context = context,
            iconKey = draft.iconKey,
            colorArgb = draft.colorArgb,
            sizeDp = 38f,
            radiusDp = 12f
        ).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { showIconPickerDialog(context) }
        }
        nameRow.addView(iconBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(38f), AndroidUtilities.dp(38f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })
        val nameInput = EditText(context).apply {
            setText(draft.name)
            hint = BalgramLocale.tr("Название", "Name")
            setSingleLine(true)
            background = null
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
            setTextColor(textPrimary)
            setHintTextColor(BalgramSettingsUi.textHint())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    draft = draft.copy(name = s?.toString().orEmpty(), nameEn = "")
                }
            })
        }
        nameRow.addView(nameInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        appearCard.addView(nameRow)
        appearCard.addView(BalgramSettingsUi.createDivider(context, 14f))

        // 2-row color palette grid matching screenshot 3 (17 swatches + rainbow HEX button)
        val paletteWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }
        val swatches = PillStackIcons.SWATCH_COLORS
        val row1 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val row2 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0 until 9) {
            val c1 = swatches[i]
            row1.addView(createColorCircle(context, c1, draft.colorArgb == c1, isRainbow = false) {
                draft = draft.copy(colorArgb = c1)
                rebuildUi(context)
                updateLivePreview()
            }, LinearLayout.LayoutParams(0, AndroidUtilities.dp(34f), 1f).apply {
                bottomMargin = AndroidUtilities.dp(8f)
            })
        }
        for (i in 9 until 17) {
            val c2 = swatches[i]
            row2.addView(createColorCircle(context, c2, draft.colorArgb == c2, isRainbow = false) {
                draft = draft.copy(colorArgb = c2)
                rebuildUi(context)
                updateLivePreview()
            }, LinearLayout.LayoutParams(0, AndroidUtilities.dp(34f), 1f))
        }
        row2.addView(createColorCircle(context, 0, false, isRainbow = true) {
            showHexColorDialog(context)
        }, LinearLayout.LayoutParams(0, AndroidUtilities.dp(34f), 1f))
        paletteWrap.addView(row1)
        paletteWrap.addView(row2)
        appearCard.addView(paletteWrap)
        BalgramSettingsUi.addCardWithEdges(container, appearCard)
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Название видно только в настройках. В поиске виджет показывает текст из раздела ниже.",
                    "Name is shown only in settings. In the search bar, the widget displays text from the section below."
                )
            )
        )

        // 2. Источник данных
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Источник данных", "Data source")))
        val srcCard = BalgramSettingsUi.createCard(context)
        srcCard.addView(
            BalgramSettingsUi.createRadioRow(
                context = context,
                title = BalgramLocale.tr("Без запроса", "No request"),
                selected = draft.sourceType == PillSourceType.NONE,
                accent = accent,
                showDivider = true
            ) {
                if (draft.sourceType != PillSourceType.NONE) {
                    draft = draft.copy(sourceType = PillSourceType.NONE)
                    rebuildUi(context)
                    updateLivePreview()
                }
            }
        )
        srcCard.addView(
            BalgramSettingsUi.createRadioRow(
                context = context,
                title = BalgramLocale.tr("Веб-запрос", "Web request"),
                selected = draft.sourceType == PillSourceType.HTTP,
                accent = accent,
                showDivider = draft.sourceType == PillSourceType.HTTP || draft.presetKind == PillPresetKind.COUNTDOWN
            ) {
                if (draft.sourceType != PillSourceType.HTTP) {
                    draft = draft.copy(sourceType = PillSourceType.HTTP)
                    rebuildUi(context)
                    updateLivePreview()
                }
            }
        )

        if (draft.sourceType == PillSourceType.NONE && draft.presetKind == PillPresetKind.COUNTDOWN) {
            val targetStr = SimpleDateFormat("dd.MM.yyyy", BalgramLocale.activeLocale())
                .format(Date(if (draft.countdownTargetMs > 0L) draft.countdownTargetMs else System.currentTimeMillis() + 86400_000L))
            srcCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Целевая дата", "Target date"),
                    value = targetStr,
                    valueColor = accent,
                    showDivider = false
                ) { showDatePicker(context) }
            )
        } else if (draft.sourceType == PillSourceType.HTTP) {
            val urlWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
            }
            val urlInput = EditText(context).apply {
                setText(draft.url)
                hint = "https://"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                setSingleLine(true)
                typeface = Typeface.MONOSPACE
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                background = null
                setTextColor(textPrimary)
                setHintTextColor(BalgramSettingsUi.textHint())
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        draft = draft.copy(url = s?.toString().orEmpty())
                    }
                })
            }
            urlWrap.addView(urlInput)
            srcCard.addView(urlWrap)
            srcCard.addView(BalgramSettingsUi.createDivider(context, 16f))

            srcCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Метод", "Method"),
                    value = draft.method.key,
                    valueColor = accent,
                    showDivider = true
                ) {
                    val methods = arrayOf("GET", "POST")
                    val cur = if (draft.method == PillHttpMethod.POST) 1 else 0
                    BalgramSettingsUi.showSingleChoiceDialog(
                        context,
                        BalgramLocale.tr("Метод запроса", "HTTP method"),
                        methods,
                        cur
                    ) { which ->
                        draft = draft.copy(method = if (which == 1) PillHttpMethod.POST else PillHttpMethod.GET)
                        rebuildUi(context)
                    }
                }
            )
            if (draft.method == PillHttpMethod.POST) {
                srcCard.addView(
                    BalgramSettingsUi.createNavRow(
                        context = context,
                        title = BalgramLocale.tr("Тело запроса", "Request body"),
                        value = if (draft.body.isBlank()) BalgramLocale.tr("Нет", "None") else "${draft.body.length} B",
                        valueColor = accent,
                        showDivider = true
                    ) { showTextPromptDialog(context, BalgramLocale.tr("Тело POST (JSON)", "POST body (JSON)"), draft.body) {
                        draft = draft.copy(body = it)
                        rebuildUi(context)
                    } }
                )
            }
            srcCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Заголовки", "Headers"),
                    value = if (draft.headers.isEmpty()) BalgramLocale.tr("Нет", "None") else "${draft.headers.size}",
                    valueColor = accent,
                    showDivider = true
                ) { showKeyValueDialog(context, BalgramLocale.tr("Заголовки (Key: Value)", "Headers (Key: Value)"), draft.headers) {
                    draft = draft.copy(headers = it)
                    rebuildUi(context)
                } }
            )
            srcCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Секреты", "Secrets"),
                    value = if (draft.secrets.isEmpty()) BalgramLocale.tr("Нет", "None") else "${draft.secrets.size}",
                    valueColor = accent,
                    showDivider = true
                ) { showKeyValueDialog(context, BalgramLocale.tr("Секреты (name: value)", "Secrets (name: value)"), draft.secrets) {
                    draft = draft.copy(secrets = it)
                    rebuildUi(context)
                } }
            )
            srcCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Интервал обновления", "Refresh interval"),
                    value = formatInterval(draft.refreshIntervalSec),
                    valueColor = accent,
                    showDivider = true
                ) { showIntervalDialog(context) }
            )
            val testSub = testState?.let {
                when {
                    testing -> BalgramLocale.tr("Выполняется запрос…", "Running request…")
                    it.error.isNotEmpty() -> "${it.error} · ${it.latencyMs}ms"
                    it.updatedAtMs > 0L -> "HTTP ${it.statusCode} · ${it.latencyMs}ms → ${it.text}"
                    else -> null
                }
            }
            srcCard.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = BalgramLocale.tr("Выполнить запрос", "Run request"),
                    subtitle = testSub,
                    titleColor = accent,
                    showDivider = false
                ) { runTestRequest(context) }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, srcCard)
        if (draft.sourceType == PillSourceType.HTTP) {
            container.addView(
                BalgramSettingsUi.createHintText(
                    context,
                    BalgramLocale.tr(
                        "В адресе, заголовках и теле можно использовать {lang}, {currency}, {lat}, {lon} и {secret.имя}. По HTTP без шифрования секреты отправляются только на локальные адреса.",
                        "You can use {lang}, {currency}, {lat}, {lon}, and {secret.name} in the URL, headers, and body. Over plain HTTP, secrets are sent only to local hosts."
                    )
                )
            )
        }

        // 3. Текст виджета
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Текст виджета", "Widget text")))
        val tplCard = BalgramSettingsUi.createCard(context)
        val tplWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
        }
        val tplEdit = EditText(context).apply {
            setText(draft.template)
            hint = BalgramLocale.tr("Текст и {значения}", "Text and {values}")
            setSingleLine(true)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            background = null
            setTextColor(textPrimary)
            setHintTextColor(BalgramSettingsUi.textHint())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    draft = draft.copy(template = s?.toString().orEmpty())
                    updateLivePreview()
                }
            })
        }
        templateEditRef = tplEdit
        tplWrap.addView(tplEdit)

        // Quick-insert chips matching reference screenshot 2
        val chipsRow1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, AndroidUtilities.dp(10f), 0, AndroidUtilities.dp(6f))
        }
        chipsRow1.addView(makeTokenChip(context, BalgramLocale.tr("+ Код ответа", "+ Status code"), "{status_code}"))
        chipsRow1.addView(makeTokenChip(context, BalgramLocale.tr("+ Задержка", "+ Latency"), "{latency}"))
        tplWrap.addView(chipsRow1)

        val chipsRow2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, AndroidUtilities.dp(4f))
        }
        chipsRow2.addView(makeTokenChip(context, BalgramLocale.tr("+ Время обновления", "+ Updated"), "{updated}"))
        chipsRow2.addView(makeTokenChip(context, BalgramLocale.tr("+ Текст ответа", "+ Response"), "{response}"))
        tplWrap.addView(chipsRow2)
        tplCard.addView(tplWrap)

        draft.extractors.forEachIndexed { idx, ext ->
            tplCard.addView(BalgramSettingsUi.createDivider(context, 16f))
            tplCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "{${ext.name}}",
                    subtitle = "${ext.jsonPath} · ${ext.format.key}",
                    showDivider = false
                ) { showExtractorDialog(context, idx, ext) }
            )
        }
        tplCard.addView(BalgramSettingsUi.createDivider(context, 16f))
        tplCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("+ Добавить значение из ответа", "+ Add value from response"),
                titleColor = accent,
                showDivider = false
            ) { showExtractorDialog(context, -1, null) }
        )
        BalgramSettingsUi.addCardWithEdges(container, tplCard)
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Значения в фигурных скобках обновляются вместе с виджетом. Нажмите на значение выше, чтобы изменить формат.",
                    "Values in curly braces update with the widget. Tap a value above to change its format."
                )
            )
        )

        // 4. Условия
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Условия", "Conditions")))
        val condCard = BalgramSettingsUi.createCard(context)
        draft.conditions.forEachIndexed { idx, cond ->
            condCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "${cond.field} ${cond.op.symbol} ${cond.value}",
                    subtitle = buildString {
                        if (cond.colorArgb != 0) append(String.format("#%06X", 0xFFFFFF and cond.colorArgb))
                        if (cond.overrideText.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append("“${cond.overrideText}”")
                        }
                    }.ifBlank { BalgramLocale.tr("Без изменений", "No override") },
                    showDivider = true
                ) { showConditionDialog(context, idx, cond) }
            )
        }
        condCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("+ Добавить условие", "+ Add condition"),
                titleColor = accent,
                showDivider = false
            ) { showConditionDialog(context, -1, null) }
        )
        BalgramSettingsUi.addCardWithEdges(container, condCard)
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Первое сработавшее условие меняет цвет, иконку или текст. Например, красный виджет при падении курса.",
                    "The first matching condition overrides color, icon, or text. For example, turn red when a price drops."
                )
            )
        )

        // 5. При нажатии
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("При нажатии", "On tap")))
        val tapCard = BalgramSettingsUi.createCard(context)
        tapCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Действие", "Action"),
                value = tapActionLabel(draft.tapAction),
                valueColor = accent,
                showDivider = draft.tapAction == PillTapAction.OPEN_URL
            ) {
                val actions = PillTapAction.values()
                val labels = actions.map { tapActionLabel(it) }.toTypedArray()
                val cur = actions.indexOf(draft.tapAction).coerceAtLeast(0)
                BalgramSettingsUi.showSingleChoiceDialog(
                    context,
                    BalgramLocale.tr("Действие по нажатию", "Tap action"),
                    labels,
                    cur
                ) { which ->
                    draft = draft.copy(tapAction = actions[which])
                    rebuildUi(context)
                }
            }
        )
        if (draft.tapAction == PillTapAction.OPEN_URL) {
            tapCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Ссылка при нажатии", "Tap URL"),
                    value = draft.actionUrl.ifBlank { BalgramLocale.tr("Как запрос", "Same as URL") },
                    valueColor = textSecondary,
                    showDivider = false
                ) {
                    showTextPromptDialog(context, "URL", draft.actionUrl) {
                        draft = draft.copy(actionUrl = it.trim())
                        rebuildUi(context)
                    }
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, tapCard)
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Удержание виджета всегда открывает меню: обновить, скопировать, изменить.",
                    "Long-pressing the widget always opens the menu: refresh, copy, edit."
                ),
                bottomDp = 12f
            )
        )
    }

    private fun makeTokenChip(context: Context, label: String, token: String): TextView {
        val isDark = BalgramSettingsUi.isDark()
        val accent = BalgramSettingsUi.accentColor()
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            typeface = AndroidUtilities.bold()
            setTextColor(accent)
            background = PureDrawableFactory.createPill(
                PureThemePalette.withAlpha(accent, if (isDark) 0x26 else 0x16),
                14f
            )
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(6f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val ed = templateEditRef ?: return@setOnClickListener
                val pos = ed.selectionStart.coerceAtLeast(0)
                ed.text.insert(pos, token)
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(8f)
            }
        }
    }

    private fun createColorCircle(
        context: Context,
        colorArgb: Int,
        selected: Boolean,
        isRainbow: Boolean,
        onClick: () -> Unit
    ): FrameLayout {
        val wrap = FrameLayout(context).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val dot = View(context).apply {
            val size = AndroidUtilities.dp(26f)
            layoutParams = FrameLayout.LayoutParams(size, size, Gravity.CENTER)
            background = when {
                isRainbow -> android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    intArrayOf(0xFFFF4D6D.toInt(), 0xFFFFBE0B.toInt(), 0xFF06D6A0.toInt(), 0xFF3A86FF.toInt(), 0xFF8338EC.toInt())
                ).apply { shape = android.graphics.drawable.GradientDrawable.OVAL }
                colorArgb == 0 -> PureDrawableFactory.createCircleWithStroke(
                    if (BalgramSettingsUi.isDark()) 0xFF27272A.toInt() else 0xFFD4D4D8.toInt(),
                    if (selected) BalgramSettingsUi.textPrimary() else PureThemePalette.withAlpha(BalgramSettingsUi.textSecondary(), 0x66),
                    if (selected) 2.5f else 1.2f
                )
                else -> PureDrawableFactory.createCircleWithStroke(
                    colorArgb,
                    if (selected) BalgramSettingsUi.textPrimary() else Color.TRANSPARENT,
                    if (selected) 2.5f else 0f
                )
            }
        }
        wrap.addView(dot)
        return wrap
    }

    private fun runTestRequest(context: Context) {
        if (testing) return
        testing = true
        rebuildUi(context)
        PillStackManager.testWidgetAsync(draft) { state ->
            testing = false
            testState = state
            rebuildUi(context)
            updateLivePreview()
            val msg = if (state.error.isNotEmpty()) {
                "${state.error} (${state.latencyMs}ms)"
            } else {
                "HTTP ${state.statusCode} · ${state.latencyMs}ms → ${state.text}"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showIconPickerDialog(context: Context) {
        val options = PillStackIcons.ALL_ICONS
        val isRu = BalgramLocale.isRussian()
        val labels = options.map { if (isRu) it.labelRu else it.labelEn }.toTypedArray()
        val cur = options.indexOfFirst { it.key == draft.iconKey }.coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Иконка виджета", "Widget icon"),
            labels,
            cur
        ) { which ->
            draft = draft.copy(iconKey = options[which].key)
            rebuildUi(context)
            updateLivePreview()
        }
    }

    private fun showHexColorDialog(context: Context) {
        val input = EditText(context).apply {
            val initHex = if (draft.colorArgb != 0) String.format("#%06X", 0xFFFFFF and draft.colorArgb) else "#10B981"
            setText(initHex)
            setSelection(text.length)
            hint = "#10B981"
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
        }
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Свой цвет (HEX)", "Custom color (HEX)"))
            .setView(input)
            .setPositiveButton(BalgramLocale.tr("Применить", "Apply")) { _, _ ->
                val parsed = PureThemePalette.parseHexColor(input.text.toString())
                if (parsed != null) {
                    draft = draft.copy(colorArgb = parsed)
                    rebuildUi(context)
                    updateLivePreview()
                } else {
                    Toast.makeText(context, BalgramLocale.tr("Неверный HEX", "Invalid HEX"), Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showDatePicker(context: Context) {
        val cal = Calendar.getInstance()
        if (draft.countdownTargetMs > 0L) cal.timeInMillis = draft.countdownTargetMs
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val target = Calendar.getInstance().apply {
                    set(year, month, day, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                draft = draft.copy(countdownTargetMs = target)
                rebuildUi(context)
                updateLivePreview()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showIntervalDialog(context: Context) {
        val values = intArrayOf(60, 300, 900, 1800, 3600, 0)
        val labels = values.map { formatInterval(it) }.toTypedArray()
        val cur = values.indexOf(draft.refreshIntervalSec).let { if (it < 0) 1 else it }
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Интервал обновления", "Refresh interval"),
            labels,
            cur
        ) { which ->
            draft = draft.copy(refreshIntervalSec = values[which])
            rebuildUi(context)
        }
    }

    private fun showKeyValueDialog(
        context: Context,
        title: String,
        current: Map<String, String>,
        onSave: (Map<String, String>) -> Unit
    ) {
        val initial = current.entries.joinToString("\n") { "${it.key}: ${it.value}" }
        val input = EditText(context).apply {
            setText(initial)
            hint = "Key: Value"
            typeface = Typeface.MONOSPACE
            minLines = 3
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
        }
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(input)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                val map = LinkedHashMap<String, String>()
                input.text.toString().lines().forEach { line ->
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        val k = line.substring(0, idx).trim()
                        val v = line.substring(idx + 1).trim()
                        if (k.isNotEmpty()) map[k] = v
                    }
                }
                onSave(map)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showTextPromptDialog(context: Context, title: String, initial: String, onSave: (String) -> Unit) {
        val input = EditText(context).apply {
            setText(initial)
            minLines = 2
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
        }
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(input)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                onSave(input.text.toString())
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showExtractorDialog(context: Context, index: Int, existing: PillExtractor?) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val nameEd = EditText(context).apply {
            setText(existing?.name.orEmpty())
            hint = BalgramLocale.tr("Имя (например price)", "Name (e.g. price)")
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        val pathEd = EditText(context).apply {
            setText(existing?.jsonPath.orEmpty())
            hint = "JSON path (e.g. bitcoin.usd)"
            setSingleLine(true)
            typeface = Typeface.MONOSPACE
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        val formats = PillValueFormat.values()
        var selectedFormatIdx = formats.indexOf(existing?.format ?: PillValueFormat.NUMBER).coerceAtLeast(0)
        val fmtBtn = TextView(context).apply {
            text = "${BalgramLocale.tr("Формат", "Format")}: ${formats[selectedFormatIdx].key}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(BalgramSettingsUi.accentColor())
            setPadding(0, AndroidUtilities.dp(12f), 0, AndroidUtilities.dp(6f))
        }
        fmtBtn.setOnClickListener {
            val labels = formats.map { it.key }.toTypedArray()
            BalgramSettingsUi.showSingleChoiceDialog(context, BalgramLocale.tr("Формат", "Format"), labels, selectedFormatIdx) {
                selectedFormatIdx = it
                fmtBtn.text = "${BalgramLocale.tr("Формат", "Format")}: ${formats[it].key}"
            }
        }
        wrap.addView(nameEd)
        wrap.addView(pathEd)
        wrap.addView(fmtBtn)

        val b = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Значение из ответа", "Value from response"))
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                val name = nameEd.text.toString().trim().replace("{", "").replace("}", "")
                val path = pathEd.text.toString().trim()
                if (name.isEmpty() || path.isEmpty()) return@setPositiveButton
                val item = PillExtractor(name, path, formats[selectedFormatIdx], existing?.scale ?: 1.0)
                val next = draft.extractors.toMutableList()
                if (index in next.indices) next[index] = item else next.add(item)
                val nextTpl = if (draft.template.isBlank()) "{$name}" else draft.template
                draft = draft.copy(extractors = next, template = nextTpl)
                rebuildUi(context)
                updateLivePreview()
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        if (index >= 0) {
            b.setNeutralButton(BalgramLocale.tr("Удалить", "Delete")) { _, _ ->
                val next = draft.extractors.toMutableList()
                if (index in next.indices) next.removeAt(index)
                draft = draft.copy(extractors = next)
                rebuildUi(context)
                updateLivePreview()
            }
        }
        b.show()
    }

    private fun showConditionDialog(context: Context, index: Int, existing: PillCondition?) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val fieldEd = EditText(context).apply {
            setText(existing?.field ?: "status_code")
            hint = "status_code / latency / price"
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        val ops = PillConditionOp.values()
        var opIdx = ops.indexOf(existing?.op ?: PillConditionOp.GTE).coerceAtLeast(0)
        val opBtn = TextView(context).apply {
            text = "${BalgramLocale.tr("Оператор", "Operator")}: ${ops[opIdx].symbol}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(BalgramSettingsUi.accentColor())
            setPadding(0, AndroidUtilities.dp(10f), 0, AndroidUtilities.dp(6f))
        }
        opBtn.setOnClickListener {
            val labels = ops.map { "${it.symbol} (${it.key})" }.toTypedArray()
            BalgramSettingsUi.showSingleChoiceDialog(context, BalgramLocale.tr("Оператор", "Operator"), labels, opIdx) {
                opIdx = it
                opBtn.text = "${BalgramLocale.tr("Оператор", "Operator")}: ${ops[it].symbol}"
            }
        }
        val valEd = EditText(context).apply {
            setText(existing?.value ?: "400")
            hint = BalgramLocale.tr("Значение сравнения", "Compare value")
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        val colorEd = EditText(context).apply {
            setText(if ((existing?.colorArgb ?: 0) != 0) String.format("#%06X", 0xFFFFFF and existing!!.colorArgb) else "#E94D5C")
            hint = "#E94D5C"
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        val textEd = EditText(context).apply {
            setText(existing?.overrideText.orEmpty())
            hint = BalgramLocale.tr("Свой текст (необязательно)", "Override text (optional)")
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
        }
        wrap.addView(fieldEd)
        wrap.addView(opBtn)
        wrap.addView(valEd)
        wrap.addView(colorEd)
        wrap.addView(textEd)

        val b = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Условие", "Condition"))
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                val f = fieldEd.text.toString().trim().ifEmpty { "status_code" }
                val v = valEd.text.toString().trim()
                val col = PureThemePalette.parseHexColor(colorEd.text.toString()) ?: 0
                val t = textEd.text.toString().trim()
                val item = PillCondition(f, ops[opIdx], v, colorArgb = col, overrideText = t)
                val next = draft.conditions.toMutableList()
                if (index in next.indices) next[index] = item else next.add(item)
                draft = draft.copy(conditions = next)
                rebuildUi(context)
                updateLivePreview()
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        if (index >= 0) {
            b.setNeutralButton(BalgramLocale.tr("Удалить", "Delete")) { _, _ ->
                val next = draft.conditions.toMutableList()
                if (index in next.indices) next.removeAt(index)
                draft = draft.copy(conditions = next)
                rebuildUi(context)
                updateLivePreview()
            }
        }
        b.show()
    }

    private fun formatInterval(sec: Int): String = when (sec) {
        0 -> BalgramLocale.tr("Вручную", "Manual")
        60 -> BalgramLocale.tr("1 мин", "1 min")
        300 -> BalgramLocale.tr("5 мин", "5 min")
        900 -> BalgramLocale.tr("15 мин", "15 min")
        1800 -> BalgramLocale.tr("30 мин", "30 min")
        3600 -> BalgramLocale.tr("1 ч", "1 h")
        else -> BalgramLocale.tr("${sec} сек", "${sec} s")
    }

    private fun tapActionLabel(action: PillTapAction): String = when (action) {
        PillTapAction.REFRESH -> BalgramLocale.tr("Обновить", "Refresh")
        PillTapAction.OPEN_URL -> BalgramLocale.tr("Открыть ссылку", "Open URL")
        PillTapAction.COPY -> BalgramLocale.tr("Копировать", "Copy")
        PillTapAction.EDIT -> BalgramLocale.tr("Изменить", "Edit")
    }
}
