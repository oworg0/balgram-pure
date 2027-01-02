package com.balgram.pure.media

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.tier.BalgramFeatureRegistry
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.browser.Browser
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import java.io.File
import java.util.Locale

/**
 * Routes locally downloaded `.pdf` and `.html`/`.htm` chat documents to balGram Pure's
 * built-in viewers, and provides privacy-respecting reverse image search in the in-app browser.
 */
object PureDocumentOpener {

    @JvmStatic
    fun tryOpenDocument(
        message: MessageObject?,
        document: TLRPC.Document?,
        file: File?,
        fileName: String?,
        activity: Activity?,
        parentFragment: BaseFragment?
    ): Boolean {
        if (file == null || !file.exists() || activity == null) return false
        val name = (message?.documentName?.takeIf { it.isNotBlank() }
            ?: fileName?.takeIf { it.isNotBlank() }
            ?: file.name).trim()
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = document?.mime_type?.lowercase(Locale.ROOT).orEmpty()
        val viewers = BalgramFeatureRegistry.documentViewers()

        return when {
            ext == "pdf" || mime == "application/pdf" -> viewers.openPdf(activity, file, name)
            ext == "html" || ext == "htm" || mime == "text/html" -> viewers.openHtml(activity, file, name)
            else -> false
        }
    }

    @JvmStatic
    fun openReverseImageSearch(
        activity: Activity?,
        account: Int,
        messageObject: MessageObject?
    ) {
        if (activity == null) return
        val engines = arrayOf(
            "Google Lens" to "https://lens.google.com/",
            BalgramLocale.tr("Яндекс Картинки", "Yandex Images") to "https://yandex.ru/images/",
            "TinEye" to "https://tineye.com/"
        )
        val titles = engines.map { it.first }.toTypedArray()

        AlertDialog.Builder(activity)
            .setTitle(BalgramLocale.tr("Найти похожие в браузере", "Find similar in browser"))
            .setItems(titles) { _, which ->
                val targetUrl = engines[which].second
                // Copy the local image URI to clipboard so the user can paste/upload manually without silent upload.
                if (messageObject != null) {
                    try {
                        val imgFile = FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner)
                        if (imgFile != null && imgFile.exists()) {
                            val uri = FileProvider.getUriForFile(
                                activity,
                                ApplicationLoader.getApplicationId() + ".provider",
                                imgFile
                            )
                            val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newUri(activity.contentResolver, "Photo", uri))
                            Toast.makeText(
                                activity,
                                BalgramLocale.tr(
                                    "Фото скопировано — вставьте или выберите его в поиске",
                                    "Photo copied — paste or upload it in search"
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } catch (_: Throwable) {
                    }
                }
                try {
                    Browser.openUrl(
                        activity,
                        Uri.parse(targetUrl),
                        true,
                        false,
                        false,
                        null,
                        null,
                        false,
                        true,
                        false
                    )
                } catch (_: Throwable) {
                    Toast.makeText(
                        activity,
                        BalgramLocale.tr("Не удалось открыть браузер", "Failed to open browser"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
