package com.balgram.pure.ui.theme

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.ayu.AyuMessageManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.BalgramPureSettingsActivity
import org.telegram.PhoneFormat.PhoneFormat
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ContactsController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.MenuDrawable
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.CallLogActivity
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.AvatarDrawable
import org.telegram.ui.Components.BackupImageView
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.ContactsActivity
import org.telegram.ui.GroupCreateActivity
import org.telegram.ui.InviteContactsActivity
import org.telegram.ui.LaunchActivity
import org.telegram.ui.LoginActivity
import org.telegram.ui.ProfileActivity
import org.telegram.ui.SettingsActivity
import java.lang.ref.WeakReference

/**
 * Classic Telegram-style side navigation drawer for Old Classic mode.
 *
 * Performance guarantees:
 * - Menu rows are constructed ONCE in init (zero view inflation / zero requestLayout during swipe or open).
 * - Theme/account/phone changes are gated by a lightweight signature cache.
 * - Header padding and avatar image binding run only when their values actually change.
 * - DrawerLayout enables LAYER_TYPE_HARDWARE on both drawer & content strictly during DRAGGING/SETTLING.
 */
class ClassicDrawerView(
    context: Context,
    private val hostFragment: BaseFragment,
    private val onCloseDrawer: (animated: Boolean) -> Unit
) : ScrollView(context) {

    private class MenuRowRefs(
        val key: String,
        val root: LinearLayout,
        val icon: ImageView,
        val label: TextView,
        val isAccent: Boolean,
        val titleRu: String,
        val titleEn: String
    )

    private val rootContainer: LinearLayout
    private val headerLayout: FrameLayout
    private val avatarView: BackupImageView
    private val nameView: TextView
    private val phoneView: TextView
    private val themeToggleView: ImageView
    private val expandArrowView: ImageView
    private val accountsContainer: LinearLayout
    private val menuContainer: LinearLayout
    private val menuDivider: View
    private val menuRows = ArrayList<MenuRowRefs>(10)

    private var accountsExpanded = false
    private var topStatusBarInset = 0
    private var lastAppliedHeaderTop = -1
    private var lastThemeSignature = 0
    private var lastBoundUserId = 0L
    private var lastBoundPhotoId = 0L
    private var lastBoundName = ""
    private var lastBoundPhone = ""
    private var lastDrawerVisSig = -1
    private var accountsDirty = true

    init {
        isVerticalScrollBarEnabled = false
        isFillViewport = true
        isFocusableInTouchMode = true

        rootContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        addView(rootContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))

        headerLayout = FrameLayout(context).apply {
            setOnClickListener {
                if (!BalgramConfig.isDrawerShowAccountSwitch()) return@setOnClickListener
                accountsExpanded = !accountsExpanded
                if (accountsExpanded && accountsDirty) {
                    rebuildAccounts()
                }
                accountsContainer.visibility = if (accountsExpanded) View.VISIBLE else View.GONE
                expandArrowView.animate().rotation(if (accountsExpanded) 180f else 0f).setDuration(160).start()
            }
        }
        updateHeaderPadding()

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val sysTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            if (sysTop > 0 && sysTop != topStatusBarInset) {
                topStatusBarInset = sysTop
                updateHeaderPadding()
            }
            insets
        }

        avatarView = BackupImageView(context).apply {
            setRoundRadius(AndroidUtilities.dp(31f))
        }
        headerLayout.addView(avatarView, LayoutHelper.createFrame(62, 62, Gravity.START or Gravity.TOP))

        themeToggleView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(AndroidUtilities.dp(9f), AndroidUtilities.dp(9f), AndroidUtilities.dp(9f), AndroidUtilities.dp(9f))
            background = Theme.getSelectorDrawable(false)
            setOnClickListener { toggleDayNight() }
        }
        headerLayout.addView(themeToggleView, LayoutHelper.createFrame(40, 40, Gravity.END or Gravity.TOP))

        val infoCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        nameView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
            typeface = AndroidUtilities.bold()
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        phoneView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        infoCol.addView(nameView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        infoCol.addView(phoneView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 2f, 0f, 0f))
        headerLayout.addView(
            infoCol,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), Gravity.BOTTOM, 0f, 76f, 40f, 0f)
        )

        expandArrowView = ImageView(context).apply {
            setImageResource(R.drawable.msg_expand)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        headerLayout.addView(expandArrowView, LayoutHelper.createFrame(28, 28f, Gravity.END or Gravity.BOTTOM, 0f, 0f, 4f, 4f))

        rootContainer.addView(headerLayout, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        accountsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        rootContainer.addView(accountsContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        menuContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(20f))
        }
        menuDivider = View(context)
        buildStaticMenuOnce()
        rootContainer.addView(menuContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                onCloseDrawer(true)
                return@setOnKeyListener true
            }
            false
        }

        refresh(force = true)
    }

    private data class DrawerMenuSpec(
        val key: String,
        val iconRes: Int,
        val titleRu: String,
        val titleEn: String,
        val action: () -> Unit
    )

    private fun buildStaticMenuOnce() {
        val items = listOf(
            DrawerMenuSpec("profile", R.drawable.msg_openprofile, "Мой профиль", "My Profile") {
                val selfId = UserConfig.getInstance(UserConfig.selectedAccount).clientUserId
                val args = Bundle().apply { putLong("user_id", selfId) }
                hostFragment.presentFragment(ProfileActivity(args))
            },
            DrawerMenuSpec("new_group", R.drawable.msg_groups, "Новая группа", "New Group") {
                hostFragment.presentFragment(GroupCreateActivity(Bundle()))
            },
            DrawerMenuSpec("contacts", R.drawable.msg_contacts, "Контакты", "Contacts") {
                hostFragment.presentFragment(ContactsActivity(Bundle()))
            },
            DrawerMenuSpec("calls", R.drawable.msg_calls, "Звонки", "Calls") {
                hostFragment.presentFragment(CallLogActivity())
            },
            DrawerMenuSpec("saved", R.drawable.msg_saved, "Избранное", "Saved Messages") {
                val selfId = UserConfig.getInstance(UserConfig.selectedAccount).clientUserId
                val args = Bundle().apply { putLong("user_id", selfId) }
                hostFragment.presentFragment(ChatActivity(args))
            },
            DrawerMenuSpec("settings", R.drawable.msg_settings, "Настройки", "Settings") {
                hostFragment.presentFragment(SettingsActivity())
            },
            DrawerMenuSpec("invite", R.drawable.msg_contact_add, "Пригласить друзей", "Invite Friends") {
                hostFragment.presentFragment(InviteContactsActivity())
            },
            DrawerMenuSpec("features", R.drawable.msg_help, "Возможности Telegram", "Telegram Features") {
                Browser.openUrl(context, "https://telegram.org/faq")
            }
        )

        for (spec in items) {
            val refs = createMenuItem(spec.key, spec.iconRes, spec.titleRu, spec.titleEn, isAccent = false) {
                onCloseDrawer(false)
                spec.action()
            }
            menuRows.add(refs)
            menuContainer.addView(refs.root, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        menuContainer.addView(menuDivider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0f, 6f, 0f, 6f))

        val pureRefs = createMenuItem("balgram", R.drawable.msg_palette, "balGram Pure", "balGram Pure", isAccent = true) {
            onCloseDrawer(false)
            hostFragment.presentFragment(BalgramPureSettingsActivity())
        }
        menuRows.add(pureRefs)
        menuContainer.addView(pureRefs.root, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun computeDrawerVisSig(): Int {
        var mask = 0
        if (BalgramConfig.isDrawerShowProfile()) mask = mask or (1 shl 0)
        if (BalgramConfig.isDrawerShowNewGroup()) mask = mask or (1 shl 1)
        if (BalgramConfig.isDrawerShowContacts()) mask = mask or (1 shl 2)
        if (BalgramConfig.isDrawerShowCalls()) mask = mask or (1 shl 3)
        if (BalgramConfig.isDrawerShowSaved()) mask = mask or (1 shl 4)
        if (BalgramConfig.isDrawerShowSettings()) mask = mask or (1 shl 5)
        if (BalgramConfig.isDrawerShowInvite()) mask = mask or (1 shl 6)
        if (BalgramConfig.isDrawerShowFeatures()) mask = mask or (1 shl 7)
        if (BalgramConfig.isDrawerShowBalgram()) mask = mask or (1 shl 8)
        if (BalgramConfig.isDrawerShowThemeToggle()) mask = mask or (1 shl 9)
        if (BalgramConfig.isDrawerShowAccountSwitch()) mask = mask or (1 shl 10)
        return mask
    }

    private fun applyDrawerItemVisibility() {
        var anyRegularVisible = false
        var balgramVisible = false
        for (i in 0 until menuRows.size) {
            val refs = menuRows[i]
            val visible = when (refs.key) {
                "profile" -> BalgramConfig.isDrawerShowProfile()
                "new_group" -> BalgramConfig.isDrawerShowNewGroup()
                "contacts" -> BalgramConfig.isDrawerShowContacts()
                "calls" -> BalgramConfig.isDrawerShowCalls()
                "saved" -> BalgramConfig.isDrawerShowSaved()
                "settings" -> BalgramConfig.isDrawerShowSettings()
                "invite" -> BalgramConfig.isDrawerShowInvite()
                "features" -> BalgramConfig.isDrawerShowFeatures()
                "balgram" -> BalgramConfig.isDrawerShowBalgram()
                else -> true
            }
            refs.root.visibility = if (visible) View.VISIBLE else View.GONE
            if (refs.key == "balgram") {
                balgramVisible = visible
            } else if (visible) {
                anyRegularVisible = true
            }
        }
        menuDivider.visibility = if (anyRegularVisible && balgramVisible) View.VISIBLE else View.GONE
        themeToggleView.visibility = if (BalgramConfig.isDrawerShowThemeToggle()) View.VISIBLE else View.GONE
        val showAccSwitch = BalgramConfig.isDrawerShowAccountSwitch()
        expandArrowView.visibility = if (showAccSwitch) View.VISIBLE else View.GONE
        if (!showAccSwitch && accountsExpanded) {
            accountsExpanded = false
            accountsContainer.visibility = View.GONE
            expandArrowView.rotation = 0f
        }
    }

    fun setStatusBarInset(insetTop: Int) {
        if (insetTop > 0 && insetTop != topStatusBarInset) {
            topStatusBarInset = insetTop
            updateHeaderPadding()
        }
    }

    private fun updateHeaderPadding() {
        @Suppress("DEPRECATION")
        val statusTop = maxOf(topStatusBarInset, AndroidUtilities.statusBarHeight)
        if (statusTop == lastAppliedHeaderTop) return
        lastAppliedHeaderTop = statusTop
        headerLayout.setPadding(
            AndroidUtilities.dp(16f),
            statusTop + AndroidUtilities.dp(16f),
            AndroidUtilities.dp(12f),
            AndroidUtilities.dp(14f)
        )
    }

    private fun toggleDayNight() {
        val currentDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
        val nextMode = if (currentDark) BalgramConfig.PureThemeMode.WHITE else BalgramConfig.PureThemeMode.BLACK
        BalgramConfig.setPureThemeMode(nextMode)
        PureThemeManager.applyChanges(hostFragment.parentActivity ?: context, rebuildAll = false)
        refresh(force = true)
    }

    fun refreshIfNeeded() {
        refresh(force = false)
    }

    fun refresh(force: Boolean = true) {
        updateHeaderPadding()

        val palette = PureThemeManager.getActivePalette()
        val drawerBg = palette?.surface ?: Theme.getColor(Theme.key_windowBackgroundWhite)
        val headerBg = palette?.accent ?: Theme.getColor(Theme.key_actionBarDefault)
        val headerFg = palette?.onAccent ?: Theme.getColor(Theme.key_actionBarDefaultTitle)
        val headerSubFg = PureThemePalette.withAlpha(headerFg, 0xCC)
        val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
        val textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
        val iconColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon)
        val accent = PureThemeManager.getEffectiveAccentColor()
        val dividerColor = Theme.getColor(Theme.key_divider)
        val actualHeaderBg = if (isDark) (palette?.surfaceElevated ?: headerBg) else headerBg
        val actualHeaderFg = if (isDark) (palette?.textPrimary ?: headerFg) else headerFg
        val actualHeaderSub = if (isDark) (palette?.textSecondary ?: headerSubFg) else headerSubFg
        val hidePhone = BalgramConfig.isAyuHidePhoneNumber()
        val isRussian = BalgramLocale.isRussian()
        val account = UserConfig.selectedAccount
        val user = UserConfig.getInstance(account).currentUser
        val userId = user?.id ?: 0L
        val photoId = user?.photo?.photo_id ?: 0L

        var sig = 17
        sig = 31 * sig + drawerBg
        sig = 31 * sig + actualHeaderBg
        sig = 31 * sig + actualHeaderFg
        sig = 31 * sig + textPrimary
        sig = 31 * sig + iconColor
        sig = 31 * sig + accent
        sig = 31 * sig + dividerColor
        sig = 31 * sig + (if (isDark) 1 else 0)
        sig = 31 * sig + (if (hidePhone) 1 else 0)
        sig = 31 * sig + (if (isRussian) 1 else 0)
        sig = 31 * sig + account
        sig = 31 * sig + userId.hashCode()
        sig = 31 * sig + photoId.hashCode()

        val visSig = computeDrawerVisSig()
        if (!force && sig == lastThemeSignature && visSig == lastDrawerVisSig) {
            return
        }
        if (force || visSig != lastDrawerVisSig) {
            lastDrawerVisSig = visSig
            applyDrawerItemVisibility()
        }
        val themeChanged = (sig != lastThemeSignature)
        lastThemeSignature = sig

        if (themeChanged || force) {
            setBackgroundColor(drawerBg)
            rootContainer.setBackgroundColor(drawerBg)
            headerLayout.setBackgroundColor(actualHeaderBg)
            nameView.setTextColor(actualHeaderFg)
            phoneView.setTextColor(actualHeaderSub)
            expandArrowView.setColorFilter(actualHeaderFg)
            themeToggleView.setImageResource(if (isDark) R.drawable.ic_balgram_sun else R.drawable.ic_balgram_moon)
            themeToggleView.setColorFilter(actualHeaderFg)
            menuDivider.setBackgroundColor(dividerColor)

            for (i in 0 until menuRows.size) {
                val refs = menuRows[i]
                refs.icon.setColorFilter(if (refs.isAccent) accent else iconColor)
                refs.label.setTextColor(if (refs.isAccent) accent else textPrimary)
                refs.label.text = BalgramLocale.tr(refs.titleRu, refs.titleEn)
            }
            accountsDirty = true
        }

        if (user != null) {
            if (userId != lastBoundUserId || photoId != lastBoundPhotoId || force) {
                lastBoundUserId = userId
                lastBoundPhotoId = photoId
                avatarView.setForUserOrChat(user, AvatarDrawable(user))
            }
            val formattedName = ContactsController.formatName(user.first_name, user.last_name)
            if (formattedName != lastBoundName) {
                lastBoundName = formattedName
                nameView.text = formattedName
            }
            val rawPhone = user.phone?.takeIf { it.isNotEmpty() }?.let { PhoneFormat.getInstance().format("+$it") } ?: ""
            val masked = if (rawPhone.isNotEmpty()) AyuMessageManager.maskPhoneNumber(rawPhone) else ""
            if (masked != lastBoundPhone) {
                lastBoundPhone = masked
                phoneView.text = masked
            }
        } else {
            if (lastBoundName != "Telegram") {
                lastBoundName = "Telegram"
                nameView.text = "Telegram"
            }
            if (lastBoundPhone.isNotEmpty()) {
                lastBoundPhone = ""
                phoneView.text = ""
            }
        }

        if (accountsExpanded) {
            rebuildAccounts()
        }
    }

    private fun rebuildAccounts() {
        accountsDirty = false
        accountsContainer.removeAllViews()

        val textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
        val accent = PureThemeManager.getEffectiveAccentColor()
        val dividerColor = Theme.getColor(Theme.key_divider)
        val currentAcc = UserConfig.selectedAccount

        for (i in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val uc = UserConfig.getInstance(i)
            if (!uc.isClientActivated) continue
            val u = uc.currentUser ?: continue
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
                background = Theme.getSelectorDrawable(false)
                setOnClickListener {
                    onCloseDrawer(false)
                    if (i != currentAcc) {
                        (hostFragment.parentActivity as? LaunchActivity)?.switchToAccount(i, true)
                    }
                }
            }
            val av = BackupImageView(context).apply {
                setRoundRadius(AndroidUtilities.dp(17f))
                setForUserOrChat(u, AvatarDrawable(u))
            }
            row.addView(av, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            })
            val label = TextView(context).apply {
                text = ContactsController.formatName(u.first_name, u.last_name).ifBlank { BalgramLocale.trFmt("Аккаунт %d", "Account %d", i + 1) }
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                typeface = if (i == currentAcc) AndroidUtilities.bold() else Typeface.DEFAULT
                setTextColor(textPrimary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (i == currentAcc) {
                row.addView(TextView(context).apply {
                    text = "✓"
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                    typeface = AndroidUtilities.bold()
                    setTextColor(accent)
                })
            }
            accountsContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        val addRefs = createMenuItem("add_account", R.drawable.msg_add, "Добавить аккаунт", "Add Account", isAccent = false) {
            onCloseDrawer(false)
            hostFragment.presentFragment(LoginActivity())
        }
        addRefs.icon.setColorFilter(accent)
        addRefs.label.setTextColor(textPrimary)
        accountsContainer.addView(addRefs.root, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        accountsContainer.addView(
            View(context).apply { setBackgroundColor(dividerColor) },
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1)
        )
    }

    private fun createMenuItem(
        key: String,
        iconRes: Int,
        titleRu: String,
        titleEn: String,
        isAccent: Boolean,
        onClick: () -> Unit
    ): MenuRowRefs {
        val icon = ImageView(context).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        val label = TextView(context).apply {
            text = BalgramLocale.tr(titleRu, titleEn)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            typeface = AndroidUtilities.bold()
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = AndroidUtilities.dp(48f)
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(10f), AndroidUtilities.dp(18f), AndroidUtilities.dp(10f))
            background = Theme.getSelectorDrawable(false)
            setOnClickListener { onClick() }
            addView(icon, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
                rightMargin = AndroidUtilities.dp(22f)
            })
            addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        return MenuRowRefs(key, root, icon, label, isAccent, titleRu, titleEn)
    }
}

/**
 * Custom DrawerLayout wrapper tuned for smooth 60/120fps Old Classic drawer motion:
 * 1. Never draws a dark status bar scrim.
 * 2. Promotes drawer & content views to LAYER_TYPE_HARDWARE strictly while moving.
 * 3. Protects left-edge swipes from being stolen by ViewPagerFixed / FilterTabsView / RecyclerListView.
 * 4. Forwards WindowInsets cleanly to both contentView and drawerView without forcing layout thrashing.
 */
class ClassicDrawerLayout(context: Context) : DrawerLayout(context) {
    internal var contentChild: View? = null
    internal var drawerChild: ClassicDrawerView? = null
    private val edgeTouchPx: Int = AndroidUtilities.dp(28f)
    private var edgeDown = false
    private var lastInsetTop = 0
    internal var lastDrawerState: Int = STATE_IDLE
    private var hwLayersActive = false

    init {
        fitsSystemWindows = false
        setStatusBarBackground(null)
        setStatusBarBackgroundColor(Color.TRANSPARENT)
        setScrimColor(0x55000000)
    }

    fun bindChildren(content: View, drawer: ClassicDrawerView) {
        contentChild = content
        drawerChild = drawer
    }

    internal fun setHardwareLayers(enabled: Boolean) {
        if (hwLayersActive == enabled) return
        hwLayersActive = enabled
        val type = if (enabled) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE
        drawerChild?.setLayerType(type, null)
        contentChild?.setLayerType(type, null)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ClassicDrawerHelper.syncLockState(this)
        if (lastInsetTop == 0) {
            ViewCompat.requestApplyInsets(this)
        }
    }

    override fun onDetachedFromWindow() {
        setHardwareLayers(false)
        edgeDown = false
        super.onDetachedFromWindow()
    }

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept && edgeDown && PureUiStyleHelper.isOldClassic()) {
            // Left-edge swipe belongs exclusively to the Old Classic side drawer
            return
        }
        super.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!PureUiStyleHelper.isOldClassic()) {
            edgeDown = false
            return false
        }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                edgeDown = ev.x <= edgeTouchPx
                if (getDrawerLockMode(GravityCompat.START) != LOCK_MODE_UNLOCKED) {
                    setDrawerLockMode(LOCK_MODE_UNLOCKED, GravityCompat.START)
                }
                if (edgeDown) {
                    super.requestDisallowInterceptTouchEvent(false)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                edgeDown = false
            }
        }
        return try {
            super.onInterceptTouchEvent(ev)
        } catch (_: Throwable) {
            false
        }
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!PureUiStyleHelper.isOldClassic()) {
            edgeDown = false
            return false
        }
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            edgeDown = false
        }
        return try {
            super.onTouchEvent(ev)
        } catch (_: Throwable) {
            false
        }
    }

    fun forwardWindowInsets(insets: WindowInsetsCompat): WindowInsetsCompat {
        val sysTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        if (sysTop > 0) {
            lastInsetTop = sysTop
        }
        drawerChild?.setStatusBarInset(sysTop)
        contentChild?.let { ViewCompat.dispatchApplyWindowInsets(it, insets) }
        drawerChild?.let { ViewCompat.dispatchApplyWindowInsets(it, insets) }
        return WindowInsetsCompat.CONSUMED
    }
}

/**
 * Lightweight bridge allowing DialogsActivity, MainTabsActivity, and ActionBarLayout to coordinate
 * the Old Classic side drawer reliably across fragment pushes, pops, theme changes, and returns.
 */
object ClassicDrawerHelper {
    private var drawerRef: WeakReference<DrawerLayout>? = null
    private var drawerViewRef: WeakReference<ClassicDrawerView>? = null

    @JvmStatic
    fun isDrawerLayout(view: View?): Boolean = view is ClassicDrawerLayout

    @JvmStatic
    fun isDrawerOpen(): Boolean {
        val dl = drawerRef?.get() ?: return false
        return dl.isDrawerOpen(GravityCompat.START) || dl.isDrawerVisible(GravityCompat.START)
    }

    @JvmStatic
    fun wrapIfNeeded(
        context: Context,
        hostFragment: BaseFragment,
        contentView: View
    ): DrawerLayout {
        val drawerLayout = ClassicDrawerLayout(context)
        val drawerView = ClassicDrawerView(context, hostFragment) { animated ->
            if (drawerLayout.isDrawerOpen(GravityCompat.START) || drawerLayout.isDrawerVisible(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START, animated)
            }
        }
        drawerLayout.bindChildren(contentView, drawerView)
        drawerLayout.addView(
            contentView,
            DrawerLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        drawerLayout.addView(
            drawerView,
            DrawerLayout.LayoutParams(AndroidUtilities.dp(300f), ViewGroup.LayoutParams.MATCH_PARENT, GravityCompat.START)
        )

        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout) { _, insets ->
            drawerLayout.forwardWindowInsets(insets)
        }

        drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerStateChanged(newState: Int) {
                drawerLayout.lastDrawerState = newState
                val moving = newState == DrawerLayout.STATE_DRAGGING || newState == DrawerLayout.STATE_SETTLING
                drawerLayout.setHardwareLayers(moving)
                if (newState == DrawerLayout.STATE_IDLE && PureUiStyleHelper.isOldClassic()) {
                    if (drawerLayout.getDrawerLockMode(GravityCompat.START) != DrawerLayout.LOCK_MODE_UNLOCKED) {
                        drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED, GravityCompat.START)
                    }
                }
            }

            override fun onDrawerOpened(drawerViewObj: View) {
                drawerView.requestFocus()
            }

            override fun onDrawerClosed(drawerViewObj: View) {
                drawerView.clearFocus()
                if (PureUiStyleHelper.isOldClassic()) {
                    drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED, GravityCompat.START)
                }
            }
        })
        drawerRef = WeakReference(drawerLayout)
        drawerViewRef = WeakReference(drawerView)
        syncLockState(drawerLayout)
        return drawerLayout
    }

    private fun resolveDrawerLayout(anchorView: View?): DrawerLayout? {
        var current = anchorView
        while (current != null) {
            if (current is DrawerLayout) {
                drawerRef = WeakReference(current)
                return current
            }
            current = current.parent as? View
        }
        return drawerRef?.get()
    }

    private fun resolveDrawerView(dl: DrawerLayout): ClassicDrawerView? {
        val cached = drawerViewRef?.get()
        if (cached != null && cached.parent === dl) return cached
        for (i in 0 until dl.childCount) {
            val child = dl.getChildAt(i)
            if (child is ClassicDrawerView) {
                drawerViewRef = WeakReference(child)
                return child
            }
        }
        return null
    }

    @JvmStatic
    fun refresh() {
        val dl = drawerRef?.get() ?: return
        resolveDrawerView(dl)?.refresh(force = true)
    }

    @JvmStatic
    fun syncLockState() {
        syncLockState(null)
    }

    @JvmStatic
    fun syncLockState(anchorView: View?) {
        val dl = resolveDrawerLayout(anchorView) ?: return
        val dv = resolveDrawerView(dl)
        if (PureUiStyleHelper.isOldClassic()) {
            if (dl.getDrawerLockMode(GravityCompat.START) != DrawerLayout.LOCK_MODE_UNLOCKED) {
                dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
                dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED, GravityCompat.START)
            }
            if (dv != null && dl.isDrawerOpen(dv) && !dl.isDrawerVisible(dv)) {
                dl.closeDrawer(dv, false)
            }
            dv?.refreshIfNeeded()
        } else {
            if (dl.isDrawerOpen(GravityCompat.START)) {
                dl.closeDrawer(GravityCompat.START, false)
            }
            if (dl.getDrawerLockMode(GravityCompat.START) != DrawerLayout.LOCK_MODE_LOCKED_CLOSED) {
                dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
                dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED, GravityCompat.START)
            }
        }
    }

    @JvmStatic
    fun openDrawer(): Boolean = openDrawer(null)

    @JvmStatic
    fun openDrawer(anchorView: View?): Boolean {
        val dl = resolveDrawerLayout(anchorView) ?: return false
        if (!PureUiStyleHelper.isOldClassic()) return false
        val dv = resolveDrawerView(dl) ?: return false

        dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
        dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED, GravityCompat.START)
        // Only apply lightweight style/text updates if signature changed; zero requestLayout on open!
        dv.refreshIfNeeded()

        if (dl.isDrawerOpen(dv) && dl.isDrawerVisible(dv)) {
            dl.closeDrawer(dv, true)
        } else {
            if (dl.isDrawerOpen(dv)) {
                dl.closeDrawer(dv, false)
            }
            if (dl is ClassicDrawerLayout) {
                dl.setHardwareLayers(true)
            }
            dl.openDrawer(dv, true)
            dl.postDelayed({
                if (PureUiStyleHelper.isOldClassic() &&
                    dl.isAttachedToWindow &&
                    !dl.isDrawerVisible(dv) &&
                    !dl.isDrawerOpen(dv) &&
                    (dl !is ClassicDrawerLayout || dl.lastDrawerState == DrawerLayout.STATE_IDLE)
                ) {
                    dl.openDrawer(dv, false)
                }
            }, 90L)
        }
        return true
    }

    @JvmStatic
    fun restoreHamburgerButton(actionBar: ActionBar?) {
        if (actionBar == null || !PureUiStyleHelper.isOldClassic()) return
        val backBtn = actionBar.backButtonImageView ?: return
        if (backBtn.drawable !is MenuDrawable) {
            actionBar.setBackButtonDrawable(MenuDrawable())
        }
        if (backBtn.visibility != View.VISIBLE) {
            backBtn.visibility = View.VISIBLE
        }
        if (backBtn.alpha != 1f) {
            backBtn.alpha = 1f
        }
        if (!backBtn.isEnabled) backBtn.isEnabled = true
        if (!backBtn.isClickable) backBtn.isClickable = true
        val iconColor = Theme.getColor(Theme.key_actionBarDefaultIcon)
        (backBtn.drawable as? MenuDrawable)?.setIconColor(iconColor)
        backBtn.setColorFilter(iconColor)
    }

    @JvmStatic
    fun refreshDrawer() {
        val dl = drawerRef?.get()
        if (dl != null) {
            resolveDrawerView(dl)?.refresh(force = true)
        } else {
            drawerViewRef?.get()?.refresh(force = true)
        }
    }
}
