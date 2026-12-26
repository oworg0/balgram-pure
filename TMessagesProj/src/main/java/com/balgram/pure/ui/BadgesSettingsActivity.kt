package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.badges.BalgramBadgeDrawable
import com.balgram.pure.badges.BalgramBadgeManager
import com.balgram.pure.badges.BalgramBadgeManager.BadgeType
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.AvatarDrawable
import org.telegram.ui.Components.BackupImageView
import org.telegram.ui.Components.LayoutHelper

/**
 * Dedicated preview and registry screen for balGram Pure minimalist badges:
 * DEVELOPER, SUPPORTER, OFFICIAL, GOLD, DIAMOND, EMERALD.
 */
class BadgesSettingsActivity : BaseFragment(), BalgramBadgeManager.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onFragmentCreate(): Boolean {
        BalgramBadgeManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramBadgeManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onRegistryUpdated() {
        val ctx = parentActivity ?: return
        rebuildUi(ctx)
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Значки balGram Pure", "balGram Pure Badges"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 32)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun resolvePreviewBadge(selfBadge: BadgeType?): BadgeType? {
        val savedKey = BalgramConfig.getBadgesPreviewKey()
        if (savedKey == "none") return null
        val fromPref = BadgeType.fromKey(savedKey)
        if (fromPref != null) return fromPref
        return selfBadge ?: BadgeType.GOLD
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar.setTitle(BalgramLocale.tr("Значки balGram Pure", "balGram Pure Badges"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val isDark = BalgramSettingsUi.isDark()

        val selfUser = UserConfig.getInstance(currentAccount).currentUser
        val selfName = selfUser?.let { UserObject.getUserName(it)?.takeIf { n -> n.isNotBlank() } }
            ?: BalgramLocale.tr("Ваш профиль", "Your profile")
        val selfBadge = selfUser?.let { BalgramBadgeManager.getBadgeForUser(it.id) }
        val previewBadge = resolvePreviewBadge(selfBadge)

        // 1. Live preview next to own nickname
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Предпросмотр возле ника", "Name preview"),
                topDp = 10f
            )
        )
        val previewCard = BalgramSettingsUi.createCard(context)

        val previewRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(14f)
            )
        }
        val avatarView = BackupImageView(context).apply {
            setRoundRadius(AndroidUtilities.dp(24f))
            if (selfUser != null) {
                setForUserOrChat(selfUser, AvatarDrawable(selfUser))
            } else {
                setBackground(PureDrawableFactory.createCircle(accent))
            }
        }
        previewRow.addView(avatarView, LinearLayout.LayoutParams(AndroidUtilities.dp(48f), AndroidUtilities.dp(48f)).apply {
            rightMargin = AndroidUtilities.dp(14f)
        })

        val previewTextCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val nameLine = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nameLine.addView(TextView(context).apply {
            text = selfName
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0f))

        if (previewBadge != null) {
            val badgeView = ImageView(context).apply {
                setImageDrawable(BalgramBadgeDrawable.create(previewBadge, sizeDp = 17f, context = context))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            nameLine.addView(badgeView, LinearLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f)).apply {
                leftMargin = AndroidUtilities.dp(6f)
            })
        }
        previewTextCol.addView(nameLine, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        previewTextCol.addView(TextView(context).apply {
            text = when {
                previewBadge == null -> BalgramLocale.tr("Предпросмотр без значка", "Preview without badge")
                selfBadge == previewBadge -> BalgramLocale.trFmt(
                    "Ваш активный значок: %s",
                    "Your active badge: %s",
                    previewBadge.title
                )
                else -> BalgramLocale.trFmt("Пример: %s", "Preview: %s", previewBadge.title)
            }
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(previewBadge?.colorArgb ?: textSecondary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        previewRow.addView(previewTextCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        previewCard.addView(previewRow)
        previewCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        // Chips to preview each of the 6 badges next to user's name
        val chipsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }
        val chipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        BadgeType.values().forEachIndexed { idx, badge ->
            val selected = previewBadge == badge
            chipsRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = badge.title,
                    active = selected,
                    dotColor = badge.colorArgb,
                    activeAccent = badge.colorArgb
                ) {
                    BalgramConfig.setBadgesPreviewKey(badge.key)
                    rebuildUi(context)
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        chipsScroll.addView(chipsRow)
        previewCard.addView(chipsScroll)
        BalgramSettingsUi.addCardWithEdges(container, previewCard)

        // 2. Gallery of all 6 badges
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Все значки", "All badges")))
        val galleryCard = BalgramSettingsUi.createCard(context)
        val badges = BadgeType.values()
        badges.forEachIndexed { idx, badge ->
            val row = createBadgeGalleryRow(
                context = context,
                badge = badge,
                isDark = isDark,
                showDivider = idx < badges.lastIndex
            ) {
                BalgramConfig.setBadgesPreviewKey(badge.key)
                BalgramBadgeManager.showBadgeInfoSheet(this, badge, null)
                rebuildUi(context)
            }
            galleryCard.addView(row)
        }
        BalgramSettingsUi.addCardWithEdges(container, galleryCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Отображаются в списке чатов, поиске, шапке чата и профиле. Предупреждения GiD имеют приоритет.",
                    "Shown in chat list, search, chat header, and profile. GiD warnings take priority."
                ),
                topDp = 6f,
                bottomDp = 2f
            )
        )

        // 3. Registry status & sync
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Реестр значков", "Badge registry")))
        val registryCard = BalgramSettingsUi.createCard(context)
        val refreshing = BalgramBadgeManager.isRefreshing()
        val remoteCount = BalgramBadgeManager.getRemoteBadgeCount()
        val localCount = BalgramBadgeManager.getLocalBadgeCount()
        val totalCount = BalgramBadgeManager.getTotalBadgeCount()
        val url = BalgramBadgeManager.getEffectiveRegistryUrl()
        val customUrl = BalgramConfig.getBadgesRegistryUrl()

        registryCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Статус", "Status"),
                subtitle = BalgramBadgeManager.getLastStatus(),
                value = if (refreshing) {
                    BalgramLocale.tr("Загрузка…", "Loading…")
                } else {
                    BalgramLocale.trFmt("%d зап.", "%d entries", totalCount)
                },
                valueColor = if (totalCount > 0) BalgramSettingsUi.successColor() else textSecondary,
                showChevron = false,
                showDivider = true
            )
        )
        registryCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Источник", "Source"),
                subtitle = if (customUrl.isNotEmpty()) {
                    customUrl
                } else if (url.isNotEmpty()) {
                    BalgramLocale.tr("Встроенный JSON", "Built-in JSON")
                } else {
                    BalgramLocale.tr("Локальный список", "Local list")
                },
                value = BalgramLocale.trFmt("Лок. %d / Сетев. %d", "Local %d / Remote %d", localCount, remoteCount),
                valueColor = textSecondary,
                showChevron = false,
                showDivider = true
            )
        )
        registryCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Последнее обновление", "Last updated"),
                value = BalgramBadgeManager.formatLastUpdated(),
                valueColor = textSecondary,
                showChevron = false,
                showDivider = true
            )
        )
        registryCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("URL JSON-реестра", "JSON registry URL"),
                subtitle = url.ifEmpty {
                    BalgramLocale.tr("Не задан (только локальный список)", "Not set (local list only)")
                },
                showDivider = false
            ) { showRegistryUrlDialog(context, customUrl) }
        )
        BalgramSettingsUi.addCardWithEdges(container, registryCard)

        val m = BalgramSettingsUi.sideMarginPx()
        val refreshBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (refreshing) {
                BalgramLocale.tr("Обновление…", "Refreshing…")
            } else {
                BalgramLocale.tr("Обновить реестр", "Refresh registry")
            },
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent),
            loading = refreshing,
            enabled = !refreshing
        ) {
            BalgramBadgeManager.refreshRemoteRegistryAsync { count ->
                parentActivity?.let {
                    Toast.makeText(
                        it,
                        BalgramLocale.trFmt("Реестр проверен: %d записей", "Registry checked: %d entries", count),
                        Toast.LENGTH_SHORT
                    ).show()
                    rebuildUi(it)
                }
            }
        }
        container.addView(refreshBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(16f), m, AndroidUtilities.dp(6f))
        })

        // 4. Conditions summary
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Условия получения", "How to earn badges")))
        val infoCard = BalgramSettingsUi.createCard(context)
        val infoWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))
        }
        infoWrap.addView(BalgramSettingsUi.createBodyText(
            context,
            BalgramLocale.tr(
                "• Разработчик — участники разработки balGram Pure.\n" +
                    "• Поддержавший разработку — помощь проекту.\n" +
                    "• Официальный ресурс — официальные каналы и боты.\n" +
                    "• Золото / Алмаз / Изумруд — выбор одного значка при поддержке от \$5.",
                "• Developer — balGram Pure contributors.\n" +
                    "• Supporter — helped support the project.\n" +
                    "• Official — official channels and bots.\n" +
                    "• Gold / Diamond / Emerald — pick one badge with a \$5+ donation."
            ),
            sizeSp = 13.5f,
            color = textSecondary
        ))
        infoCard.addView(infoWrap)
        BalgramSettingsUi.addCardWithEdges(container, infoCard, bottomDp = 6f)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Предпросмотр выше меняет только отображение на этом экране и не выдаёт значок в чатах.",
                    "The preview above only affects this screen and does not grant a badge in chats."
                ),
                topDp = 6f,
                bottomDp = 8f
            )
        )
    }

    private fun createBadgeGalleryRow(
        context: Context,
        badge: BadgeType,
        isDark: Boolean,
        showDivider: Boolean,
        onClick: () -> Unit
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(58f)
        }
        val iconCircle = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(
                PureThemePalette.withAlpha(badge.colorArgb, if (isDark) 0x28 else 0x18)
            )
            addView(ImageView(context).apply {
                setImageDrawable(BalgramBadgeDrawable.create(badge, sizeDp = 20f, context = context))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, FrameLayout.LayoutParams(AndroidUtilities.dp(22f), AndroidUtilities.dp(22f), Gravity.CENTER))
        }
        row.addView(iconCircle, LinearLayout.LayoutParams(AndroidUtilities.dp(36f), AndroidUtilities.dp(36f)).apply {
            rightMargin = AndroidUtilities.dp(14f)
        })

        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(context).apply {
            text = badge.title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_TITLE_SP)
            setTextColor(BalgramSettingsUi.textPrimary())
        })
        val cond = if (badge.isDonation) {
            BalgramLocale.tr("Поддержка от \$5 (выбор из 3)", "Donation \$5+ (pick 1 of 3)")
        } else {
            badge.description
        }
        col.addView(TextView(context).apply {
            text = cond
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_SUBTITLE_SP)
            setTextColor(BalgramSettingsUi.textSecondary())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(2f) })
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        if (badge.isDonation) {
            row.addView(
                BalgramSettingsUi.createTag(
                    context,
                    BalgramLocale.tr("от \$5", "\$5+"),
                    PureThemePalette.withAlpha(badge.colorArgb, if (isDark) 0x2C else 0x1A),
                    badge.colorArgb
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(BalgramSettingsUi.createDivider(context, 66f))
        }
        return wrapper
    }

    private fun showRegistryUrlDialog(context: Context, currentCustomUrl: String) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            setText(currentCustomUrl)
            hint = BalgramBadgeManager.DEFAULT_REGISTRY_URL
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
            setSelection(text.length)
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("URL JSON-реестра значков", "Badge registry JSON URL"))
            .setMessage(
                BalgramLocale.tr(
                    "Формат: { \"userId\": \"developer\", \"-100channelId\": \"official\" }.",
                    "Format: { \"userId\": \"developer\", \"-100channelId\": \"official\" }."
                )
            )
            .setView(wrap)
            .setNeutralButton(BalgramLocale.tr("Сбросить", "Reset")) { _, _ ->
                BalgramConfig.setBadgesRegistryUrl("")
                rebuildUi(context)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                BalgramConfig.setBadgesRegistryUrl(input.text?.toString()?.trim().orEmpty())
                rebuildUi(context)
            }
            .show()
    }
}
