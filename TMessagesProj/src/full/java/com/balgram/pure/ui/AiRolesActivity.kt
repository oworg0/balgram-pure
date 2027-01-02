package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.ai.AiRole
import com.balgram.pure.ai.AiRolesManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * "Роли" screen for AI Chat:
 * - Built-in roles: Assistant, Summarizer, Proofreader
 * - Custom user-created roles with "+" button in ActionBar & bottom row
 */
class AiRolesActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Роли", "Roles"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Роли", "Roles"))
        actionBar.createMenu().addItem(1, R.drawable.msg_add)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    1 -> showRoleEditorDialog(context, null)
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
        actionBar?.setTitle(BalgramLocale.tr("Роли", "Roles"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val activeId = AiRolesManager.getActiveRole().id

        // 1. Built-in roles
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Встроенные роли", "Built-in roles"),
                topDp = 10f
            )
        )
        val builtIn = AiRole.builtInRoles()
        val builtInCard = BalgramSettingsUi.createCard(context)
        builtIn.forEachIndexed { idx, role ->
            builtInCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = role.name,
                    subtitle = role.description,
                    selected = role.id == activeId,
                    accent = accent,
                    showDivider = idx < builtIn.lastIndex
                ) {
                    AiRolesManager.setActiveRole(role)
                    rebuildUi(context)
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, builtInCard)

        // 2. Custom roles
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Свои роли", "Custom roles")
            )
        )
        val custom = AiRolesManager.getCustomRoles()
        val customCard = BalgramSettingsUi.createCard(context)
        custom.forEach { role ->
            val row = BalgramSettingsUi.createRadioRow(
                context = context,
                title = role.name,
                subtitle = role.description.ifBlank { role.systemPrompt.take(72) },
                selected = role.id == activeId,
                accent = accent,
                showDivider = true
            ) {
                AiRolesManager.setActiveRole(role)
                rebuildUi(context)
            }
            row.setOnLongClickListener {
                showCustomRoleActions(context, role)
                true
            }
            customCard.addView(row)
        }
        customCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Создать роль", "Create role"),
                titleColor = accent,
                iconRes = R.drawable.msg_add,
                iconTint = accent,
                showChevron = false,
                showDivider = false
            ) { showRoleEditorDialog(context, null) }
        )
        BalgramSettingsUi.addCardWithEdges(container, customCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Нажмите + в шапке или «Создать роль», чтобы добавить собственный системный промпт. Удерживайте свою роль для редактирования или удаления.",
                    "Tap + in the header or “Create role” to add a custom system prompt. Long-press a custom role to edit or delete it."
                ),
                topDp = 6f,
                bottomDp = 8f
            )
        )
    }

    private fun showCustomRoleActions(context: Context, role: AiRole) {
        AlertDialog.Builder(context)
            .setTitle(role.name)
            .setItems(
                arrayOf(
                    BalgramLocale.tr("Изменить", "Edit"),
                    BalgramLocale.tr("Удалить", "Delete")
                )
            ) { _, which ->
                when (which) {
                    0 -> showRoleEditorDialog(context, role)
                    1 -> {
                        AiRolesManager.deleteCustomRole(role.id)
                        rebuildUi(context)
                    }
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showRoleEditorDialog(context: Context, existing: AiRole?) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val nameInput = EditText(context).apply {
            setText(existing?.name.orEmpty())
            hint = BalgramLocale.tr("Название роли", "Role name")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setSingleLine(true)
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
        }
        val descInput = EditText(context).apply {
            setText(existing?.description.orEmpty())
            hint = BalgramLocale.tr("Короткое описание (необязательно)", "Short description (optional)")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setSingleLine(true)
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
        }
        val promptInput = EditText(context).apply {
            setText(existing?.systemPrompt.orEmpty())
            hint = BalgramLocale.tr("Системный промпт (инструкция для ИИ)", "System prompt (instructions for AI)")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 3
            maxLines = 7
            gravity = Gravity.TOP or Gravity.START
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
        }
        wrap.addView(nameInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 0f, 0f, 10f))
        wrap.addView(descInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 0f, 0f, 10f))
        wrap.addView(promptInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle(
                if (existing == null) BalgramLocale.tr("Новая роль", "New role")
                else BalgramLocale.tr("Изменить роль", "Edit role")
            )
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                val name = nameInput.text?.toString()?.trim().orEmpty()
                val prompt = promptInput.text?.toString()?.trim().orEmpty()
                if (name.isEmpty() || prompt.isEmpty()) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Укажите название и промпт", "Enter both name and prompt"),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                val saved = (existing ?: AiRole(name = name, systemPrompt = prompt)).copy(
                    name = name,
                    description = descInput.text?.toString()?.trim().orEmpty(),
                    systemPrompt = prompt
                )
                AiRolesManager.upsertCustomRole(saved, makeActive = existing == null)
                rebuildUi(context)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
