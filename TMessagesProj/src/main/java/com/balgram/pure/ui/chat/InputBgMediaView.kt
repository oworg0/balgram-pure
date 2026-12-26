package com.balgram.pure.ui.chat

import android.content.Context
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import com.balgram.pure.config.BalgramConfig
import org.telegram.messenger.AndroidUtilities
import java.io.File

/**
 * Lightweight photo/video backdrop rendered directly under ChatActivityEnterView (and in Settings preview).
 * - Photo mode: ImageView with CENTER_CROP + async sampled Bitmap cache
 * - Video mode: TextureView + silent looping MediaPlayer with center-crop matrix & auto-pause
 * - Rounded outline clip, opacity (alpha), and adjustable darkening scrim overlay
 */
class InputBgMediaView(context: Context) : FrameLayout(context),
    TextureView.SurfaceTextureListener,
    BalgramConfig.Listener {

    private val imageView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        visibility = View.GONE
    }

    private val textureView = TextureView(context).apply {
        surfaceTextureListener = this@InputBgMediaView
        visibility = View.GONE
    }

    private val dimOverlay = View(context).apply {
        setBackgroundColor(Color.BLACK)
    }

    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var videoWidth = 0
    private var videoHeight = 0
    private var playerPrepared = false

    private var boundPath: String = ""
    private var boundIsVideo: Boolean = false
    private var isPaused: Boolean = false
    private var isReleased: Boolean = false
    private var extraAlpha: Float = 1f
    private var currentRadiusPx: Float = AndroidUtilities.dpf2(22f)

    init {
        clipChildren = true
        clipToOutline = true
        isClickable = false
        isFocusable = false
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val r = currentRadiusPx.coerceAtMost(minOf(view.width, view.height) / 2f).coerceAtLeast(0f)
                outline.setRoundRect(0, 0, view.width, view.height, r)
            }
        }
        addView(imageView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER))
        addView(textureView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER))
        addView(dimOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        visibility = View.GONE
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isReleased = false
        BalgramConfig.addListener(this)
        refreshFromConfig(forceReload = false)
    }

    override fun onDetachedFromWindow() {
        BalgramConfig.removeListener(this)
        stopAndReleasePlayer()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != View.VISIBLE) {
            pauseVideoInternal()
        } else if (!isPaused && !isReleased && boundIsVideo && playerPrepared) {
            resumeVideoInternal()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        invalidateOutline()
        if (boundIsVideo && videoWidth > 0 && videoHeight > 0) {
            applyCenterCropMatrix(w, h)
        }
    }

    override fun onConfigChanged(key: String) {
        if (key == BalgramConfig.KEY_INPUT_BG_STYLE ||
            key == BalgramConfig.KEY_INPUT_BG_MEDIA_PATH ||
            key == BalgramConfig.KEY_INPUT_BG_MEDIA_IS_VIDEO ||
            key == BalgramConfig.KEY_INPUT_BG_ALPHA ||
            key == BalgramConfig.KEY_INPUT_BG_RADIUS ||
            key == BalgramConfig.KEY_INPUT_BG_DIM_PERCENT
        ) {
            AndroidUtilities.runOnUIThread {
                if (!isReleased) refreshFromConfig(forceReload = false)
            }
        }
    }

    fun syncBoundsAndStyle(left: Int, top: Int, right: Int, bottom: Int, radiusPx: Float, extraAlpha: Float) {
        this.extraAlpha = extraAlpha.coerceIn(0f, 1f)
        val clampedRadius = radiusPx.coerceAtLeast(0f)
        if (kotlin.math.abs(currentRadiusPx - clampedRadius) > 0.5f) {
            currentRadiusPx = clampedRadius
            invalidateOutline()
        }

        val w = (right - left).coerceAtLeast(0)
        val h = (bottom - top).coerceAtLeast(0)
        if (w <= 0 || h <= 0) return

        val lp = layoutParams as? FrameLayout.LayoutParams
        if (lp != null && (lp.width != w || lp.height != h || lp.leftMargin != 0 || lp.topMargin != 0 || lp.gravity != (Gravity.TOP or Gravity.LEFT))) {
            lp.width = w
            lp.height = h
            lp.leftMargin = 0
            lp.topMargin = 0
            lp.gravity = Gravity.TOP or Gravity.LEFT
            layoutParams = lp
        }
        if (translationX != left.toFloat()) translationX = left.toFloat()
        if (translationY != top.toFloat()) translationY = top.toFloat()
        applyVisualParams()
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        if (paused) {
            pauseVideoInternal()
        } else if (visibility == View.VISIBLE && boundIsVideo && !isReleased) {
            if (playerPrepared) {
                resumeVideoInternal()
            } else if (textureView.isAvailable) {
                prepareVideo(boundPath, textureView.surfaceTexture)
            }
        }
    }

    fun release() {
        isReleased = true
        stopAndReleasePlayer()
        imageView.setImageDrawable(null)
        boundPath = ""
        boundIsVideo = false
    }

    fun refreshFromConfig(forceReload: Boolean = false) {
        if (!BalgramConfig.isInitialized() || !InputBgMediaManager.isCustomMediaActive()) {
            visibility = View.GONE
            stopAndReleasePlayer()
            imageView.visibility = View.GONE
            textureView.visibility = View.GONE
            boundPath = ""
            boundIsVideo = false
            return
        }

        val path = BalgramConfig.getInputBgMediaPath()
        val isVideo = BalgramConfig.isInputBgMediaVideo()
        val file = File(path)
        if (!file.exists() || !file.isFile) {
            visibility = View.GONE
            stopAndReleasePlayer()
            return
        }

        visibility = View.VISIBLE
        currentRadiusPx = AndroidUtilities.dpf2(BalgramConfig.getInputBgRadiusDp().toFloat())
        invalidateOutline()
        applyVisualParams()

        if (!forceReload && path == boundPath && isVideo == boundIsVideo) {
            if (isVideo && !isPaused && playerPrepared) resumeVideoInternal()
            return
        }

        boundPath = path
        boundIsVideo = isVideo

        if (isVideo) {
            imageView.visibility = View.GONE
            imageView.setImageDrawable(null)
            textureView.visibility = View.VISIBLE
            stopAndReleasePlayer()
            if (textureView.isAvailable) {
                prepareVideo(path, textureView.surfaceTexture)
            }
        } else {
            stopAndReleasePlayer()
            textureView.visibility = View.GONE
            imageView.visibility = View.VISIBLE
            val cached = InputBgMediaManager.getCachedBitmapIfMatches(path)
            if (cached != null) {
                imageView.setImageBitmap(cached)
            }
            val reqW = width.takeIf { it > 0 } ?: AndroidUtilities.displaySize.x
            val reqH = height.takeIf { it > 0 } ?: AndroidUtilities.dp(120f)
            InputBgMediaManager.loadCachedBitmap(path, reqW, reqH) { bmp ->
                if (!isReleased && boundPath == path && !boundIsVideo) {
                    if (bmp != null && !bmp.isRecycled) {
                        imageView.setImageBitmap(bmp)
                    } else {
                        imageView.setImageDrawable(null)
                    }
                }
            }
        }
    }

    private fun applyVisualParams() {
        val alphaPct = BalgramConfig.getInputBgAlphaPercent() / 100f
        alpha = (alphaPct * extraAlpha).coerceIn(0f, 1f)
        val dimPct = BalgramConfig.getInputBgDimPercent() / 100f
        dimOverlay.alpha = dimPct.coerceIn(0f, 0.90f)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        if (!isReleased && boundIsVideo && boundPath.isNotEmpty()) {
            prepareVideo(boundPath, surface)
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        if (videoWidth > 0 && videoHeight > 0) {
            applyCenterCropMatrix(width, height)
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopAndReleasePlayer()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}

    private fun prepareVideo(path: String, st: SurfaceTexture?) {
        if (st == null || isReleased) return
        stopAndReleasePlayer()
        try {
            val surface = Surface(st)
            videoSurface = surface
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setDataSource(path)
            mp.setSurface(surface)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoWidth = w
                    videoHeight = h
                    applyCenterCropMatrix(textureView.width, textureView.height)
                }
            }
            mp.setOnPreparedListener { player ->
                if (isReleased || mediaPlayer !== player) {
                    try {
                        player.release()
                    } catch (_: Throwable) {
                    }
                    return@setOnPreparedListener
                }
                playerPrepared = true
                videoWidth = player.videoWidth
                videoHeight = player.videoHeight
                if (videoWidth > 0 && videoHeight > 0) {
                    applyCenterCropMatrix(textureView.width, textureView.height)
                }
                if (!isPaused && windowVisibility == View.VISIBLE) {
                    try {
                        player.start()
                    } catch (_: Throwable) {
                    }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                stopAndReleasePlayer()
                true
            }
            mp.prepareAsync()
        } catch (_: Throwable) {
            stopAndReleasePlayer()
        }
    }

    private fun applyCenterCropMatrix(viewW: Int, viewH: Int) {
        if (viewW <= 0 || viewH <= 0 || videoWidth <= 0 || videoHeight <= 0) return
        val scaleX = viewW.toFloat() / videoWidth.toFloat()
        val scaleY = viewH.toFloat() / videoHeight.toFloat()
        val maxScale = maxOf(scaleX, scaleY)
        val scaledW = videoWidth * maxScale
        val scaledH = videoHeight * maxScale
        val dx = (viewW - scaledW) / 2f
        val dy = (viewH - scaledH) / 2f
        val matrix = Matrix().apply {
            setScale(scaledW / viewW.toFloat(), scaledH / viewH.toFloat())
            postTranslate(dx, dy)
        }
        textureView.setTransform(matrix)
    }

    private fun pauseVideoInternal() {
        val mp = mediaPlayer ?: return
        if (!playerPrepared) return
        try {
            if (mp.isPlaying) mp.pause()
        } catch (_: Throwable) {
        }
    }

    private fun resumeVideoInternal() {
        val mp = mediaPlayer ?: return
        if (!playerPrepared) return
        try {
            if (!mp.isPlaying) mp.start()
        } catch (_: Throwable) {
        }
    }

    private fun stopAndReleasePlayer() {
        playerPrepared = false
        videoWidth = 0
        videoHeight = 0
        mediaPlayer?.let { mp ->
            try {
                mp.setOnPreparedListener(null)
                mp.setOnVideoSizeChangedListener(null)
                mp.setOnErrorListener(null)
                if (mp.isPlaying) mp.stop()
            } catch (_: Throwable) {
            }
            try {
                mp.release()
            } catch (_: Throwable) {
            }
        }
        mediaPlayer = null
        videoSurface?.let { s ->
            try {
                s.release()
            } catch (_: Throwable) {
            }
        }
        videoSurface = null
    }
}
