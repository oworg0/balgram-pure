package com.balgram.pure.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.ai.AiServiceManager
import com.balgram.pure.ai.AiServiceProfile
import com.balgram.pure.ai.BalgramAiClient
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * "Сервисы" list screen opened from AI Chat ("ИИ и речь"):
 * Radio list of saved AI profiles with status badges, overflow menu (Edit / Test / Delete),
 * and "+ Новый сервис" entry row.
 */
class AiServicesListActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var testingServiceId: String? = null
    private var activeTestHandle: BalgramAiClient.RequestHandle? = null

    override fun onFragmentDestroy() {
        activeTestHandle?.cancel()
        activeTestHandle = null
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Сервисы", "Services"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Сервисы", "Services"))
        actionBar.createMenu().addItem(1, R.drawable.msg_add)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    1 -> presentFragment(AiServiceEditorActivity(null))
                }
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 28)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Сервисы", "Services"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val services = AiServiceManager.getServices(context)
        val activeId = AiServiceManager.getActiveServiceId().ifBlank {
            services.firstOrNull()?.id.orEmpty()
        }

        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Сохранённые профили", "Saved profiles"),
                topDp = 10f
            )
        )
        val card = BalgramSettingsUi.createCard(context)

        if (services.isEmpty()) {
            card.addView(
                BalgramSettingsUi.markSegmentRow(
                    TextView(context).apply {
                        text = BalgramLocale.tr(
                            "Пока нет добавленных сервисов. Нажмите «Новый сервис» ниже.",
                            "No services added yet. Tap “New service” below."
                        )
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                        setTextColor(BalgramSettingsUi.textSecondary())
                        gravity = Gravity.CENTER
                        setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(18f), AndroidUtilities.dp(20f), AndroidUtilities.dp(18f))
                    }
                )
            )
        } else {
            services.forEach { profile ->
                card.addView(
                    buildServiceRow(
                        context = context,
                        profile = profile,
                        selected = profile.id == activeId,
                        testing = testingServiceId == profile.id,
                        accent = accent,
                        onSelect = {
                            if (profile.isOnDevice) {
                                Toast.makeText(
                                    context,
                                    BalgramLocale.tr("Системный On-device ИИ обнаружен на устройстве", "System on-device AI detected"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@buildServiceRow
                            }
                            AiServiceManager.setActiveService(profile.id)
                            BalgramConfig.setAiEnabled(true)
                            rebuildUi(context)
                        },
                        onMenu = {
                            if (!profile.isOnDevice) showServiceActionsDialog(context, profile)
                        }
                    )
                )
            }
        }

        card.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Новый сервис", "New service"),
                titleColor = accent,
                iconRes = R.drawable.msg_add,
                iconTint = accent,
                showChevron = false,
                showDivider = false
            ) { presentFragment(AiServiceEditorActivity(null)) }
        )
        BalgramSettingsUi.addCardWithEdges(container, card)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Удерживайте строку сервиса или нажмите ⋮, чтобы изменить, проверить или удалить профиль.",
                    "Long-press a service row or tap ⋮ to edit, test, or delete a profile."
                ),
                topDp = 6f,
                bottomDp = 8f
            )
        )
    }

    private fun buildServiceRow(
        context: Context,
        profile: AiServiceProfile,
        selected: Boolean,
        testing: Boolean,
        accent: Int,
        onSelect: () -> Unit,
        onMenu: () -> Unit
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            isClickable = true
            isFocusable = true
            minimumHeight = AndroidUtilities.dp(62f)
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f))
            setOnClickListener { onSelect() }
            if (!profile.isOnDevice) {
                setOnLongClickListener { onMenu(); true }
            }
        }
        BalgramSettingsUi.markSegmentRow(row)
        row.addView(
            RadioDotView(context, selected, accent),
            LinearLayout.LayoutParams(AndroidUtilities.dp(22f), AndroidUtilities.dp(22f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            }
        )
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val topLine = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topLine.addView(
            TextView(context).apply {
                text = profile.displayName
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (testing) {
            topLine.addView(
                ProgressBar(context).apply {
                    indeterminateTintList = android.content.res.ColorStateList.valueOf(accent)
                },
                LinearLayout.LayoutParams(AndroidUtilities.dp(14f), AndroidUtilities.dp(14f)).apply {
                    leftMargin = AndroidUtilities.dp(6f)
                }
            )
        } else {
            val badge = when (profile.lastStatus) {
                AiServiceProfile.STATUS_READY -> Triple(
                    BalgramLocale.tr("ГОТОВО", "READY"),
                    PureThemePalette.withAlpha(BalgramSettingsUi.successColor(), if (BalgramSettingsUi.isDark()) 0x2E else 0x1A),
                    BalgramSettingsUi.successColor()
                )
                AiServiceProfile.STATUS_ERROR -> Triple(
                    BalgramLocale.tr("ОШИБКА", "ERROR"),
                    PureThemePalette.withAlpha(BalgramSettingsUi.dangerColor(), if (BalgramSettingsUi.isDark()) 0x2E else 0x1A),
                    BalgramSettingsUi.dangerColor()
                )
                else -> null
            }
            badge?.let {
                topLine.addView(
                    BalgramSettingsUi.createTag(context, it.first, it.second, it.third).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f)
                        setPadding(AndroidUtilities.dp(7f), AndroidUtilities.dp(2f), AndroidUtilities.dp(7f), AndroidUtilities.dp(2f))
                    },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        leftMargin = AndroidUtilities.dp(8f)
                    }
                )
            }
        }
        col.addView(topLine, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        col.addView(
            TextView(context).apply {
                val extra = if (profile.reasoningEnabled) " · ${BalgramLocale.tr("Рассуждения", "Reasoning")}" else ""
                text = (profile.baseUrl.ifBlank { BalgramLocale.tr("URL не указан", "URL not set") }) + extra
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(BalgramSettingsUi.textSecondary())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            },
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 2f, 0f, 0f)
        )
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        if (!profile.isOnDevice) {
            val menuBtn = ImageView(context).apply {
                setImageResource(R.drawable.ic_ab_other)
                colorFilter = PorterDuffColorFilter(BalgramSettingsUi.textSecondary(), PorterDuff.Mode.SRC_IN)
                scaleType = ImageView.ScaleType.CENTER
                background = PureDrawableFactory.createRoundedRipple(Color.TRANSPARENT, BalgramSettingsUi.selectorColor(), 20f)
                isClickable = true
                isFocusable = true
                setOnClickListener { onMenu() }
            }
            row.addView(menuBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(40f)).apply {
                leftMargin = AndroidUtilities.dp(4f)
            })
        }
        return row
    }

    private fun showServiceActionsDialog(context: Context, profile: AiServiceProfile) {
        AlertDialog.Builder(context)
            .setTitle(profile.displayName)
            .setItems(
                arrayOf(
                    BalgramLocale.tr("Изменить", "Edit"),
                    BalgramLocale.tr("Проверить", "Test"),
                    BalgramLocale.tr("Удалить", "Delete")
                )
            ) { _, which ->
                when (which) {
                    0 -> presentFragment(AiServiceEditorActivity(profile.id))
                    1 -> runServiceTest(context, profile)
                    2 -> confirmDeleteService(context, profile)
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun runServiceTest(context: Context, profile: AiServiceProfile) {
        activeTestHandle?.cancel()
        testingServiceId = profile.id
        rebuildUi(context)
        val snapshot = BalgramAiClient.AiConfigSnapshot.fromProfile(profile)
        activeTestHandle = BalgramAiClient.testConnection(snapshot) { result ->
            testingServiceId = null
            result.onSuccess { res ->
                AiServiceManager.updateStatus(profile.id, AiServiceProfile.STATUS_READY, res.latencyMs, "")
                Toast.makeText(
                    context,
                    BalgramLocale.trFmt("Подключено · %d мс", "Connected · %d ms", res.latencyMs),
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                val reason = err.message?.trim().orEmpty().ifEmpty {
                    BalgramLocale.tr("Ошибка подключения", "Connection failed")
                }
                AiServiceManager.updateStatus(profile.id, AiServiceProfile.STATUS_ERROR, 0L, reason)
                Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
            }
            parentActivity?.let { rebuildUi(it) }
        }
    }

    private fun confirmDeleteService(context: Context, profile: AiServiceProfile) {
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Удалить сервис?", "Delete service?"))
            .setMessage(
                BalgramLocale.trFmt(
                    "Профиль «%s» и его API-ключ будут удалены.",
                    "Profile \"%s\" and its API key will be removed.",
                    profile.displayName
                )
            )
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .setPositiveButton(BalgramLocale.tr("Удалить", "Delete")) { _, _ ->
                AiServiceManager.deleteService(profile.id)
                rebuildUi(context)
            }
            .show()
    }

    private class RadioDotView(
        context: Context,
        private val checked: Boolean,
        private val accent: Int
    ) : View(context) {
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = AndroidUtilities.dp(2f).toFloat()
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val radius = (minOf(width, height) / 2f) - ringPaint.strokeWidth
            ringPaint.color = if (checked) accent else PureThemePalette.withAlpha(BalgramSettingsUi.textSecondary(), 0x88)
            canvas.drawCircle(cx, cy, radius, ringPaint)
            if (checked) {
                dotPaint.color = accent
                canvas.drawCircle(cx, cy, radius * 0.54f, dotPaint)
            }
        }
    }
}
