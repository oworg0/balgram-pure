package com.balgram.pure.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.gid.GidScamBaseManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Cells.TextSettingsCell
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView

/**
 * Settings screen for the local @GID_ScamBase cache (import, URL sync, status, manual lookup).
 */
class GidSettingsActivity : BaseFragment(), GidScamBaseManager.Listener {
    companion object {
        private const val REQUEST_CODE_IMPORT_FILE = 4901
    }

    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null
    private var operationInProgress = false

    private var rowCount = 0
    private var generalHeaderRow = -1
    private var enabledRow = -1
    private var autoUpdateRow = -1
    private var generalShadowRow = -1

    private var statusHeaderRow = -1
    private var syncStatusRow = -1
    private var countRow = -1
    private var updatedRow = -1
    private var updateNowRow = -1
    private var checkIdRow = -1
    private var statusShadowRow = -1

    private var sourceHeaderRow = -1
    private var sourceUrlRow = -1
    private var importFileRow = -1
    private var clearCacheRow = -1
    private var footerInfoRow = -1

    override fun onFragmentCreate(): Boolean {
        updateRows()
        GidScamBaseManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        GidScamBaseManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        operationInProgress = GidScamBaseManager.isBusy()
        listAdapter?.notifyDataSetChanged()
    }

    override fun onCacheUpdated(count: Int, lastUpdatedMillis: Long) {
        operationInProgress = GidScamBaseManager.isBusy()
        listAdapter?.notifyDataSetChanged()
    }

    private fun updateRows() {
        rowCount = 0
        generalHeaderRow = rowCount++
        enabledRow = rowCount++
        autoUpdateRow = rowCount++
        generalShadowRow = rowCount++

        statusHeaderRow = rowCount++
        syncStatusRow = rowCount++
        countRow = rowCount++
        updatedRow = rowCount++
        updateNowRow = rowCount++
        checkIdRow = rowCount++
        statusShadowRow = rowCount++

        sourceHeaderRow = rowCount++
        sourceUrlRow = rowCount++
        importFileRow = rowCount++
        clearCacheRow = rowCount++
        footerInfoRow = rowCount++
    }

    private fun showEditUrlDialog() {
        val context = parentActivity ?: return
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "https://example.com/gid_scambase.json"
            setText(BalgramConfig.getGidSourceUrl())
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        container.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle("URL базы GiD")
            .setView(container)
            .setPositiveButton("Сохранить") { _, _ ->
                val entered = input.text.toString().trim()
                BalgramConfig.setGidSourceUrl(entered)
                BalgramConfig.setGidEtag("")
                listAdapter?.notifyItemChanged(sourceUrlRow)
            }
            .setNeutralButton("По умолчанию") { _, _ ->
                BalgramConfig.setGidSourceUrl("")
                BalgramConfig.setGidEtag("")
                listAdapter?.notifyItemChanged(sourceUrlRow)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun startDownload() {
        operationInProgress = true
        listAdapter?.notifyDataSetChanged()
        GidScamBaseManager.updateNow(object : GidScamBaseManager.OperationCallback {
            override fun onSuccess(importedCount: Int, notModified: Boolean) {
                operationInProgress = false
                listAdapter?.notifyDataSetChanged()
                val message = if (notModified) {
                    "База актуальна ($importedCount ID)"
                } else {
                    "База обновлена: $importedCount ID"
                }
                BulletinFactory.of(this@GidSettingsActivity)
                    .createSimpleBulletin(R.raw.info, message)
                    .show()
            }

            override fun onError(message: String) {
                operationInProgress = false
                listAdapter?.notifyDataSetChanged()
                showErrorDialog("Ошибка обновления", message)
            }
        })
    }

    private fun launchFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/json", "application/octet-stream", "*/*"))
        }
        try {
            startActivityForResult(intent, REQUEST_CODE_IMPORT_FILE)
        } catch (e: Exception) {
            showErrorDialog("Ошибка", "Не удалось открыть выбор файла: ${e.message}")
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_CODE_IMPORT_FILE || resultCode != Activity.RESULT_OK) {
            return
        }
        val uri = data?.data ?: return
        val ctx = parentActivity ?: return
        operationInProgress = true
        listAdapter?.notifyDataSetChanged()
        GidScamBaseManager.importFromUri(ctx, uri, object : GidScamBaseManager.OperationCallback {
            override fun onSuccess(importedCount: Int, notModified: Boolean) {
                operationInProgress = false
                listAdapter?.notifyDataSetChanged()
                BulletinFactory.of(this@GidSettingsActivity)
                    .createSimpleBulletin(R.raw.info, "Импортировано записей: $importedCount")
                    .show()
            }

            override fun onError(message: String) {
                operationInProgress = false
                listAdapter?.notifyDataSetChanged()
                showErrorDialog("Ошибка импорта", message)
            }
        })
    }

    private fun showCheckIdDialog() {
        val context = parentActivity ?: return
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Введите Telegram user_id"
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        container.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle("Проверить ID")
            .setView(container)
            .setPositiveButton("Проверить") { _, _ ->
                val id = input.text.toString().trim().toLongOrNull()
                if (id == null || id <= 0L) {
                    showErrorDialog("Некорректный ID", "Введите положительное число.")
                    return@setPositiveButton
                }
                if (GidScamBaseManager.isScammer(id)) {
                    GidScamBaseManager.showDetailsDialog(this@GidSettingsActivity, id, null)
                } else {
                    AlertDialog.Builder(context)
                        .setTitle("Результат проверки")
                        .setMessage("ID $id не найден в локальной базе GiD ScamBase.")
                        .setPositiveButton("ОК", null)
                        .show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmClearCache() {
        AlertDialog.Builder(parentActivity)
            .setTitle("Очистить кэш GiD?")
            .setMessage("Локальный файл базы в filesDir/gid_scambase/ будет удалён.")
            .setPositiveButton("Очистить") { _, _ ->
                GidScamBaseManager.clearCache()
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Кэш GiD очищен").show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showErrorDialog(title: String, message: String) {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("ОК", null)
            .show()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("База GiD ScamBase")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frameLayout = FrameLayout(context)
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        fragmentView = frameLayout

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            adapter = listAdapter
            setOnItemClickListener { _, position ->
                when (position) {
                    enabledRow -> {
                        BalgramConfig.setGidEnabled(!BalgramConfig.isGidEnabled())
                        listAdapter?.notifyItemChanged(enabledRow)
                    }
                    autoUpdateRow -> {
                        BalgramConfig.setGidAutoUpdateEnabled(!BalgramConfig.isGidAutoUpdateEnabled())
                        listAdapter?.notifyItemChanged(autoUpdateRow)
                    }
                    updateNowRow -> if (!operationInProgress) startDownload()
                    checkIdRow -> showCheckIdDialog()
                    sourceUrlRow -> showEditUrlDialog()
                    importFileRow -> if (!operationInProgress) launchFilePicker()
                    clearCacheRow -> if (!operationInProgress) confirmClearCache()
                }
            }
        }
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        private val TYPE_HEADER = 0
        private val TYPE_CHECK = 1
        private val TYPE_SETTINGS = 2
        private val TYPE_SHADOW = 3
        private val TYPE_INFO = 4

        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            val pos = holder.adapterPosition
            return pos == enabledRow ||
                pos == autoUpdateRow ||
                pos == checkIdRow ||
                pos == sourceUrlRow ||
                (!operationInProgress && (pos == updateNowRow || pos == importFileRow || pos == clearCacheRow))
        }

        override fun getItemViewType(position: Int): Int = when (position) {
            generalHeaderRow, statusHeaderRow, sourceHeaderRow -> TYPE_HEADER
            enabledRow, autoUpdateRow -> TYPE_CHECK
            generalShadowRow, statusShadowRow -> TYPE_SHADOW
            footerInfoRow -> TYPE_INFO
            else -> TYPE_SETTINGS
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_HEADER -> HeaderCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_CHECK -> TextCheckCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SETTINGS -> TextSettingsCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SHADOW -> ShadowSectionCell(context)
                else -> TextInfoPrivacyCell(context).apply {
                    setPadding(AndroidUtilities.dp(21f), AndroidUtilities.dp(12f), AndroidUtilities.dp(21f), AndroidUtilities.dp(12f))
                }
            }
            view.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                generalHeaderRow -> (holder.itemView as HeaderCell).setText("Проверка пользователей")
                enabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Проверять по базе @GID_ScamBase",
                    BalgramConfig.isGidEnabled(),
                    true
                )
                autoUpdateRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Автообновление базы (раз в 24 ч)",
                    BalgramConfig.isGidAutoUpdateEnabled(),
                    false
                )

                statusHeaderRow -> (holder.itemView as HeaderCell).setText("Статус кэша")
                syncStatusRow -> {
                    val statusText = GidScamBaseManager.getStatusText()
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue("Статус", statusText, true)
                }
                countRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue("Записей в кэше", GidScamBaseManager.getCachedCount().toString(), true)
                }
                updatedRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue("Последнее обновление", GidScamBaseManager.formatLastUpdated(), true)
                }
                updateNowRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4))
                    cell.setTextAndValue(
                        "Обновить сейчас",
                        if (operationInProgress) "Обновление…" else "",
                        true
                    )
                }
                checkIdRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4))
                    cell.setText("Проверить ID вручную", false)
                }

                sourceHeaderRow -> (holder.itemView as HeaderCell).setText("Дополнительные опции")
                sourceUrlRow -> {
                    val value = if (BalgramConfig.isGidUsingDefaultUrl()) {
                        "По умолчанию"
                    } else {
                        val url = BalgramConfig.getGidSourceUrl()
                        if (url.length > 26) url.take(23) + "…" else url
                    }
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue("URL источника", value, true)
                }
                importFileRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4))
                    cell.setTextAndValue(
                        "Импортировать файл (.txt / .json)",
                        if (operationInProgress) "Обработка…" else "",
                        true
                    )
                }
                clearCacheRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_text_RedRegular))
                    cell.setText("Очистить кэш", false)
                }

                footerInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Кэш хранится локально в:\n${GidScamBaseManager.getCacheDirectoryPath()}\n\n" +
                        "Поддерживаемые форматы:\n" +
                        "• .txt — по одному user_id на строку (опционально причина через |, :, tab или пробел)\n" +
                        "• .json — массив ID, массив объектов {id/user_id, reason/description}, " +
                        "или словарь {\"id\": \"причина\"}."
                )
            }
        }
    }
}
