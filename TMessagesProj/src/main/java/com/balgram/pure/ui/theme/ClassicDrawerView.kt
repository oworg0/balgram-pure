package com.balgram.pure.ui.theme

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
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

/**
 * Classic Telegram-style side navigation drawer for Old Classic mode.
 * Reads AyuMessageManager.maskPhoneNumber(...) without modifying any AyuGram logic.
 */
class ClassicDrawerView(
    context: Context,
    private val hostFragment: BaseFragment,
    private val onCloseDrawer: (animated: Boolean) -> Unit
) : ScrollView(context) {

    private val rootContainer: LinearLayout
    private val headerLayout: FrameLayout
    private val avatarView: BackupImageView
    private val nameView: TextView
    private val phoneView: TextView
    private val themeToggleView: TextView
    private val expandArrowView: ImageView
    private val accountsContainer: LinearLayout
    private val menuContainer: LinearLayout

    private var accountsExpanded = false
    private var topStatusBarInset = 0

    init {
        isVerticalScrollBarEnabled = false
        isFillViewport = true
        isFocusableInTouchMode = true

        rootContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        addView(rootContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))

        // Header with dynamic status bar top padding
        headerLayout = FrameLayout(context).apply {
            setOnClickListener {
                accountsExpanded = !accountsExpanded
                rebuildAccounts()
                expandArrowView.rotation = if (accountsExpanded) 180f else 0f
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
            setRoundRadius(AndroidUtilities.dp(32f))
        }
        headerLayout.addView(avatarView, LayoutHelper.createFrame(62, 62, Gravity.START or Gravity.TOP))

        themeToggleView = TextView(context).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            setOnClickListener {
                toggleDayNight()
            }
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
        headerLayout.addView(infoCol, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), Gravity.BOTTOM, 0f, 76f, 40f, 0f))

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
        rootContainer.addView(menuContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                onCloseDrawer(true)
                return@setOnKeyListener true
            }
            false
        }

        refresh()
    }

    fun setStatusBarInset(insetTop: Int) {
        if (insetTop > 0 && insetTop != topStatusBarInset) {
            topStatusBarInset = insetTop
            updateHeaderPadding()
        }
    }

    private fun updateHeaderPadding() {
        val statusTop = maxOf(topStatusBarInset, AndroidUtilities.statusBarHeight)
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
        refresh()
    }

    fun refresh() {
        updateHeaderPadding()
        val palette = PureThemeManager.getActivePalette()
        val drawerBg = palette?.surface ?: Theme.getColor(Theme.key_windowBackgroundWhite)
        val headerBg = palette?.accent ?: Theme.getColor(Theme.key_actionBarDefault)
        val headerFg = palette?.onAccent ?: Theme.getColor(Theme.key_actionBarDefaultTitle)
        val headerSubFg = PureThemePalette.withAlpha(headerFg, 0xCC)
        val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()

        setBackgroundColor(drawerBg)
        rootContainer.setBackgroundColor(drawerBg)
        headerLayout.setBackgroundColor(if (isDark) (palette?.surfaceElevated ?: headerBg) else headerBg)

        val actualHeaderFg = if (isDark) (palette?.textPrimary ?: headerFg) else headerFg
        val actualHeaderSub = if (isDark) (palette?.textSecondary ?: headerSubFg) else headerSubFg
        nameView.setTextColor(actualHeaderFg)
        phoneView.setTextColor(actualHeaderSub)
        expandArrowView.setColorFilter(actualHeaderFg)
        themeToggleView.text = if (isDark) "☀" else "☾"
        themeToggleView.setTextColor(actualHeaderFg)

        val account = UserConfig.selectedAccount
        val user = UserConfig.getInstance(account).currentUser
        if (user != null) {
            val avatarDrawable = AvatarDrawable(user)
            avatarView.setForUserOrChat(user, avatarDrawable)
            nameView.text = ContactsController.formatName(user.first_name, user.last_name)
            val rawPhone = user.phone?.takeIf { it.isNotEmpty() }?.let { PhoneFormat.getInstance().format("+$it") } ?: ""
            phoneView.text = if (rawPhone.isNotEmpty()) AyuMessageManager.maskPhoneNumber(rawPhone) else ""
        } else {
            nameView.text = "Telegram"
            phoneView.text = ""
        }

        rebuildAccounts()
        rebuildMenu()
    }

    private fun rebuildAccounts() {
        accountsContainer.removeAllViews()
        accountsContainer.visibility = if (accountsExpanded) View.VISIBLE else View.GONE
        if (!accountsExpanded) return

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
                setRoundRadius(AndroidUtilities.dp(18f))
                setForUserOrChat(u, AvatarDrawable(u))
            }
            row.addView(av, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            })
            val label = TextView(context).apply {
                text = ContactsController.formatName(u.first_name, u.last_name)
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

        val addRow = createMenuItem(
            iconRes = R.drawable.msg_add,
            title = "Добавить аккаунт",
            iconColor = accent,
            textColor = textPrimary
        ) {
            onCloseDrawer(false)
            hostFragment.presentFragment(LoginActivity())
        }
        accountsContainer.addView(addRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        accountsContainer.addView(View(context).apply { setBackgroundColor(dividerColor) }, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1))
    }

    private fun rebuildMenu() {
        menuContainer.removeAllViews()
        val textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
        val iconColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon)
        val accent = PureThemeManager.getEffectiveAccentColor()
        val dividerColor = Theme.getColor(Theme.key_divider)
        val currentAcc = UserConfig.selectedAccount
        val selfId = UserConfig.getInstance(currentAcc).clientUserId

        val items: List<Triple<Int, String, () -> Unit>> = listOf(
            Triple(R.drawable.msg_openprofile, "Мой профиль") {
                val args = Bundle().apply { putLong("user_id", selfId) }
                hostFragment.presentFragment(ProfileActivity(args))
            },
            Triple(R.drawable.msg_groups, "Новая группа") {
                hostFragment.presentFragment(GroupCreateActivity(Bundle()))
            },
            Triple(R.drawable.msg_contacts, "Контакты") {
                hostFragment.presentFragment(ContactsActivity(Bundle()))
            },
            Triple(R.drawable.msg_calls, "Звонки") {
                hostFragment.presentFragment(CallLogActivity())
            },
            Triple(R.drawable.msg_saved, "Избранное") {
                val args = Bundle().apply { putLong("user_id", selfId) }
                hostFragment.presentFragment(ChatActivity(args))
            },
            Triple(R.drawable.msg_settings, "Настройки") {
                hostFragment.presentFragment(SettingsActivity())
            },
            Triple(R.drawable.msg_contact_add, "Пригласить друзей") {
                hostFragment.presentFragment(InviteContactsActivity())
            },
            Triple(R.drawable.msg_help, "Возможности Telegram") {
                Browser.openUrl(context, "https://telegram.org/faq")
            }
        )

        for ((icon, title, action) in items) {
            val row = createMenuItem(icon, title, iconColor, textPrimary) {
                onCloseDrawer(false)
                action()
            }
            menuContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        val divider = View(context).apply { setBackgroundColor(dividerColor) }
        val divLp = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0f, 6f, 0f, 6f)
        menuContainer.addView(divider, divLp)

        val pureRow = createMenuItem(R.drawable.msg_palette, "balGram Pure", accent, accent) {
            onCloseDrawer(false)
            hostFragment.presentFragment(BalgramPureSettingsActivity())
        }
        menuContainer.addView(pureRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun createMenuItem(
        iconRes: Int,
        title: String,
        iconColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = AndroidUtilities.dp(48f)
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(10f), AndroidUtilities.dp(18f), AndroidUtilities.dp(10f))
            background = Theme.getSelectorDrawable(false)
            setOnClickListener { onClick() }

            addView(ImageView(context).apply {
                setImageResource(iconRes)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(iconColor)
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
                rightMargin = AndroidUtilities.dp(22f)
            })

            addView(TextView(context).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                typeface = AndroidUtilities.bold()
                setTextColor(textColor)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }
}

/**
 * Custom DrawerLayout wrapper that:
 * 1. Never draws a dark status bar scrim over the light theme.
 * 2. Properly forwards WindowInsets to BOTH contentView and drawerView.
 * 3. Guarantees drawer unlock and resets stale half-open state on re-attach after returning from ChatActivity.
 */
class ClassicDrawerLayout(context: Context) : DrawerLayout(context) {
    init {
        fitsSystemWindows = false
        setStatusBarBackground(null)
        setStatusBarBackgroundColor(Color.TRANSPARENT)
        setScrimColor(0x66000000)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ClassicDrawerHelper.syncLockState(this)
    }
}

/**
 * Lightweight bridge allowing DialogsActivity, MainTabsActivity, and ActionBarLayout to coordinate
 * the Old Classic side drawer reliably across fragment pushes, pops, theme changes, and returns.
 */
object ClassicDrawerHelper {
    private var drawerRef: java.lang.ref.WeakReference<DrawerLayout>? = null
    private var drawerViewRef: java.lang.ref.WeakReference<ClassicDrawerView>? = null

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
        drawerLayout.addView(
            contentView,
            DrawerLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        drawerLayout.addView(
            drawerView,
            DrawerLayout.LayoutParams(AndroidUtilities.dp(300f), ViewGroup.LayoutParams.MATCH_PARENT, GravityCompat.START)
        )

        // Forward window insets to both contentView (ViewPagerActivity) and drawerView (statusBarHeight padding)
        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout) { _, insets ->
            val sysTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            drawerView.setStatusBarInset(sysTop)
            ViewCompat.dispatchApplyWindowInsets(contentView, insets)
            ViewCompat.dispatchApplyWindowInsets(drawerView, insets)
            WindowInsetsCompat.CONSUMED
        }

        drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerViewObj: View) {
                drawerView.refresh()
                drawerView.requestFocus()
            }

            override fun onDrawerClosed(drawerViewObj: View) {
                drawerView.clearFocus()
                if (PureUiStyleHelper.isOldClassic()) {
                    drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
                }
            }
        })
        drawerRef = java.lang.ref.WeakReference(drawerLayout)
        drawerViewRef = java.lang.ref.WeakReference(drawerView)
        syncLockState(drawerLayout)
        return drawerLayout
    }

    private fun resolveDrawerLayout(anchorView: View?): DrawerLayout? {
        var current = anchorView
        while (current != null) {
            if (current is DrawerLayout) {
                drawerRef = java.lang.ref.WeakReference(current)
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
                drawerViewRef = java.lang.ref.WeakReference(child)
                return child
            }
        }
        return null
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
            dl.setStatusBarBackground(null)
            dl.setStatusBarBackgroundColor(Color.TRANSPARENT)
            dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            // Clear stale half-open/invisible-open state left after ActionBarLayout detach/reattach
            if (dv != null && dl.isDrawerOpen(dv) && !dl.isDrawerVisible(dv)) {
                dl.closeDrawer(dv, false)
            }
            dv?.refresh()
        } else {
            if (dl.isDrawerOpen(GravityCompat.START)) {
                dl.closeDrawer(GravityCompat.START, false)
            }
            dl.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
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
        dv.refresh()
        // Never call bringChildToFront on DrawerLayout children — it breaks ViewDragHelper/child layout!
        if (dl.isDrawerOpen(dv) && dl.isDrawerVisible(dv)) {
            dl.closeDrawer(dv, true)
        } else {
            if (dl.isDrawerOpen(dv)) {
                dl.closeDrawer(dv, false)
            }
            dl.openDrawer(dv, true)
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
        backBtn.visibility = View.VISIBLE
        backBtn.alpha = 1f
        backBtn.isEnabled = true
        backBtn.isClickable = true
        val iconColor = Theme.getColor(Theme.key_actionBarDefaultIcon)
        (backBtn.drawable as? MenuDrawable)?.setIconColor(iconColor)
        backBtn.setColorFilter(iconColor)
    }

    @JvmStatic
    fun refreshDrawer() {
        val dl = drawerRef?.get()
        if (dl != null) {
            resolveDrawerView(dl)?.refresh()
        } else {
            drawerViewRef?.get()?.refresh()
        }
    }
}
