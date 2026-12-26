package com.balgram.pure.speech

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.ai.BalgramAiSheetHelper
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import java.lang.ref.WeakReference

/**
 * Displays a compact floating "Стоп" pill inside ChatActivity's content container
 * while BalgramTtsManager is speaking a message, and auto-hides on stop/finish/pause.
 */
object BalgramTtsSheetHelper : BalgramTtsManager.StateListener {

    private var activeBannerRef: WeakReference<LinearLayout>? = null
    private var activeParentRef: WeakReference<FrameLayout>? = null
    private var listenerRegistered = false

    @JvmStatic
    fun buildMessageKey(msg: MessageObject?): String {
        if (msg == null) return ""
        return "${msg.dialogId}_${msg.id}"
    }

    @JvmStatic
    fun toggleSpeakMessage(
        fragment: BaseFragment?,
        hostContainer: FrameLayout?,
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages?
    ) {
        val context = fragment?.parentActivity ?: return
        val msg = messageObject ?: return
        val key = buildMessageKey(msg)

        if (BalgramTtsManager.isSpeakingMessage(key)) {
            BalgramTtsManager.stop()
            removeBanner()
            return
        }

        val text = BalgramAiSheetHelper.getMessageText(msg, groupedMessages)
        if (text.isEmpty()) {
            Toast.makeText(
                context,
                BalgramLocale.tr("В сообщении нет текста для озвучки", "No text to read aloud"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        ensureListener()
        if (hostContainer != null) {
            showBanner(context, hostContainer, text)
        }

        BalgramTtsManager.speakMessage(context, key, text) { err ->
            removeBanner()
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
        }
    }

    @JvmStatic
    fun stopAndHide() {
        BalgramTtsManager.stop()
        removeBanner()
    }

    private fun ensureListener() {
        if (!listenerRegistered) {
            listenerRegistered = true
            BalgramTtsManager.addListener(this)
        }
    }

    override fun onTtsStateChanged(isSpeaking: Boolean, messageKey: String?) {
        if (!isSpeaking || messageKey == "__tts_sample__") {
            removeBanner()
        }
    }

    private fun showBanner(context: Context, host: FrameLayout, text: String) {
        removeBanner()

        val accent = BalgramSettingsUi.accentColor()
        val isDark = BalgramSettingsUi.isDark()
        val surface = BalgramSettingsUi.elevatedSurfaceColor()
        val fg = BalgramSettingsUi.textPrimary()
        val danger = BalgramSettingsUi.dangerColor()

        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = PureDrawableFactory.createStrokeRoundedRect(
                surface,
                PureThemePalette.withAlpha(fg, if (isDark) 0x20 else 0x16),
                1f,
                22f
            )
            elevation = AndroidUtilities.dp(6f).toFloat()
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                BalgramTtsManager.stop()
                removeBanner()
            }
        }

        pill.addView(ImageView(context).apply {
            setImageResource(R.drawable.msg_voice_speaker)
            setColorFilter(accent)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }, LinearLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f)).apply {
            rightMargin = AndroidUtilities.dp(8f)
        })

        val preview = text.replace('\n', ' ').trim().take(48)
        pill.addView(TextView(context).apply {
            this.text = if (preview.isNotEmpty()) {
                BalgramLocale.tr("Озвучивается: $preview", "Speaking: $preview")
            } else {
                BalgramLocale.tr("Озвучивается…", "Speaking…")
            }
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(fg)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = AndroidUtilities.dp(10f)
        })

        val stopBtn = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = PureDrawableFactory.createPill(
                PureThemePalette.withAlpha(danger, if (isDark) 0x2C else 0x1A),
                14f
            )
            setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(5f), AndroidUtilities.dp(10f), AndroidUtilities.dp(5f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.msg_pollstop)
                setColorFilter(danger)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(13f), AndroidUtilities.dp(13f)).apply {
                rightMargin = AndroidUtilities.dp(4f)
            })
            addView(TextView(context).apply {
                this.text = BalgramLocale.tr("Стоп", "Stop")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(danger)
            })
        }
        pill.addView(stopBtn)

        @Suppress("DEPRECATION")
        val topMargin = AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight() + AndroidUtilities.dp(14f)
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            leftMargin = AndroidUtilities.dp(14f)
            rightMargin = AndroidUtilities.dp(14f)
            this.topMargin = topMargin
        }
        host.addView(pill, lp)
        activeBannerRef = WeakReference(pill)
        activeParentRef = WeakReference(host)
    }

    private fun removeBanner() {
        val banner = activeBannerRef?.get()
        val parent = activeParentRef?.get()
        activeBannerRef = null
        activeParentRef = null
        if (banner != null) {
            try {
                (banner.parent as? ViewGroup ?: parent)?.removeView(banner)
            } catch (_: Throwable) {
            }
        }
    }
}
