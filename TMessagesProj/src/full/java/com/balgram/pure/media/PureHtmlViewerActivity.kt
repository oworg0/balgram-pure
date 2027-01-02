package com.balgram.pure.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper
import java.io.File

/**
 * Safe in-app HTML viewer for `.html` / `.htm` chat documents.
 * Loads document contents from an opaque origin with all dangerous file-access flags disabled:
 * `allowFileAccess = false`, `allowFileAccessFromFileURLs = false`,
 * `allowUniversalAccessFromFileURLs = false`, `allowContentAccess = false`,
 * and JavaScript disabled by default.
 */
class PureHtmlViewerActivity(
    private val file: File,
    private val displayTitle: String
) : BaseFragment() {

    companion object {
        private const val MENU_EXTERNAL = 1
        private const val MAX_HTML_BYTES = 4 * 1024 * 1024
    }

    private var webView: WebView? = null

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(displayTitle.ifBlank { file.name })
        actionBar.setSubtitle(BalgramLocale.tr("Безопасный просмотр HTML", "Safe HTML preview"))
        val menu = actionBar.createMenu()
        menu.addItem(MENU_EXTERNAL, R.drawable.msg_openin).apply {
            contentDescription = BalgramLocale.tr("Открыть в другом приложении", "Open in external app")
        }
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    MENU_EXTERNAL -> openExternal(context)
                }
            }
        })
        BalgramSettingsUi.refreshScaffold(null, actionBar)

        val root = FrameLayout(context)
        val wv = WebView(context).apply {
            settings.apply {
                javaScriptEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                domStorageEnabled = false
                databaseEnabled = false
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                setSupportZoom(true)
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri: Uri = request?.url ?: return true
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "http" || scheme == "https" || scheme == "tg" || scheme == "mailto") {
                        Browser.openUrl(context, uri)
                    }
                    return true
                }
            }
        }
        webView = wv
        root.addView(wv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        fragmentView = root

        loadHtmlSafe(wv, context)
        return root
    }

    private fun loadHtmlSafe(wv: WebView, context: Context) {
        try {
            if (!file.exists() || !file.canRead()) {
                Toast.makeText(context, BalgramLocale.tr("Файл недоступен", "File is not readable"), Toast.LENGTH_SHORT).show()
                return
            }
            val bytes = file.inputStream().use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < MAX_HTML_BYTES) {
                    val n = input.read(buf, 0, minOf(buf.size, MAX_HTML_BYTES - total))
                    if (n <= 0) break
                    out.write(buf, 0, n)
                    total += n
                }
                out.toByteArray()
            }
            val html = String(bytes, Charsets.UTF_8)
            wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        } catch (_: Throwable) {
            Toast.makeText(context, BalgramLocale.tr("Не удалось открыть HTML-файл", "Failed to open HTML file"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternal(context: Context) {
        try {
            val uri = FileProvider.getUriForFile(context, ApplicationLoader.getApplicationId() + ".provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, BalgramLocale.tr("Нет приложения для открытия HTML", "No app found to open HTML"), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onFragmentDestroy() {
        try {
            webView?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
        } catch (_: Throwable) {
        }
        webView = null
        super.onFragmentDestroy()
    }
}
