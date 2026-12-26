package com.balgram.pure.utils

import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessagesController
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLRPC
import org.telegram.tgnet.tl.TL_account
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.AvatarDrawable
import org.telegram.ui.Components.BackupImageView
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.ProfileActivity

/**
 * Profile preview ("как видят другие") and profile appearance import helpers for Stage 4.
 * Strictly isolated in com.balgram.pure.utils with zero third-party brand mentions.
 */
object ProfileToolsHelper {

    /**
     * Opens a clean read-only preview of the current user's own profile as other users see it.
     */
    @JvmStatic
    fun openSelfProfilePreview(fragment: BaseFragment) {
        val context = fragment.parentActivity ?: return
        val account = fragment.currentAccount
        val mc = MessagesController.getInstance(account)
        val self = UserConfig.getInstance(account).currentUser
        if (self == null) {
            Toast.makeText(context, BalgramLocale.tr("Профиль не загружен", "Profile not loaded"), Toast.LENGTH_SHORT).show()
            return
        }
        val selfFull = mc.getUserFull(self.id)

        val accent = BalgramSettingsUi.accentColor()
        val peerColorPalette = resolvePeerColorSwatch(self, mc, accent)
        val cardBg = BalgramSettingsUi.cardBackgroundColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(8f), AndroidUtilities.dp(16f), AndroidUtilities.dp(8f))
        }

        // Banner with avatar, name, online status
        val banner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(peerColorPalette, if (BalgramSettingsUi.isDark()) 0x38 else 0x22),
                18f
            )
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(18f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
        }

        val avatarDrawable = AvatarDrawable(self)
        val avatarView = BackupImageView(context).apply {
            setRoundRadius(AndroidUtilities.dp(38f))
            setForUserOrChat(self, avatarDrawable)
        }
        banner.addView(avatarView, LinearLayout.LayoutParams(AndroidUtilities.dp(76f), AndroidUtilities.dp(76f)))

        val name = UserObject.getUserName(self).ifBlank { BalgramLocale.tr("Без имени", "Unnamed") }
        banner.addView(TextView(context).apply {
            text = name
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(10f)
        })

        banner.addView(TextView(context).apply {
            text = if (BalgramConfig.isAyuGhostEnabled()) {
                BalgramLocale.tr("был(а) недавно (режим призрака)", "last seen recently (ghost mode)")
            } else {
                BalgramLocale.tr("в сети", "online")
            }
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(if (BalgramConfig.isAyuGhostEnabled()) textSecondary else peerColorPalette)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })

        val badgeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        badgeRow.addView(
            BalgramSettingsUi.createTag(
                context,
                BalgramLocale.tr("Вид для других", "Public view"),
                PureThemePalette.withAlpha(peerColorPalette, if (BalgramSettingsUi.isDark()) 0x44 else 0x26),
                if (BalgramSettingsUi.isDark()) Color.WHITE else textPrimary
            )
        )
        if (self.premium) {
            badgeRow.addView(
                BalgramSettingsUi.createTag(
                    context,
                    "Premium",
                    PureThemePalette.withAlpha(0xFF8B5CF6.toInt(), if (BalgramSettingsUi.isDark()) 0x44 else 0x22),
                    0xFF8B5CF6.toInt()
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(6f)
                }
            )
        }
        banner.addView(badgeRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(8f)
        })
        root.addView(banner, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Public info card
        val infoCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(cardBg, 14f)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
        }

        val username = UserObject.getPublicUsername(self)
        addPreviewInfoLine(
            infoCard,
            context,
            BalgramLocale.tr("Имя пользователя", "Username"),
            if (!username.isNullOrBlank()) "@$username" else BalgramLocale.tr("Скрыто / не задано", "Hidden / not set")
        )
        val phoneText = if (BalgramConfig.isAyuHidePhoneNumber()) {
            BalgramLocale.tr("Скрыто локально", "Hidden locally")
        } else if (!self.phone.isNullOrBlank()) {
            BalgramLocale.tr("Видно по настройкам приватности", "Visible per privacy settings")
        } else {
            BalgramLocale.tr("Не указан", "Not set")
        }
        addPreviewInfoLine(infoCard, context, BalgramLocale.tr("Телефон", "Phone"), phoneText)
        val bio = selfFull?.about?.takeIf { it.isNotBlank() } ?: BalgramLocale.tr("Описание профиля не заполнено", "No bio added")
        addPreviewInfoLine(infoCard, context, BalgramLocale.tr("О себе", "Bio"), bio)
        addPreviewInfoLine(infoCard, context, BalgramLocale.tr("Вкладка по умолчанию", "Default tab"), BalgramConfig.getDefaultProfileTab().title)

        val idDc = BalgramChatUtils.getIdDcFormatted(self.id, 0L, self, null)
        if (idDc != null) {
            addPreviewInfoLine(infoCard, context, BalgramChatUtils.getIdDcLabel(), idDc)
        }

        val appearanceSummary = buildAppearanceSummary(self)
        addPreviewInfoLine(infoCard, context, BalgramLocale.tr("Оформление", "Appearance"), appearanceSummary, isLast = true)

        root.addView(infoCard, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(10f) })

        AlertDialog.Builder(context).apply {
            setTitle(BalgramLocale.tr("Превью профиля", "Profile Preview"))
            setView(root)
            setPositiveButton(BalgramLocale.tr("Открыть профиль", "Open Profile")) { _, _ ->
                fragment.presentFragment(ProfileActivity.of(self.id))
            }
            setNegativeButton(BalgramLocale.tr("Закрыть", "Close"), null)
        }.show()
    }

    /**
     * Opens a dialog allowing the user to pick another user by @username,
     * preview their available appearance parameters, and apply them to the current account.
     */
    @JvmStatic
    fun openImportProfileAppearanceDialog(fragment: BaseFragment) {
        val context = fragment.parentActivity ?: return
        val account = fragment.currentAccount

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        container.addView(
            BalgramSettingsUi.createBodyText(
                context,
                BalgramLocale.tr(
                    "Введите @username пользователя, чтобы просмотреть и скопировать доступное оформление профиля (цвет имени, фон шапки, эмодзи-статус).",
                    "Enter a user's @username to preview and copy available profile appearance (name color, header background, emoji status)."
                ),
                13f
            )
        )
        val input = EditText(context).apply {
            hint = "@username"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        container.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(12f) })

        AlertDialog.Builder(context).apply {
            setTitle(BalgramLocale.tr("Импорт оформления профиля", "Import Profile Appearance"))
            setView(container)
            setPositiveButton(BalgramLocale.tr("Найти", "Find")) { _, _ ->
                val raw = input.text.toString().trim().removePrefix("@")
                if (raw.length < 3) {
                    Toast.makeText(context, BalgramLocale.tr("Введите корректный @username", "Enter a valid @username"), Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                resolveAndPreviewAppearance(fragment, account, raw)
            }
            setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
        }.show()
    }

    /**
     * Opens the appearance preview & import dialog directly for a specific user (e.g. from ProfileActivity menu).
     */
    @JvmStatic
    fun openImportAppearanceForUser(fragment: BaseFragment, user: TLRPC.User?) {
        val context = fragment.parentActivity ?: return
        if (user == null) {
            Toast.makeText(context, BalgramLocale.tr("Профиль не загружен", "Profile not loaded"), Toast.LENGTH_SHORT).show()
            return
        }
        showAppearancePreviewAndApplyDialog(fragment, fragment.currentAccount, user)
    }

    private fun resolveAndPreviewAppearance(fragment: BaseFragment, account: Int, username: String) {
        val context = fragment.parentActivity ?: return
        val mc = MessagesController.getInstance(account)
        val cached = mc.getUser(username)
        if (cached != null) {
            showAppearancePreviewAndApplyDialog(fragment, account, cached)
            return
        }

        val progress = AlertDialog(context, AlertDialog.ALERT_TYPE_SPINNER)
        progress.setCanCancel(true)
        progress.show()

        val req = TLRPC.TL_contacts_resolveUsername().apply {
            this.username = username
        }
        ConnectionsManager.getInstance(account).sendRequest(req) { response, error ->
            AndroidUtilities.runOnUIThread {
                try {
                    progress.dismiss()
                } catch (_: Throwable) {
                }
                if (fragment.parentActivity == null) return@runOnUIThread
                if (error != null || response !is TLRPC.TL_contacts_resolvedPeer) {
                    Toast.makeText(context, BalgramLocale.trFmt("Пользователь @%s не найден", "User @%s not found", username), Toast.LENGTH_SHORT).show()
                    return@runOnUIThread
                }
                mc.putUsers(response.users, false)
                val target = response.users.firstOrNull {
                    it.id == response.peer?.user_id
                } ?: response.users.firstOrNull()
                if (target == null) {
                    Toast.makeText(context, BalgramLocale.tr("Не удалось получить профиль пользователя", "Failed to load user profile"), Toast.LENGTH_SHORT).show()
                    return@runOnUIThread
                }
                showAppearancePreviewAndApplyDialog(fragment, account, target)
            }
        }
    }

    private fun showAppearancePreviewAndApplyDialog(
        fragment: BaseFragment,
        account: Int,
        sourceUser: TLRPC.User
    ) {
        val context = fragment.parentActivity ?: return
        val mc = MessagesController.getInstance(account)
        val accent = BalgramSettingsUi.accentColor()
        val swatch = resolvePeerColorSwatch(sourceUser, mc, accent)
        val hasNameColor = sourceUser.color != null
        val hasProfileColor = sourceUser.profile_color != null
        val emojiStatusId = (sourceUser.emoji_status as? TLRPC.TL_emojiStatus)?.document_id ?: 0L
        val hasAnyAppearance = hasNameColor || hasProfileColor || emojiStatusId != 0L

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(8f), AndroidUtilities.dp(18f), AndroidUtilities.dp(4f))
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(swatch, if (BalgramSettingsUi.isDark()) 0x36 else 0x20),
                14f
            )
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
        }
        val avatar = BackupImageView(context).apply {
            setRoundRadius(AndroidUtilities.dp(22f))
            setForUserOrChat(sourceUser, AvatarDrawable(sourceUser))
        }
        header.addView(avatar, LinearLayout.LayoutParams(AndroidUtilities.dp(44f), AndroidUtilities.dp(44f)).apply {
            rightMargin = AndroidUtilities.dp(10f)
        })
        val textCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(TextView(context).apply {
            text = UserObject.getUserName(sourceUser)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(BalgramSettingsUi.textPrimary())
        })
        val uname = UserObject.getPublicUsername(sourceUser)
        textCol.addView(TextView(context).apply {
            text = if (!uname.isNullOrBlank()) "@$uname" else "ID: ${sourceUser.id}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
        })
        header.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val detailsCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(BalgramSettingsUi.cardBackgroundColor(), 12f)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
        }
        addPreviewInfoLine(
            detailsCard,
            context,
            BalgramLocale.tr("Цвет имени / акцента", "Name / accent color"),
            if (hasNameColor) BalgramLocale.trFmt("Индекс #%d", "Index #%d", sourceUser.color?.color ?: 0) else BalgramLocale.tr("Стандартный", "Default")
        )
        addPreviewInfoLine(
            detailsCard,
            context,
            BalgramLocale.tr("Цвет фона профиля", "Profile background color"),
            if (hasProfileColor) BalgramLocale.trFmt("Индекс #%d", "Index #%d", sourceUser.profile_color?.color ?: 0) else BalgramLocale.tr("Стандартный", "Default")
        )
        addPreviewInfoLine(
            detailsCard,
            context,
            BalgramLocale.tr("Эмодзи-статус", "Emoji status"),
            if (emojiStatusId != 0L) BalgramLocale.trFmt("Задан (ID %d)", "Set (ID %d)", emojiStatusId) else BalgramLocale.tr("Нет", "None"),
            isLast = true
        )
        root.addView(detailsCard, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(10f) })

        val note = if (hasAnyAppearance) {
            BalgramLocale.tr(
                "Сервер Telegram применяет эти параметры только при наличии соответствующего доступа у вашего аккаунта.",
                "Telegram applies these options only if your account has the required access."
            )
        } else {
            BalgramLocale.tr(
                "У выбранного пользователя установлено стандартное оформление профиля.",
                "This user has the default profile appearance."
            )
        }
        root.addView(
            BalgramSettingsUi.createBodyText(context, note, 12f).apply {
                setPadding(0, AndroidUtilities.dp(8f), 0, 0)
            }
        )

        AlertDialog.Builder(context).apply {
            setTitle(BalgramLocale.tr("Предпросмотр оформления", "Appearance Preview"))
            setView(root)
            if (hasAnyAppearance) {
                setPositiveButton(BalgramLocale.tr("Применить", "Apply")) { _, _ ->
                    applyAppearanceToSelf(context, account, sourceUser)
                }
            }
            setNeutralButton(BalgramLocale.tr("Открыть профиль", "Open Profile")) { _, _ ->
                fragment.presentFragment(ProfileActivity.of(sourceUser.id))
            }
            setNegativeButton(BalgramLocale.tr("Закрыть", "Close"), null)
        }.show()
    }

    private fun applyAppearanceToSelf(context: Context, account: Int, sourceUser: TLRPC.User) {
        val cm = ConnectionsManager.getInstance(account)
        val self = UserConfig.getInstance(account).currentUser
        var dispatched = 0
        var succeeded = 0
        var failed = 0
        var premiumRequired = false

        fun finishOne() {
            if (succeeded + failed < dispatched) return
            AndroidUtilities.runOnUIThread {
                when {
                    premiumRequired && succeeded == 0 -> Toast.makeText(
                        context,
                        BalgramLocale.tr(
                            "Для применения этого оформления на аккаунте нужен доступ к функциям персонализации Telegram",
                            "Your account needs access to Telegram personalization features to apply this appearance"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                    succeeded > 0 && failed == 0 -> Toast.makeText(
                        context,
                        BalgramLocale.tr("Оформление профиля успешно применено", "Profile appearance applied"),
                        Toast.LENGTH_SHORT
                    ).show()
                    succeeded > 0 -> Toast.makeText(
                        context,
                        BalgramLocale.tr("Применена часть параметров оформления", "Some appearance settings were applied"),
                        Toast.LENGTH_SHORT
                    ).show()
                    else -> Toast.makeText(
                        context,
                        BalgramLocale.tr("Не удалось применить оформление профиля", "Failed to apply profile appearance"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        sourceUser.color?.let { src ->
            dispatched++
            val req = TL_account.updateColor().apply {
                for_profile = false
                color = TLRPC.TL_peerColor().apply {
                    color = src.color
                    flags = flags or 1
                    if (src.background_emoji_id != 0L) {
                        background_emoji_id = src.background_emoji_id
                        flags = flags or 2
                    }
                }
                flags = flags or 4
            }
            cm.sendRequest(req) { _, error ->
                if (error == null) {
                    succeeded++
                    if (self != null) self.color = req.color
                } else {
                    failed++
                    if (error.text?.contains("PREMIUM", ignoreCase = true) == true) premiumRequired = true
                }
                finishOne()
            }
        }

        sourceUser.profile_color?.let { src ->
            dispatched++
            val req = TL_account.updateColor().apply {
                for_profile = true
                color = TLRPC.TL_peerColor().apply {
                    color = src.color
                    flags = flags or 1
                    if (src.background_emoji_id != 0L) {
                        background_emoji_id = src.background_emoji_id
                        flags = flags or 2
                    }
                }
                flags = flags or 4
            }
            cm.sendRequest(req) { _, error ->
                if (error == null) {
                    succeeded++
                    if (self != null) self.profile_color = req.color
                } else {
                    failed++
                    if (error.text?.contains("PREMIUM", ignoreCase = true) == true) premiumRequired = true
                }
                finishOne()
            }
        }

        val srcStatus = sourceUser.emoji_status as? TLRPC.TL_emojiStatus
        if (srcStatus != null && srcStatus.document_id != 0L) {
            dispatched++
            val req = TL_account.updateEmojiStatus().apply {
                emoji_status = TLRPC.TL_emojiStatus().apply {
                    document_id = srcStatus.document_id
                }
            }
            cm.sendRequest(req) { _, error ->
                if (error == null) {
                    succeeded++
                    if (self != null) self.emoji_status = req.emoji_status
                } else {
                    failed++
                    if (error.text?.contains("PREMIUM", ignoreCase = true) == true) premiumRequired = true
                }
                finishOne()
            }
        }

        if (dispatched == 0) {
            Toast.makeText(context, BalgramLocale.tr("Нет параметров оформления для копирования", "No appearance settings to copy"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun resolvePeerColorSwatch(user: TLRPC.User, mc: MessagesController, fallback: Int): Int {
        val colorId = user.profile_color?.color ?: user.color?.color ?: -1
        if (colorId < 0) return fallback
        return try {
            val colors = if (user.profile_color != null) mc.profilePeerColors else mc.peerColors
            val entry = colors?.getColor(colorId)
            val resolved = entry?.getColor(0, null) ?: fallback
            if (resolved != 0) resolved else fallback
        } catch (_: Throwable) {
            fallback
        }
    }

    private fun buildAppearanceSummary(user: TLRPC.User): String {
        val parts = ArrayList<String>()
        user.color?.let { parts.add(BalgramLocale.trFmt("акцент #%d", "accent #%d", it.color)) }
        user.profile_color?.let { parts.add(BalgramLocale.trFmt("фон #%d", "bg #%d", it.color)) }
        if (user.emoji_status is TLRPC.TL_emojiStatus) {
            parts.add(BalgramLocale.tr("эмодзи-статус", "emoji status"))
        }
        return if (parts.isEmpty()) BalgramLocale.tr("Стандартное", "Default") else parts.joinToString(" • ")
    }

    private fun addPreviewInfoLine(
        parent: LinearLayout,
        context: Context,
        label: String,
        value: String,
        isLast: Boolean = false
    ) {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            if (!isLast) {
                setPadding(0, 0, 0, AndroidUtilities.dp(8f))
            }
        }
        row.addView(TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
        })
        row.addView(TextView(context).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(BalgramSettingsUi.textPrimary())
        })
        parent.addView(row)
        if (!isLast) {
            parent.addView(BalgramSettingsUi.createDivider(context, 0f).apply {
                (layoutParams as LinearLayout.LayoutParams).bottomMargin = AndroidUtilities.dp(8f)
            })
        }
    }
}
