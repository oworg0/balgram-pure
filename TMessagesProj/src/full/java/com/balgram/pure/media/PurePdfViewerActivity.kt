package com.balgram.pure.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * Built-in zero-dependency PDF viewer backed exclusively by Android's system [PdfRenderer].
 * Features:
 * - Single-threaded async rendering with LRU bitmap cache
 * - Pinch-to-zoom, double-tap zoom, and pan wrapper around smooth vertical page scrolling
 * - Header page counter (`Стр. X / N`)
 * - Optional night invert reading mode
 * - Share / Open in external app actions
 */
class PurePdfViewerActivity(
    private val file: File,
    private val displayTitle: String
) : BaseFragment() {

    companion object {
        private const val MENU_INVERT = 1
        private const val MENU_EXTERNAL = 2
        private const val MENU_SHARE = 3
        private const val MAX_CACHE_BYTES = 48 * 1024 * 1024
        private const val MAX_RENDER_WIDTH_PX = 1800
    }

    private val renderExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-pdf-renderer").apply { isDaemon = true }
    }
    private val renderLock = Any()

    @Volatile
    private var destroyed = false
    private var pfd: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var pageCount = 0
    private var pageAspectRatios: FloatArray = FloatArray(0)
    private var nightInvert = false

    private val bitmapCache: LruCache<String, Bitmap> by lazy {
        val perfCap = when (org.telegram.messenger.SharedConfig.getDevicePerformanceClass()) {
            org.telegram.messenger.SharedConfig.PERFORMANCE_CLASS_LOW -> 12 * 1024 * 1024
            org.telegram.messenger.SharedConfig.PERFORMANCE_CLASS_AVERAGE -> 24 * 1024 * 1024
            else -> MAX_CACHE_BYTES
        }
        val maxMem = (Runtime.getRuntime().maxMemory() / 8L).toInt().coerceIn(8 * 1024 * 1024, perfCap)
        object : LruCache<String, Bitmap>(maxMem) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
        }
    }
    private val trackedBitmaps = java.util.Collections.synchronizedSet(java.util.HashSet<Bitmap>())

    private val invertFilter: ColorMatrixColorFilter by lazy {
        val matrix = ColorMatrix(
            floatArrayOf(
                -0.92f, 0f, 0f, 0f, 240f,
                0f, -0.92f, 0f, 0f, 240f,
                0f, 0f, -0.92f, 0f, 240f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ColorMatrixColorFilter(matrix)
    }

    private var recyclerView: RecyclerView? = null
    private var layoutManager: LinearLayoutManager? = null
    private var adapter: PdfPagesAdapter? = null
    private var loadingView: ProgressBar? = null
    private var errorContainer: LinearLayout? = null
    private var invertMenuItem: org.telegram.ui.ActionBar.ActionBarMenuItem? = null

    override fun createView(context: Context): View {
        val isCustom = BalgramConfig.isInitialized() && BalgramConfig.getDesignStyle() != BalgramConfig.DesignStyle.CLASSIC
        val palette = if (isCustom) PureThemeManager.getActivePalette() else null
        val bgColor = palette?.background ?: Theme.getColor(Theme.key_windowBackgroundGray)

        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(displayTitle.ifBlank { file.name })
        actionBar.setSubtitle(BalgramLocale.tr("Загрузка PDF…", "Loading PDF…"))

        val menu = actionBar.createMenu()
        invertMenuItem = menu.addItem(MENU_INVERT, R.drawable.ic_balgram_moon).apply {
            contentDescription = BalgramLocale.tr("Ночной режим чтения", "Night reading mode")
        }
        menu.addItem(MENU_SHARE, R.drawable.msg_share).apply {
            contentDescription = BalgramLocale.tr("Поделиться", "Share")
        }
        menu.addItem(MENU_EXTERNAL, R.drawable.msg_openin).apply {
            contentDescription = BalgramLocale.tr("Открыть в другом приложении", "Open in external app")
        }

        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    MENU_INVERT -> toggleNightInvert()
                    MENU_SHARE -> sharePdf(context)
                    MENU_EXTERNAL -> openExternal(context)
                }
            }
        })
        BalgramSettingsUi.refreshScaffold(null, actionBar)

        val root = FrameLayout(context).apply {
            setBackgroundColor(bgColor)
        }

        val lm = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
        layoutManager = lm
        val rv = RecyclerView(context).apply {
            layoutManager = lm
            setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(10f), AndroidUtilities.dp(8f), AndroidUtilities.dp(18f))
            clipToPadding = false
            itemAnimator = null
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    updatePageCounter()
                }
            })
        }
        recyclerView = rv
        val zoomWrapper = ZoomPanContainer(context, rv)
        root.addView(zoomWrapper, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))

        val spinner = ProgressBar(context)
        loadingView = spinner
        root.addView(spinner, LayoutHelper.createFrame(44, 44, Gravity.CENTER))

        val errWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(AndroidUtilities.dp(28f), AndroidUtilities.dp(20f), AndroidUtilities.dp(28f), AndroidUtilities.dp(20f))
        }
        errorContainer = errWrap
        root.addView(errWrap, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER))

        fragmentView = root
        openDocumentAsync(context)
        return root
    }

    private fun openDocumentAsync(context: Context) {
        renderExecutor.execute {
            try {
                if (destroyed) return@execute
                if (!file.exists() || !file.canRead()) {
                    showError(context, BalgramLocale.tr("Файл PDF недоступен", "PDF file is not readable"))
                    return@execute
                }
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(descriptor)
                val count = renderer.pageCount
                if (count <= 0) {
                    renderer.close()
                    descriptor.close()
                    showError(context, BalgramLocale.tr("PDF не содержит страниц", "PDF has no pages"))
                    return@execute
                }
                val ratios = FloatArray(count) { 1.414f }
                val sampleLimit = minOf(count, 40)
                for (i in 0 until sampleLimit) {
                    if (destroyed) break
                    renderer.openPage(i).use { p ->
                        if (p.width > 0 && p.height > 0) {
                            ratios[i] = (p.height.toFloat() / p.width.toFloat()).coerceIn(0.4f, 3.0f)
                        }
                    }
                }
                if (sampleLimit < count) {
                    val lastRatio = ratios[sampleLimit - 1]
                    for (i in sampleLimit until count) ratios[i] = lastRatio
                }

                synchronized(renderLock) {
                    if (destroyed) {
                        renderer.close()
                        descriptor.close()
                        return@execute
                    }
                    pfd = descriptor
                    pdfRenderer = renderer
                    pageCount = count
                    pageAspectRatios = ratios
                }

                AndroidUtilities.runOnUIThread {
                    if (destroyed || parentActivity == null) return@runOnUIThread
                    loadingView?.visibility = View.GONE
                    val pdfAdapter = PdfPagesAdapter(count)
                    adapter = pdfAdapter
                    recyclerView?.adapter = pdfAdapter
                    updatePageCounter()
                }
            } catch (t: Throwable) {
                val isSecurity = t is SecurityException || t.message?.contains("password", ignoreCase = true) == true
                val msg = if (isSecurity) {
                    BalgramLocale.tr("PDF защищён паролем. Откройте его во внешнем приложении.", "PDF is password-protected. Open it in an external app.")
                } else {
                    BalgramLocale.tr("Не удалось открыть PDF-документ.", "Failed to open PDF document.")
                }
                showError(context, msg)
            }
        }
    }

    private fun showError(context: Context, message: String) {
        AndroidUtilities.runOnUIThread {
            if (destroyed || parentActivity == null) return@runOnUIThread
            loadingView?.visibility = View.GONE
            actionBar?.setSubtitle(null)
            val err = errorContainer ?: return@runOnUIThread
            err.removeAllViews()
            err.visibility = View.VISIBLE
            err.addView(TextView(context).apply {
                text = message
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                setTextColor(BalgramSettingsUi.textPrimary())
                gravity = Gravity.CENTER
            }, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            err.addView(BalgramSettingsUi.createPrimaryButton(
                context = context,
                label = BalgramLocale.tr("Открыть в другом приложении", "Open in external app")
            ) { openExternal(context) }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = AndroidUtilities.dp(14f)
            })
        }
    }

    private fun toggleNightInvert() {
        nightInvert = !nightInvert
        invertMenuItem?.setIcon(if (nightInvert) R.drawable.ic_balgram_sun else R.drawable.ic_balgram_moon)
        adapter?.notifyDataSetChanged()
    }

    private fun updatePageCounter() {
        if (pageCount <= 0) return
        val lm = layoutManager ?: return
        val first = lm.findFirstVisibleItemPosition().coerceAtLeast(0)
        val firstComplete = lm.findFirstCompletelyVisibleItemPosition()
        val current = (if (firstComplete >= 0) firstComplete else first).coerceIn(0, pageCount - 1) + 1
        actionBar?.setSubtitle(BalgramLocale.trFmt("Стр. %d / %d", "Page %d / %d", current, pageCount))
    }

    private fun requestRender(pageIndex: Int, targetWidthPx: Int, callback: (Bitmap?) -> Unit) {
        val clampedW = targetWidthPx.coerceIn(320, MAX_RENDER_WIDTH_PX)
        val key = "$pageIndex@$clampedW"
        bitmapCache.get(key)?.let { cached ->
            if (!cached.isRecycled) {
                callback(cached)
                return
            }
        }
        renderExecutor.execute {
            if (destroyed) return@execute
            val bmp = synchronized(renderLock) {
                val renderer = pdfRenderer ?: return@synchronized null
                if (destroyed || pageIndex !in 0 until renderer.pageCount) return@synchronized null
                try {
                    renderer.openPage(pageIndex).use { page ->
                        val ratio = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                        if (pageIndex in pageAspectRatios.indices) {
                            pageAspectRatios[pageIndex] = ratio.coerceIn(0.4f, 3.0f)
                        }
                        val outW = clampedW
                        val outH = (clampedW * ratio).roundToInt().coerceIn(100, 3200)
                        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        if (destroyed) {
                            bitmap.recycle()
                            return@synchronized null
                        }
                        trackedBitmaps.add(bitmap)
                        bitmapCache.put(key, bitmap)
                        bitmap
                    }
                } catch (_: Throwable) {
                    null
                }
            }
            AndroidUtilities.runOnUIThread {
                if (!destroyed) callback(bmp)
            }
        }
    }

    private fun sharePdf(context: Context) {
        try {
            val uri = FileProvider.getUriForFile(context, ApplicationLoader.getApplicationId() + ".provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, BalgramLocale.tr("Поделиться PDF", "Share PDF")))
        } catch (_: Throwable) {
            Toast.makeText(context, BalgramLocale.tr("Не удалось поделиться файлом", "Failed to share file"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternal(context: Context) {
        try {
            val uri = FileProvider.getUriForFile(context, ApplicationLoader.getApplicationId() + ".provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, BalgramLocale.tr("Нет приложения для открытия PDF", "No app found to open PDF"), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onFragmentDestroy() {
        destroyed = true
        recyclerView?.let { rv ->
            for (i in 0 until rv.childCount) {
                val child = rv.getChildAt(i)
                if (child is ViewGroup) {
                    for (j in 0 until child.childCount) {
                        val sub = child.getChildAt(j)
                        if (sub is ImageView) sub.setImageDrawable(null)
                    }
                }
            }
            rv.adapter = null
        }
        try { bitmapCache.evictAll() } catch (_: Throwable) {}
        renderExecutor.execute {
            synchronized(renderLock) {
                try { pdfRenderer?.close() } catch (_: Throwable) {}
                pdfRenderer = null
                try { pfd?.close() } catch (_: Throwable) {}
                pfd = null
                synchronized(trackedBitmaps) {
                    for (bmp in trackedBitmaps) {
                        try {
                            if (!bmp.isRecycled) bmp.recycle()
                        } catch (_: Throwable) {}
                    }
                    trackedBitmaps.clear()
                }
            }
        }
        renderExecutor.shutdown()
        super.onFragmentDestroy()
    }

    private inner class PdfPagesAdapter(private val count: Int) : RecyclerView.Adapter<PdfPagesAdapter.Holder>() {

        inner class Holder(val card: FrameLayout, val image: ImageView, val badge: TextView) : RecyclerView.ViewHolder(card) {
            var boundPosition = -1
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val ctx = parent.context
            val card = FrameLayout(ctx).apply {
                background = PureDrawableFactory.createRoundedRect(Color.WHITE, 10f)
                elevation = AndroidUtilities.dp(2f).toFloat()
                clipToOutline = true
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = AndroidUtilities.dp(10f)
                }
            }
            val img = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                adjustViewBounds = false
            }
            card.addView(img, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            val badge = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                setTextColor(Color.WHITE)
                background = PureDrawableFactory.createPill(0x88000000.toInt(), 8f)
                setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(2f), AndroidUtilities.dp(6f), AndroidUtilities.dp(2f))
            }
            card.addView(badge, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            ).apply {
                rightMargin = AndroidUtilities.dp(8f)
                bottomMargin = AndroidUtilities.dp(8f)
            })
            return Holder(card, img, badge)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.boundPosition = position
            val availW = (recyclerView?.width?.takeIf { it > 0 } ?: AndroidUtilities.displaySize.x) - AndroidUtilities.dp(16f)
            val ratio = pageAspectRatios.getOrNull(position) ?: 1.414f
            val estH = (availW * ratio).roundToInt().coerceAtLeast(AndroidUtilities.dp(120f))
            holder.card.layoutParams = (holder.card.layoutParams as RecyclerView.LayoutParams).apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = estH
            }
            holder.card.setBackgroundColor(if (nightInvert) 0xFF141414.toInt() else Color.WHITE)
            holder.image.colorFilter = if (nightInvert) invertFilter else null
            holder.image.setImageDrawable(null)
            holder.badge.text = "${position + 1} / $count"

            val renderW = (availW * 1.35f).roundToInt().coerceIn(720, MAX_RENDER_WIDTH_PX)
            requestRender(position, renderW) { bmp ->
                if (holder.boundPosition != position || bmp == null) return@requestRender
                val actualH = (availW * (bmp.height.toFloat() / bmp.width.toFloat())).roundToInt().coerceAtLeast(AndroidUtilities.dp(120f))
                if (holder.card.layoutParams.height != actualH) {
                    holder.card.layoutParams = (holder.card.layoutParams as RecyclerView.LayoutParams).apply {
                        height = actualH
                    }
                }
                holder.image.setImageBitmap(bmp)
            }
        }

        override fun getItemCount(): Int = count
    }

    /**
     * Lightweight pinch-to-zoom and pan container wrapping the PDF RecyclerView.
     */
    private class ZoomPanContainer(
        context: Context,
        private val child: View
    ) : FrameLayout(context) {

        private var scale = 1f
        private var panX = 0f
        private var panY = 0f
        private var lastTouchX = 0f
        private var lastTouchY = 0f
        private var isDragging = false

        private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val next = (scale * detector.scaleFactor).coerceIn(1f, 4f)
                scale = next
                applyTransform()
                return true
            }
        })

        private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                scale = if (scale > 1.2f) 1f else 2.2f
                if (scale <= 1.01f) {
                    panX = 0f
                    panY = 0f
                }
                child.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .translationX(panX)
                    .translationY(panY)
                    .setDuration(180L)
                    .start()
                return true
            }
        })

        init {
            addView(child, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        private fun applyTransform() {
            val maxPanX = (width * (scale - 1f)) / 2f
            val maxPanY = (height * (scale - 1f)) / 2f
            panX = if (scale <= 1.01f) 0f else panX.coerceIn(-maxPanX, maxPanX)
            panY = if (scale <= 1.01f) 0f else panY.coerceIn(-maxPanY, maxPanY)
            child.scaleX = scale
            child.scaleY = scale
            child.translationX = panX
            child.translationY = panY
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            scaleDetector.onTouchEvent(ev)
            gestureDetector.onTouchEvent(ev)
            if (ev.pointerCount >= 2 || scaleDetector.isInProgress) {
                return true
            }
            if (scale > 1.02f) {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        lastTouchX = ev.x
                        lastTouchY = ev.y
                        isDragging = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.x - lastTouchX
                        if (kotlin.math.abs(dx) > AndroidUtilities.dp(8f)) {
                            isDragging = true
                            return true
                        }
                    }
                }
            }
            return false
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            scaleDetector.onTouchEvent(event)
            gestureDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                    isDragging = true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (scale > 1.02f && !scaleDetector.isInProgress && isDragging) {
                        panX += event.x - lastTouchX
                        panY += event.y - lastTouchY
                        applyTransform()
                    }
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                }
            }
            return true
        }
    }
}
