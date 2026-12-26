package com.balgram.pure.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.data.ayu.AyuMessageManager
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessageObject
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reusable dialogs for AyuGram: color picker with HEX input & preview,
 * edit history viewer, read date / deleted info dialog, alpha picker, and bot account selector.
 */
object AyuDialogs {

    private val PRESET_COLORS = intArrayOf(
        0xFFFF5252.toInt(), // Red
        0xFFFF7043.toInt(), // Deep Orange
        0xFFFFA726.toInt(), // Orange
        0xFFFFCA28.toInt(), // Amber
        0xFF66BB6A.toInt(), // Green
        0xFF10B981.toInt(), // Emerald
        0xFF26A69A.toInt(), // Teal
        0xFF29B6F6.toInt(), // Light Blue
        0xFF5C6BC0.toInt(), // Indigo
        0xFFAB47BC.toInt(), // Purple
        0xFFEC407A.toInt(), // Pink
        0xFF90A4AE.toInt()  // Blue Grey
    )

    @JvmStatic
    fun formatHexColor(color: Int): String = String.format(Locale.US, "#%06X", 0xFFFFFF and color)

    @JvmStatic
    fun showColorPickerDialog(context: Context, initialColor: Int, onSelected: (Int) -> Unit) {
        val selectedColor = intArrayOf(initialColor or (0xFF shl 24))
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = AndroidUtilities.dp(20f)
            setPadding(pad, AndroidUtilities.dp(12f), pad, AndroidUtilities.dp(8f))
        }

        // Live preview card
        val previewBox = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val p = AndroidUtilities.dp(12f)
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                cornerRadius = AndroidUtilities.dp(12f).toFloat()
                setColor(Theme.getColor(Theme.key_windowBackgroundGray))
            }
        }
        val swatchPreview = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(selectedColor[0])
            }
        }
        val previewText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            text = BalgramLocale.tr("удалено  12:34", "deleted  12:34")
            setTextColor(selectedColor[0])
        }
        val trashIconPreview = View(context).apply {
            background = AyuMessageManager.DeletedTrashDrawable(AndroidUtilities.dp(18f), selectedColor[0])
        }
        previewBox.addView(swatchPreview, LinearLayout.LayoutParams(AndroidUtilities.dp(28f), AndroidUtilities.dp(28f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })
        previewBox.addView(previewText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        previewBox.addView(trashIconPreview, LinearLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f)))
        container.addView(previewBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = AndroidUtilities.dp(14f)
        })

        // HEX input
        val hexInput = EditText(context).apply {
            hint = "#FF5252"
            setSingleLine(true)
            setText(formatHexColor(selectedColor[0]))
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
            filters = arrayOf(InputFilter.LengthFilter(9))
        }
        val hexError = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(0xFFFF5252.toInt())
            visibility = View.GONE
            text = BalgramLocale.tr("Неверный HEX-формат (пример: #FF5252)", "Invalid HEX format (example: #FF5252)")
        }

        fun applyPreview(color: Int) {
            selectedColor[0] = color or (0xFF shl 24)
            (swatchPreview.background as? GradientDrawable)?.setColor(selectedColor[0])
            previewText.setTextColor(selectedColor[0])
            trashIconPreview.background = AyuMessageManager.DeletedTrashDrawable(AndroidUtilities.dp(18f), selectedColor[0])
        }

        // Preset rows (2 rows of 6)
        val perRow = 6
        var rowIndex = 0
        while (rowIndex < PRESET_COLORS.size) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (c in 0 until perRow) {
                val idx = rowIndex + c
                if (idx >= PRESET_COLORS.size) break
                val colorVal = PRESET_COLORS[idx]
                val dot = View(context).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(colorVal)
                        setStroke(AndroidUtilities.dp(1.5f), 0x33000000)
                    }
                    setOnClickListener {
                        applyPreview(colorVal)
                        hexInput.setText(formatHexColor(colorVal))
                        hexInput.setSelection(hexInput.text.length)
                        hexError.visibility = View.GONE
                    }
                }
                val lp = LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
                    setMargins(AndroidUtilities.dp(5f), AndroidUtilities.dp(5f), AndroidUtilities.dp(5f), AndroidUtilities.dp(5f))
                }
                row.addView(dot, lp)
            }
            container.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            rowIndex += perRow
        }

        val hexLabel = TextView(context).apply {
            text = BalgramLocale.tr("HEX-код цвета:", "HEX color code:")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(Theme.getColor(Theme.key_dialogTextGray2))
        }
        container.addView(hexLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(12f)
        })
        container.addView(hexInput, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(hexError, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        hexInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val raw = s?.toString()?.trim() ?: return
                val normalized = if (raw.startsWith("#")) raw else "#$raw"
                if (normalized.length == 7 || normalized.length == 9) {
                    try {
                        val parsed = Color.parseColor(normalized)
                        applyPreview(parsed)
                        hexError.visibility = View.GONE
                    } catch (_: Throwable) {
                        hexError.visibility = View.VISIBLE
                    }
                } else if (raw.isNotEmpty()) {
                    hexError.visibility = View.VISIBLE
                } else {
                    hexError.visibility = View.GONE
                }
            }
        })

        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Цвет метки удалённых", "Deleted label color"))
            .setView(container)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                onSelected(selectedColor[0])
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    @JvmStatic
    fun showDeletedAlphaDialog(context: Context, currentPercent: Int, onSelected: (Int) -> Unit) {
        val value = intArrayOf(currentPercent.coerceIn(30, 100))
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = AndroidUtilities.dp(20f)
            setPadding(pad, AndroidUtilities.dp(12f), pad, AndroidUtilities.dp(8f))
        }
        val label = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            gravity = Gravity.CENTER
            text = BalgramLocale.trFmt("Непрозрачность: %d%%", "Opacity: %d%%", value[0])
        }
        val previewBubble = TextView(context).apply {
            text = BalgramLocale.tr("Пример удалённого сообщения", "Sample deleted message")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            val p = AndroidUtilities.dp(12f)
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                cornerRadius = AndroidUtilities.dp(12f).toFloat()
                setColor(Theme.getColor(Theme.key_windowBackgroundGray))
            }
            alpha = value[0] / 100f
        }
        val seekBar = SeekBar(context).apply {
            max = 70 // 30..100
            progress = (value[0] - 30).coerceIn(0, 70)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val p = 30 + progress
                    value[0] = p
                    label.text = BalgramLocale.trFmt("Непрозрачность: %d%%", "Opacity: %d%%", p)
                    previewBubble.alpha = p / 100f
                }

                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        container.addView(previewBubble, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = AndroidUtilities.dp(14f)
        })
        container.addView(label, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = AndroidUtilities.dp(8f)
        })
        container.addView(seekBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Прозрачность удалённых", "Deleted message opacity"))
            .setView(container)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ -> onSelected(value[0]) }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    @JvmStatic
    fun showEditHistoryDialog(context: Context, account: Int, dialogId: Long, msgId: Int) {
        val revisions = AyuMessageManager.getEditHistory(account, dialogId, msgId)
        if (revisions.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(BalgramLocale.tr("История изменений", "Edit history"))
                .setMessage(BalgramLocale.tr("Для этого сообщения нет сохранённых правок.", "No saved edits for this message."))
                .setPositiveButton(BalgramLocale.tr("ОК", "OK"), null)
                .show()
            return
        }
        val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", BalgramLocale.activeLocale())
        val scroll = ScrollView(context)
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = AndroidUtilities.dp(16f)
            setPadding(pad, AndroidUtilities.dp(8f), pad, AndroidUtilities.dp(8f))
        }
        revisions.forEachIndexed { idx, rev ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                val p = AndroidUtilities.dp(10f)
                setPadding(p, p, p, p)
                background = GradientDrawable().apply {
                    cornerRadius = AndroidUtilities.dp(10f).toFloat()
                    setColor(Theme.getColor(Theme.key_windowBackgroundGray))
                }
                setOnClickListener {
                    AndroidUtilities.addToClipboard(rev.text)
                    Toast.makeText(
                        context,
                        BalgramLocale.trFmt("Ревизия #%d скопирована", "Revision #%d copied", idx + 1),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            val ts = if (rev.revisionDate > 0) rev.revisionDate * 1000L else rev.savedAt * 1000L
            val header = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(Theme.getColor(Theme.key_dialogTextGray2))
                text = BalgramLocale.trFmt("Версия %d • %s", "Version %d • %s", idx + 1, dateFmt.format(Date(ts)))
            }
            val body = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
                text = rev.text.ifEmpty { BalgramLocale.tr("(пусто / только медиа)", "(empty / media only)") }
                setPadding(0, AndroidUtilities.dp(4f), 0, 0)
            }
            card.addView(header)
            card.addView(body)
            list.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = AndroidUtilities.dp(8f)
            })
        }
        scroll.addView(list, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.trFmt("История изменений (%d)", "Edit history (%d)", revisions.size))
            .setView(scroll)
            .setPositiveButton(BalgramLocale.tr("Закрыть", "Close"), null)
            .show()
    }

    @JvmStatic
    fun showMessageInfoDialog(context: Context, account: Int, dialogId: Long, msgObj: MessageObject) {
        val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", BalgramLocale.activeLocale())
        val sb = StringBuilder()
        sb.append(BalgramLocale.tr("ID сообщения: ", "Message ID: ")).append(msgObj.id).append("\n")
        sb.append("Dialog ID: ").append(dialogId).append("\n")
        if (msgObj.messageOwner != null && msgObj.messageOwner.date > 0) {
            sb.append(BalgramLocale.tr("Отправлено: ", "Sent: ")).append(dateFmt.format(Date(msgObj.messageOwner.date * 1000L))).append("\n")
        }
        val readDate = AyuMessageManager.getReadDate(account, dialogId, msgObj.id)
        if (readDate > 0) {
            sb.append(BalgramLocale.tr("Прочитано: ", "Read: ")).append(dateFmt.format(Date(readDate * 1000L))).append("\n")
        } else {
            sb.append(BalgramLocale.tr("Прочитано: не зафиксировано\n", "Read: not recorded\n"))
        }
        val deleted = AyuMessageManager.getDeletedRecord(account, dialogId, msgObj.id)
        if (deleted != null) {
            sb.append(BalgramLocale.tr("\nУдалено: ", "\nDeleted: ")).append(dateFmt.format(Date(deleted.deletedAt * 1000L))).append("\n")
            if (deleted.mediaPath.isNotEmpty()) {
                val exists = File(deleted.mediaPath).exists()
                sb.append(BalgramLocale.tr("Кэш медиа: ", "Media cache: ")).append(AndroidUtilities.formatFileSize(deleted.mediaSize))
                    .append(if (exists) BalgramLocale.tr(" (сохранено)", " (saved)") else BalgramLocale.tr(" (файл отсутствует)", " (file missing)")).append("\n")
            }
        }
        val editCount = AyuMessageManager.getEditHistory(account, dialogId, msgObj.id).size
        if (editCount > 0) {
            sb.append(BalgramLocale.tr("\nСохранено правок: ", "\nSaved edits: ")).append(editCount)
        }

        val builder = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("О сообщении", "Message info"))
            .setMessage(sb.toString().trim())
            .setPositiveButton(BalgramLocale.tr("Закрыть", "Close"), null)
        if (editCount > 0) {
            builder.setNeutralButton(BalgramLocale.tr("История правок", "Edit history")) { _, _ ->
                showEditHistoryDialog(context, account, dialogId, msgObj.id)
            }
        }
        builder.show()
    }

    @JvmStatic
    fun showBotAccountPickerDialog(context: Context, currentSelection: Int, onSelected: (Int) -> Unit) {
        val labels = ArrayList<String>()
        val values = ArrayList<Int>()
        labels.add(BalgramLocale.tr("Текущий активный аккаунт", "Current active account"))
        values.add(-1)
        for (i in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val uc = UserConfig.getInstance(i)
            if (uc.isClientActivated) {
                val user = uc.currentUser
                val name = if (user != null) UserObject.getUserName(user) else BalgramLocale.trFmt("Аккаунт #%d", "Account #%d", i + 1)
                val suffix = if (i == currentSelection) " ✓" else ""
                labels.add("${i + 1}. $name$suffix")
                values.add(i)
            }
        }
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Аккаунт для ботов", "Account for bots"))
            .setItems(labels.toTypedArray()) { _, which ->
                if (which in values.indices) {
                    onSelected(values[which])
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
