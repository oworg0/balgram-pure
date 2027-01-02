package com.balgram.pure.seasonal

import android.content.Context
import android.graphics.Canvas
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.balgram.pure.seasonal.SeasonalThemeManager.SeasonalTheme
import com.balgram.pure.ui.theme.PureThemeManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.ActionBar.Theme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, non-interactive seasonal & holiday overlay drawn in the upper header zone.
 * - Zero object allocations inside `onDraw` / animation tick.
 * - Automatically pauses on detach, view hidden, fragment pause, or app background.
 * - Halves particle count and caps frame rate (~30fps) on low-performance / power-saver devices.
 * - Automatically hidden when disabled, in Classic Design, or when animations are turned off.
 */
class SeasonalOverlayView(context: Context) : View(context), Choreographer.FrameCallback {

    companion object {
        private const val MAX_PARTICLES = 36
        private const val MAX_BURST_SPARKS = 28
        private const val MAX_BULBS = 16
        private const val TWO_PI = (PI * 2.0).toFloat()
        private const val MAX_DT_SEC = 0.05f

        // Dark-mode palettes
        private val WINTER_DARK = intArrayOf(0xFFEAF4FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFCDE7FF.toInt())
        private val WINTER_LIGHT = intArrayOf(0xFF7CA4C8.toInt(), 0xFF93B7D8.toInt(), 0xFF6B94BA.toInt())

        private val SPRING_DARK = intArrayOf(0xFFFFB7C5.toInt(), 0xFFFFD1DC.toInt(), 0xFFFFE4EC.toInt(), 0xFFF9A8D4.toInt())
        private val SPRING_LIGHT = intArrayOf(0xFFE5839B.toInt(), 0xFFEE9AB0.toInt(), 0xFFD9728C.toInt(), 0xFFF0A6BC.toInt())

        private val SUMMER_DARK = intArrayOf(0xFFFFD166.toInt(), 0xFFFFE8A3.toInt(), 0xFFFBBF24.toInt())
        private val SUMMER_LIGHT = intArrayOf(0xFFD97706.toInt(), 0xFFF59E0B.toInt(), 0xFFEA8A00.toInt())

        private val AUTUMN_DARK = intArrayOf(0xFFEAB308.toInt(), 0xFFF59E0B.toInt(), 0xFFD97706.toInt(), 0xFFEA580C.toInt(), 0xFFDC6B4A.toInt())
        private val AUTUMN_LIGHT = intArrayOf(0xFFCA8A04.toInt(), 0xFFD97706.toInt(), 0xFFB45309.toInt(), 0xFFC2410C.toInt(), 0xFFA64B2A.toInt())

        private val NY_BULBS_DARK = intArrayOf(0xFFFFD166.toInt(), 0xFFFF6B6B.toInt(), 0xFF34D399.toInt(), 0xFF7DD3FC.toInt(), 0xFFFFF3C4.toInt())
        private val NY_BULBS_LIGHT = intArrayOf(0xFFD97706.toInt(), 0xFFDC2626.toInt(), 0xFF059669.toInt(), 0xFF0284C7.toInt(), 0xFFF59E0B.toInt())

        private val TG_BDAY_DARK = intArrayOf(0xFF2AABEE.toInt(), 0xFF5BC5F2.toInt(), 0xFFA5E4FF.toInt(), 0xFFFFFFFF.toInt())
        private val TG_BDAY_LIGHT = intArrayOf(0xFF0284C7.toInt(), 0xFF229ED9.toInt(), 0xFF38BDF8.toInt(), 0xFF64748B.toInt())

        private val BG_BDAY_DARK = intArrayOf(0xFF10B981.toInt(), 0xFF22C58B.toInt(), 0xFF34D399.toInt(), 0xFFFBBF24.toInt(), 0xFFF59E0B.toInt(), 0xFFFFF3C4.toInt())
        private val BG_BDAY_LIGHT = intArrayOf(0xFF059669.toInt(), 0xFF10B981.toInt(), 0xFF0D9488.toInt(), 0xFFD97706.toInt(), 0xFFB45309.toInt(), 0xFFEAB308.toInt())

        private val HALLOWEEN_DARK = intArrayOf(0xFFF97316.toInt(), 0xFFFB923C.toInt(), 0xFFA78BFA.toInt(), 0xFFFDBA74.toInt())
        private val HALLOWEEN_LIGHT = intArrayOf(0xFFEA580C.toInt(), 0xFF7C3AED.toInt(), 0xFFD97706.toInt(), 0xFF9333EA.toInt())
    }

    // Reusable drawing tools (zero allocations in onDraw)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = AndroidUtilities.dpf2(1.1f).coerceAtLeast(1.5f)
    }
    private val rectF = RectF()
    private val garlandPath = Path()
    private val leafPath = Path()
    private val batPath = Path()

    // Cached shaders rebuilt ONLY on size/theme/mode changes
    private var primaryGlowShader: Shader? = null
    private var secondaryGlowShader: Shader? = null
    private var shaderTheme: SeasonalTheme = SeasonalTheme.NONE
    private var shaderDark: Boolean = false
    private var shaderW: Int = 0
    private var shaderH: Int = 0
    private var shaderTopInset: Int = -1

    // Pre-allocated particle pools
    private val px = FloatArray(MAX_PARTICLES)
    private val py = FloatArray(MAX_PARTICLES)
    private val pvx = FloatArray(MAX_PARTICLES)
    private val pvy = FloatArray(MAX_PARTICLES)
    private val pSize = FloatArray(MAX_PARTICLES)
    private val pAlpha = FloatArray(MAX_PARTICLES)
    private val pPhase = FloatArray(MAX_PARTICLES)
    private val pSwayAmp = FloatArray(MAX_PARTICLES)
    private val pSwaySpeed = FloatArray(MAX_PARTICLES)
    private val pRot = FloatArray(MAX_PARTICLES)
    private val pRotSpeed = FloatArray(MAX_PARTICLES)
    private val pLayer = IntArray(MAX_PARTICLES)
    private val pColorIdx = IntArray(MAX_PARTICLES)

    // Pre-allocated celebratory burst spark pool (telegram_bday / balgram_bday)
    private val bx = FloatArray(MAX_BURST_SPARKS)
    private val by = FloatArray(MAX_BURST_SPARKS)
    private val bvx = FloatArray(MAX_BURST_SPARKS)
    private val bvy = FloatArray(MAX_BURST_SPARKS)
    private val bLife = FloatArray(MAX_BURST_SPARKS)
    private val bMaxLife = FloatArray(MAX_BURST_SPARKS)
    private val bSize = FloatArray(MAX_BURST_SPARKS)
    private val bColorIdx = IntArray(MAX_BURST_SPARKS)

    // Pre-allocated garland bulb positions
    private val bulbX = FloatArray(MAX_BULBS)
    private val bulbY = FloatArray(MAX_BULBS)
    private val bulbPhase = FloatArray(MAX_BULBS)
    private val bulbColorIdx = IntArray(MAX_BULBS)
    private var bulbCount = 0

    // State
    private var activeTheme: SeasonalTheme = SeasonalTheme.NONE
    private var isDarkMode: Boolean = true
    private var lowPerfMode: Boolean = false
    private var activeParticleCount: Int = 0
    private var topInsetPx: Int = 0
    private var useAutoStatusBarInset: Boolean = true
    private var hostResumed: Boolean = true
    private var attached: Boolean = false
    private var frameScheduled: Boolean = false
    private var destroyed: Boolean = false
    private var lastFrameNanos: Long = 0L
    private var elapsedSec: Float = 0f
    private var nextBurstTimer: Float = 0.8f
    private var burstSideToggle: Boolean = false
    private var skipFrameToggle: Boolean = false
    private var randState: Int = 0x5EED1234
    private val density = context.resources.displayMetrics.density.coerceAtLeast(1f)

    private val seasonalListener = SeasonalThemeManager.Listener {
        syncState()
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setWillNotDraw(false)
        buildUnitPaths()
        syncState()
    }

    private fun resolveStatusBarHeightPx(): Int {
        return try {
            val insets = ViewCompat.getRootWindowInsets(this)
            val top = insets?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
            if (top > 0) top else AndroidUtilities.getStatusBarHeight(context)
        } catch (_: Throwable) {
            0
        }
    }

    private fun buildUnitPaths() {
        // Minimalist symmetric autumn leaf centered at (0, 0), radius ~1.0
        leafPath.reset()
        leafPath.moveTo(0f, -1.15f)
        leafPath.cubicTo(0.85f, -0.55f, 0.95f, 0.35f, 0f, 1.05f)
        leafPath.cubicTo(-0.95f, 0.35f, -0.85f, -0.55f, 0f, -1.15f)
        leafPath.close()

        // Minimalist subtle crescent/bat silhouette centered at (0, 0), width ~2.4
        batPath.reset()
        batPath.moveTo(0f, 0.22f)
        batPath.cubicTo(-0.35f, -0.15f, -0.75f, -0.45f, -1.25f, -0.12f)
        batPath.cubicTo(-0.9f, 0.0f, -0.62f, 0.22f, -0.42f, 0.42f)
        batPath.cubicTo(-0.22f, 0.22f, -0.08f, 0.36f, 0f, 0.48f)
        batPath.cubicTo(0.08f, 0.36f, 0.22f, 0.22f, 0.42f, 0.42f)
        batPath.cubicTo(0.62f, 0.22f, 0.9f, 0.0f, 1.25f, -0.12f)
        batPath.cubicTo(0.75f, -0.45f, 0.35f, -0.15f, 0f, 0.22f)
        batPath.close()
    }

    private fun nextFloat(): Float {
        var x = randState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        randState = x
        return ((x ushr 8) and 0xFFFFFF) / 16777216f
    }

    private fun resolveIsDark(): Boolean {
        return PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    fun setTopInsetPx(insetPx: Int) {
        useAutoStatusBarInset = false
        val safe = insetPx.coerceAtLeast(0)
        if (topInsetPx != safe) {
            topInsetPx = safe
            rebuildGeometryAndShaders()
            invalidate()
        }
    }

    fun refreshAppearance() {
        syncState()
    }

    fun onHostResume() {
        if (destroyed) return
        hostResumed = true
        syncState()
    }

    fun onHostPause() {
        hostResumed = false
        stopLoop()
    }

    fun destroy() {
        destroyed = true
        hostResumed = false
        stopLoop()
        SeasonalThemeManager.removeListener(seasonalListener)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        SeasonalThemeManager.addListener(seasonalListener)
        syncState()
    }

    override fun onDetachedFromWindow() {
        attached = false
        stopLoop()
        SeasonalThemeManager.removeListener(seasonalListener)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) {
            syncState()
        } else {
            stopLoop()
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) {
            updateLoopState()
        } else {
            stopLoop()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (useAutoStatusBarInset && topInsetPx <= 0) {
            topInsetPx = resolveStatusBarHeightPx()
        }
        rebuildGeometryAndShaders()
        if (activeTheme != SeasonalTheme.NONE && w > 0 && h > 0) {
            seedParticles(activeTheme, scatterVertically = true)
        }
        updateLoopState()
    }

    private fun syncState() {
        if (destroyed) return
        val newTheme = SeasonalThemeManager.getRenderTheme()
        val newDark = resolveIsDark()
        val newLowPerf = SeasonalThemeManager.isLowPerformanceMode(context)

        val themeChanged = newTheme != activeTheme
        val darkChanged = newDark != isDarkMode
        val perfChanged = newLowPerf != lowPerfMode

        activeTheme = newTheme
        isDarkMode = newDark
        lowPerfMode = newLowPerf

        if (activeTheme == SeasonalTheme.NONE) {
            visibility = GONE
            stopLoop()
            return
        }

        visibility = VISIBLE
        activeParticleCount = computeParticleCount(activeTheme, lowPerfMode)

        if (themeChanged || perfChanged) {
            seedParticles(activeTheme, scatterVertically = true)
            resetBursts()
        }
        if (themeChanged || darkChanged || width != shaderW || height != shaderH || topInsetPx != shaderTopInset) {
            rebuildGeometryAndShaders()
        }
        updateLoopState()
        invalidate()
    }

    private fun computeParticleCount(theme: SeasonalTheme, lowPerf: Boolean): Int {
        val base = when (theme) {
            SeasonalTheme.WINTER -> 32
            SeasonalTheme.SPRING -> 20
            SeasonalTheme.SUMMER -> 14
            SeasonalTheme.AUTUMN -> 16
            SeasonalTheme.NEW_YEAR -> 22
            SeasonalTheme.TELEGRAM_BDAY -> 22
            SeasonalTheme.BALGRAM_BDAY -> 24
            SeasonalTheme.HALLOWEEN -> 14
            SeasonalTheme.NONE -> 0
        }
        if (base == 0) return 0
        if (!lowPerf) return base
        val perf = try {
            org.telegram.messenger.SharedConfig.getDevicePerformanceClass()
        } catch (_: Throwable) {
            org.telegram.messenger.SharedConfig.PERFORMANCE_CLASS_AVERAGE
        }
        return if (perf == org.telegram.messenger.SharedConfig.PERFORMANCE_CLASS_LOW) {
            (base / 3).coerceAtLeast(5)
        } else {
            (base / 2).coerceAtLeast(6)
        }
    }

    private fun shouldRunLoop(): Boolean {
        return !destroyed &&
            attached &&
            hostResumed &&
            SeasonalThemeManager.isAppResumed() &&
            windowVisibility == VISIBLE &&
            visibility == VISIBLE &&
            activeTheme != SeasonalTheme.NONE &&
            SeasonalThemeManager.shouldRenderDecorations() &&
            width > 0 &&
            height > 0
    }

    private fun updateLoopState() {
        if (shouldRunLoop()) {
            if (!frameScheduled) {
                lastFrameNanos = 0L
                frameScheduled = true
                Choreographer.getInstance().postFrameCallback(this)
            }
        } else {
            stopLoop()
        }
    }

    private fun stopLoop() {
        if (frameScheduled) {
            frameScheduled = false
            Choreographer.getInstance().removeFrameCallback(this)
        }
        lastFrameNanos = 0L
    }

    override fun doFrame(frameTimeNanos: Long) {
        frameScheduled = false
        if (!shouldRunLoop()) {
            lastFrameNanos = 0L
            return
        }

        // Throttle to ~30fps on low-performance / power-saver devices
        if (lowPerfMode) {
            skipFrameToggle = !skipFrameToggle
            if (skipFrameToggle) {
                frameScheduled = true
                Choreographer.getInstance().postFrameCallback(this)
                return
            }
        }

        val dt = if (lastFrameNanos == 0L) {
            0.016f
        } else {
            ((frameTimeNanos - lastFrameNanos) * 1e-9f).coerceIn(0.001f, MAX_DT_SEC)
        }
        lastFrameNanos = frameTimeNanos
        elapsedSec += dt

        stepParticles(dt)
        invalidate()

        frameScheduled = true
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun resetBursts() {
        for (i in 0 until MAX_BURST_SPARKS) {
            bLife[i] = 0f
            bMaxLife[i] = 0f
        }
        nextBurstTimer = 0.7f
    }

    private fun seedParticles(theme: SeasonalTheme, scatterVertically: Boolean) {
        val w = width.toFloat().coerceAtLeast(360f * density)
        val h = height.toFloat().coerceAtLeast(200f * density)
        val count = activeParticleCount.coerceIn(0, MAX_PARTICLES)
        for (i in 0 until count) {
            respawnParticle(i, theme, w, h, scatterVertically)
        }
    }

    private fun respawnParticle(i: Int, theme: SeasonalTheme, w: Float, h: Float, scatterY: Boolean) {
        px[i] = nextFloat() * w
        pPhase[i] = nextFloat() * TWO_PI
        pRot[i] = nextFloat() * 360f
        val r = nextFloat()

        when (theme) {
            SeasonalTheme.WINTER -> {
                val layer = if (r < 0.50f) 0 else if (r < 0.85f) 1 else 2
                pLayer[i] = layer
                pSize[i] = when (layer) {
                    0 -> (1.1f + nextFloat() * 1.1f) * density
                    1 -> (2.0f + nextFloat() * 1.4f) * density
                    else -> (3.6f + nextFloat() * 1.9f) * density
                }
                pvy[i] = (when (layer) {
                    0 -> 15f + nextFloat() * 12f
                    1 -> 24f + nextFloat() * 16f
                    else -> 32f + nextFloat() * 18f
                }) * density
                pvx[i] = (-4f + nextFloat() * 8f) * density
                pSwayAmp[i] = (6f + nextFloat() * 14f) * density
                pSwaySpeed[i] = 0.7f + nextFloat() * 1.0f
                pRotSpeed[i] = (-22f + nextFloat() * 44f)
                pAlpha[i] = when (layer) {
                    0 -> 0.25f + nextFloat() * 0.20f
                    1 -> 0.40f + nextFloat() * 0.22f
                    else -> 0.48f + nextFloat() * 0.22f
                }
                pColorIdx[i] = i % WINTER_DARK.size
                py[i] = if (scatterY) nextFloat() * h else -pSize[i] * 2f
            }

            SeasonalTheme.SPRING -> {
                pLayer[i] = if (r < 0.65f) 0 else 1
                pSize[i] = (3.4f + nextFloat() * 3.2f) * density
                pvy[i] = (18f + nextFloat() * 18f) * density
                pvx[i] = (8f + nextFloat() * 14f) * density
                pSwayAmp[i] = (10f + nextFloat() * 18f) * density
                pSwaySpeed[i] = 0.8f + nextFloat() * 0.9f
                pRotSpeed[i] = (-38f + nextFloat() * 76f)
                pAlpha[i] = 0.34f + nextFloat() * 0.30f
                pColorIdx[i] = i % SPRING_DARK.size
                py[i] = if (scatterY) nextFloat() * h else -pSize[i] * 2f
                if (!scatterY && nextFloat() < 0.3f) {
                    px[i] = -pSize[i] * 2f
                    py[i] = nextFloat() * h * 0.55f
                }
            }

            SeasonalTheme.SUMMER -> {
                pLayer[i] = if (r < 0.6f) 0 else 1
                pSize[i] = (1.6f + nextFloat() * 2.2f) * density
                pvy[i] = (-5f + nextFloat() * 10f) * density
                pvx[i] = (-8f + nextFloat() * 16f) * density
                pSwayAmp[i] = (8f + nextFloat() * 14f) * density
                pSwaySpeed[i] = 0.5f + nextFloat() * 0.8f
                pRotSpeed[i] = 0f
                pAlpha[i] = 0.25f + nextFloat() * 0.42f
                pColorIdx[i] = i % SUMMER_DARK.size
                py[i] = (0.08f + nextFloat() * 0.58f) * h
            }

            SeasonalTheme.AUTUMN -> {
                pLayer[i] = if (r < 0.6f) 0 else 1
                pSize[i] = (4.2f + nextFloat() * 3.4f) * density
                pvy[i] = (19f + nextFloat() * 17f) * density
                pvx[i] = (-9f + nextFloat() * 18f) * density
                pSwayAmp[i] = (14f + nextFloat() * 20f) * density
                pSwaySpeed[i] = 0.9f + nextFloat() * 0.9f
                pRotSpeed[i] = (-55f + nextFloat() * 110f)
                pAlpha[i] = 0.38f + nextFloat() * 0.30f
                pColorIdx[i] = i % AUTUMN_DARK.size
                py[i] = if (scatterY) nextFloat() * h else -pSize[i] * 2f
            }

            SeasonalTheme.NEW_YEAR -> {
                // Mix of soft snow (layer 0/1) and tiny warm sparkles (layer 2)
                val layer = if (r < 0.55f) 0 else if (r < 0.80f) 1 else 2
                pLayer[i] = layer
                pSize[i] = when (layer) {
                    0 -> (1.2f + nextFloat() * 1.1f) * density
                    1 -> (2.2f + nextFloat() * 1.4f) * density
                    else -> (1.8f + nextFloat() * 1.3f) * density
                }
                pvy[i] = (when (layer) {
                    0 -> 14f + nextFloat() * 11f
                    1 -> 22f + nextFloat() * 15f
                    else -> 12f + nextFloat() * 12f
                }) * density
                pvx[i] = (-4f + nextFloat() * 8f) * density
                pSwayAmp[i] = (5f + nextFloat() * 12f) * density
                pSwaySpeed[i] = 0.7f + nextFloat() * 1.0f
                pRotSpeed[i] = 0f
                pAlpha[i] = if (layer == 2) 0.45f + nextFloat() * 0.35f else 0.30f + nextFloat() * 0.28f
                pColorIdx[i] = i % NY_BULBS_DARK.size
                py[i] = if (scatterY) (topInsetPx + nextFloat() * (h - topInsetPx - 28f * density).coerceAtLeast(1f)) else (topInsetPx + 14f * density)
            }

            SeasonalTheme.TELEGRAM_BDAY,
            SeasonalTheme.BALGRAM_BDAY -> {
                val layer = if (r < 0.65f) 0 else 1 // 0 = confetti ribbon, 1 = glowing spark
                pLayer[i] = layer
                pSize[i] = if (layer == 0) (3.2f + nextFloat() * 2.2f) * density else (1.7f + nextFloat() * 1.4f) * density
                pvy[i] = (18f + nextFloat() * 22f) * density
                pvx[i] = (-8f + nextFloat() * 16f) * density
                pSwayAmp[i] = (8f + nextFloat() * 14f) * density
                pSwaySpeed[i] = 1.0f + nextFloat() * 1.3f
                pRotSpeed[i] = (-85f + nextFloat() * 170f)
                pAlpha[i] = 0.36f + nextFloat() * 0.36f
                pColorIdx[i] = i % if (theme == SeasonalTheme.TELEGRAM_BDAY) TG_BDAY_DARK.size else BG_BDAY_DARK.size
                py[i] = if (scatterY) nextFloat() * h else -pSize[i] * 2f
            }

            SeasonalTheme.HALLOWEEN -> {
                // Layer 0 = rising warm embers, Layer 1 = rare subtle drifting bat silhouettes
                val layer = if (i < (if (lowPerfMode) 2 else 3)) 1 else 0
                pLayer[i] = layer
                if (layer == 1) {
                    pSize[i] = (7.5f + nextFloat() * 3.5f) * density
                    val goRight = (i % 2 == 0)
                    px[i] = if (scatterY) nextFloat() * w else if (goRight) -24f * density else w + 24f * density
                    py[i] = topInsetPx + (14f + nextFloat() * 58f) * density
                    pvx[i] = (if (goRight) 1f else -1f) * (13f + nextFloat() * 11f) * density
                    pvy[i] = 0f
                    pSwayAmp[i] = (5f + nextFloat() * 7f) * density
                    pSwaySpeed[i] = 1.1f + nextFloat() * 0.8f
                    pRotSpeed[i] = 0f
                    pAlpha[i] = 0.22f + nextFloat() * 0.14f
                } else {
                    pSize[i] = (1.5f + nextFloat() * 1.7f) * density
                    py[i] = if (scatterY) (topInsetPx + nextFloat() * (h - topInsetPx - 32f * density).coerceAtLeast(1f)) else h * 0.70f
                    pvx[i] = (-5f + nextFloat() * 10f) * density
                    pvy[i] = -(14f + nextFloat() * 16f) * density
                    pSwayAmp[i] = (5f + nextFloat() * 10f) * density
                    pSwaySpeed[i] = 0.8f + nextFloat() * 1.0f
                    pRotSpeed[i] = 0f
                    pAlpha[i] = 0.30f + nextFloat() * 0.38f
                    pColorIdx[i] = i % HALLOWEEN_DARK.size
                }
            }

            SeasonalTheme.NONE -> {}
        }
    }

    private fun triggerCelebrationBurst(w: Float, h: Float) {
        val originX = if (burstSideToggle) w * (0.20f + nextFloat() * 0.16f) else w * (0.64f + nextFloat() * 0.16f)
        burstSideToggle = !burstSideToggle
        val originY = topInsetPx + (32f + nextFloat() * 44f) * density
        val maxSpawn = if (lowPerfMode) 10 else 16
        val colorCount = if (activeTheme == SeasonalTheme.TELEGRAM_BDAY) TG_BDAY_DARK.size else BG_BDAY_DARK.size

        var spawned = 0
        for (i in 0 until MAX_BURST_SPARKS) {
            if (bLife[i] <= 0f) {
                val angle = (spawned.toFloat() / maxSpawn) * TWO_PI + (nextFloat() - 0.5f) * 0.35f
                val speed = (38f + nextFloat() * 58f) * density
                bx[i] = originX
                by[i] = originY
                bvx[i] = cos(angle) * speed
                bvy[i] = sin(angle) * speed - 12f * density
                val life = 1.0f + nextFloat() * 0.7f
                bLife[i] = life
                bMaxLife[i] = life
                bSize[i] = (1.6f + nextFloat() * 1.8f) * density
                bColorIdx[i] = spawned % colorCount
                spawned++
                if (spawned >= maxSpawn) break
            }
        }
    }

    private fun stepParticles(dt: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val count = activeParticleCount
        val pad = 28f * density
        for (i in 0 until count) {
            pPhase[i] += pSwaySpeed[i] * dt
            px[i] += pvx[i] * dt
            py[i] += pvy[i] * dt
            pRot[i] += pRotSpeed[i] * dt

            if (activeTheme == SeasonalTheme.SUMMER) {
                if (px[i] < -pad) px[i] = w + pad
                if (px[i] > w + pad) px[i] = -pad
                if (py[i] < topInsetPx * 0.3f) pvy[i] = kotlin.math.abs(pvy[i])
                if (py[i] > h * 0.68f) pvy[i] = -kotlin.math.abs(pvy[i])
            } else if (activeTheme == SeasonalTheme.HALLOWEEN) {
                if (pLayer[i] == 1) {
                    if (px[i] < -pad * 1.4f || px[i] > w + pad * 1.4f) {
                        respawnParticle(i, activeTheme, w, h, scatterY = false)
                    }
                } else {
                    if (py[i] < -pad || px[i] < -pad || px[i] > w + pad) {
                        respawnParticle(i, activeTheme, w, h, scatterY = false)
                    }
                }
            } else {
                if (py[i] > h + pad || px[i] > w + pad * 1.5f || px[i] < -pad * 1.5f) {
                    respawnParticle(i, activeTheme, w, h, scatterY = false)
                }
            }
        }

        if (activeTheme == SeasonalTheme.TELEGRAM_BDAY || activeTheme == SeasonalTheme.BALGRAM_BDAY) {
            nextBurstTimer -= dt
            if (nextBurstTimer <= 0f) {
                triggerCelebrationBurst(w, h)
                nextBurstTimer = if (lowPerfMode) 4.8f + nextFloat() * 1.4f else 3.4f + nextFloat() * 1.2f
            }
            val gravity = 46f * density
            val drag = 1f - 1.1f * dt
            for (i in 0 until MAX_BURST_SPARKS) {
                if (bLife[i] > 0f) {
                    bLife[i] -= dt
                    bx[i] += bvx[i] * dt
                    by[i] += bvy[i] * dt
                    bvx[i] *= drag
                    bvy[i] = bvy[i] * drag + gravity * dt
                }
            }
        }
    }

    private fun applyVerticalEdgeMask(shader: Shader, hf: Float): Shader {
        val fadeEndPx = (hf - 24f * density).coerceAtLeast(hf * 0.50f)
        val fadeEndStop = (fadeEndPx / hf).coerceIn(0.42f, 0.99f)
        val fadeStartStop = (fadeEndStop * 0.38f).coerceIn(0.14f, 0.42f)
        val span = (fadeEndStop - fadeStartStop).coerceAtLeast(0.05f)
        val stops = floatArrayOf(
            0f,
            fadeStartStop,
            fadeStartStop + span * 0.25f,
            fadeStartStop + span * 0.50f,
            fadeStartStop + span * 0.76f,
            fadeEndStop,
            1f
        )
        val maskColors = intArrayOf(
            0xFFFFFFFF.toInt(),
            0xFFFFFFFF.toInt(),
            0xB8FFFFFF.toInt(),
            0x66FFFFFF.toInt(),
            0x22FFFFFF.toInt(),
            0x00FFFFFF,
            0x00FFFFFF
        )
        val mask = LinearGradient(0f, 0f, 0f, hf, maskColors, stops, Shader.TileMode.CLAMP)
        return ComposeShader(shader, mask, PorterDuff.Mode.DST_IN)
    }

    private fun rebuildGeometryAndShaders() {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        shaderW = w
        shaderH = h
        shaderTopInset = topInsetPx
        shaderTheme = activeTheme
        shaderDark = isDarkMode

        primaryGlowShader = null
        secondaryGlowShader = null
        bulbCount = 0

        val wf = w.toFloat()
        val hf = h.toFloat()
        val baseY = topInsetPx.toFloat()
        val safeGlowSpan = (hf - 26f * density).coerceAtLeast(hf * 0.55f)

        when (activeTheme) {
            SeasonalTheme.WINTER -> {
                val c = if (isDarkMode) ColorUtils.setAlphaComponent(0xFF93C5FD.toInt(), 24)
                else ColorUtils.setAlphaComponent(0xFF60A5FA.toInt(), 20)
                val r = minOf(wf * 0.68f, (safeGlowSpan - baseY * 0.5f).coerceAtLeast(hf * 0.52f))
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.5f, baseY, r,
                        c, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.SPRING -> {
                val c = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFFFB7C5.toInt(), 32)
                else ColorUtils.setAlphaComponent(0xFFF472B6.toInt(), 24)
                val r = minOf(wf * 0.58f, safeGlowSpan * 0.88f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.88f, baseY + 14f * density, r,
                        c, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.SUMMER -> {
                val core = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFFFD166.toInt(), 48)
                else ColorUtils.setAlphaComponent(0xFFF59E0B.toInt(), 38)
                val mid = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFFBBF24.toInt(), 18)
                else ColorUtils.setAlphaComponent(0xFFFBBF24.toInt(), 14)
                val r = minOf(wf * 0.64f, safeGlowSpan * 0.90f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.90f, baseY + 14f * density, r,
                        intArrayOf(core, mid, 0x00000000),
                        floatArrayOf(0f, 0.42f, 1f),
                        Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.AUTUMN -> {
                val c = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFD97706.toInt(), 30)
                else ColorUtils.setAlphaComponent(0xFFF59E0B.toInt(), 22)
                val r = minOf(wf * 0.60f, safeGlowSpan * 0.88f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.16f, baseY + 12f * density, r,
                        c, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.NEW_YEAR -> {
                // Keep scalloped garland wire & bulbs tight along the top edge above ActionBar title text
                garlandPath.reset()
                val startY = baseY + 0.5f * density
                val sag = 3.8f * density
                val swags = 4
                val swagW = wf / swags
                garlandPath.moveTo(0f, startY)
                for (s in 0 until swags) {
                    val x0 = s * swagW
                    val cx = x0 + swagW * 0.5f
                    val x1 = (s + 1) * swagW
                    garlandPath.quadTo(cx, startY + sag * 2f, x1, startY)
                }

                // Sample evenly spaced bulb positions directly on the quadratic Bézier arcs
                val perSwag = if (wf >= 420f * density) 4 else 3
                var idx = 0
                for (s in 0 until swags) {
                    val x0 = s * swagW
                    val cx = x0 + swagW * 0.5f
                    val x1 = (s + 1) * swagW
                    for (k in 0 until perSwag) {
                        if (idx >= MAX_BULBS) break
                        val t = (k + 0.5f) / perSwag
                        val omt = 1f - t
                        bulbX[idx] = omt * omt * x0 + 2f * omt * t * cx + t * t * x1
                        bulbY[idx] = omt * omt * startY + 2f * omt * t * (startY + sag * 2f) + t * t * startY + 2.0f * density
                        bulbPhase[idx] = idx * 0.92f
                        bulbColorIdx[idx] = idx % NY_BULBS_DARK.size
                        idx++
                    }
                }
                bulbCount = idx

                val nyGlow = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFFFD166.toInt(), 20)
                else ColorUtils.setAlphaComponent(0xFFF59E0B.toInt(), 14)
                val r = minOf(wf * 0.64f, safeGlowSpan * 0.85f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.5f, startY + 6f * density, r,
                        nyGlow, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.TELEGRAM_BDAY -> {
                val c = if (isDarkMode) ColorUtils.setAlphaComponent(0xFF2AABEE.toInt(), 28)
                else ColorUtils.setAlphaComponent(0xFF229ED9.toInt(), 20)
                val r = minOf(wf * 0.64f, safeGlowSpan * 0.88f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.5f, baseY + 10f * density, r,
                        c, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.BALGRAM_BDAY -> {
                val em = if (isDarkMode) ColorUtils.setAlphaComponent(0xFF10B981.toInt(), 32)
                else ColorUtils.setAlphaComponent(0xFF10B981.toInt(), 22)
                val gold = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFFBBF24.toInt(), 24)
                else ColorUtils.setAlphaComponent(0xFFD97706.toInt(), 18)
                val r1 = minOf(wf * 0.54f, safeGlowSpan * 0.86f)
                val r2 = minOf(wf * 0.52f, safeGlowSpan * 0.84f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.22f, baseY + 10f * density, r1,
                        em, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
                secondaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.80f, baseY + 14f * density, r2,
                        gold, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.HALLOWEEN -> {
                val orange = if (isDarkMode) ColorUtils.setAlphaComponent(0xFFF97316.toInt(), 38)
                else ColorUtils.setAlphaComponent(0xFFEA580C.toInt(), 24)
                val violet = if (isDarkMode) ColorUtils.setAlphaComponent(0xFF8B5CF6.toInt(), 36)
                else ColorUtils.setAlphaComponent(0xFF7C3AED.toInt(), 22)
                val r = minOf(wf * 0.56f, safeGlowSpan * 0.86f)
                primaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.16f, baseY + 14f * density, r,
                        orange, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
                secondaryGlowShader = applyVerticalEdgeMask(
                    RadialGradient(
                        wf * 0.84f, baseY + 14f * density, r,
                        violet, 0x00000000, Shader.TileMode.CLAMP
                    ),
                    hf
                )
            }

            SeasonalTheme.NONE -> {
                // no-op
            }
        }
    }

    private fun verticalFade(y: Float, h: Float, marginPx: Float = 0f): Float {
        if (h <= 0f) return 1f
        val safeEnd = (h - 24f * density - marginPx).coerceAtLeast(h * 0.45f)
        val fadeStart = (safeEnd * 0.45f).coerceAtLeast(0f)
        if (y <= fadeStart) return 1f
        if (y >= safeEnd) return 0f
        val t = (y - fadeStart) / (safeEnd - fadeStart).coerceAtLeast(1f)
        val smooth = 1f - t * t * (3f - 2f * t)
        return smooth * smooth
    }

    private fun horizontalFade(x: Float, w: Float, marginPx: Float = 0f): Float {
        if (w <= 0f) return 1f
        val edge = (10f * density + marginPx).coerceAtLeast(1f)
        val dist = minOf(x, w - x)
        if (dist >= edge) return 1f
        if (dist <= 0f) return 0f
        val t = dist / edge
        return t * t * (3f - 2f * t)
    }

    override fun onDraw(canvas: Canvas) {
        val theme = activeTheme
        if (theme == SeasonalTheme.NONE || width <= 0 || height <= 0) return

        val wf = width.toFloat()
        val hf = height.toFloat()

        // 1. Ambient radial glow (precomputed shader, zero allocation)
        val pShader = primaryGlowShader
        if (pShader != null) {
            glowPaint.shader = pShader
            val breathe = when (theme) {
                SeasonalTheme.SUMMER -> 0.86f + 0.14f * sin(elapsedSec * 1.05f)
                SeasonalTheme.HALLOWEEN -> 0.85f + 0.15f * sin(elapsedSec * 1.25f)
                else -> 1f
            }
            glowPaint.alpha = (255f * breathe).toInt().coerceIn(0, 255)
            canvas.drawRect(0f, 0f, wf, hf, glowPaint)
        }
        val sShader = secondaryGlowShader
        if (sShader != null) {
            glowPaint.shader = sShader
            val breathe2 = if (theme == SeasonalTheme.HALLOWEEN) {
                0.85f + 0.15f * cos(elapsedSec * 1.1f)
            } else {
                1f
            }
            glowPaint.alpha = (255f * breathe2).toInt().coerceIn(0, 255)
            canvas.drawRect(0f, 0f, wf, hf, glowPaint)
        }
        glowPaint.shader = null

        // 2. Theme-specific decorations
        val wfDraw = width.toFloat()
        when (theme) {
            SeasonalTheme.WINTER -> drawWinter(canvas, wfDraw, hf)
            SeasonalTheme.SPRING -> drawSpring(canvas, wfDraw, hf)
            SeasonalTheme.SUMMER -> drawSummer(canvas, wfDraw, hf)
            SeasonalTheme.AUTUMN -> drawAutumn(canvas, wfDraw, hf)
            SeasonalTheme.NEW_YEAR -> drawNewYear(canvas, wfDraw, hf)
            SeasonalTheme.TELEGRAM_BDAY -> drawCelebration(canvas, wfDraw, hf, if (isDarkMode) TG_BDAY_DARK else TG_BDAY_LIGHT)
            SeasonalTheme.BALGRAM_BDAY -> drawCelebration(canvas, wfDraw, hf, if (isDarkMode) BG_BDAY_DARK else BG_BDAY_LIGHT)
            SeasonalTheme.HALLOWEEN -> drawHalloween(canvas, wfDraw, hf)
            SeasonalTheme.NONE -> {}
        }
    }

    private fun drawWinter(canvas: Canvas, w: Float, h: Float) {
        val palette = if (isDarkMode) WINTER_DARK else WINTER_LIGHT
        paint.style = Paint.Style.FILL
        paint.strokeCap = Paint.Cap.ROUND
        val strokeThin = (0.9f * density).coerceAtLeast(1f)
        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + sin(pPhase[i]) * pSwayAmp[i]
            val drawY = py[i]
            val sz = pSize[i]
            val fade = verticalFade(drawY, h, sz) * horizontalFade(drawX, w, sz * 0.5f)
            if (fade <= 0.01f) continue
            val color = palette[pColorIdx[i]]
            val alpha = (pAlpha[i] * fade * 255f).toInt().coerceIn(0, 255)
            paint.color = color
            paint.alpha = alpha
            if (pLayer[i] == 2) {
                // Delicate 6-arm snowflake star
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = strokeThin
                canvas.save()
                canvas.translate(drawX, drawY)
                canvas.rotate(pRot[i])
                canvas.drawLine(-sz, 0f, sz, 0f, paint)
                canvas.rotate(60f)
                canvas.drawLine(-sz, 0f, sz, 0f, paint)
                canvas.rotate(60f)
                canvas.drawLine(-sz, 0f, sz, 0f, paint)
                canvas.restore()
                paint.style = Paint.Style.FILL
            } else {
                canvas.drawCircle(drawX, drawY, sz, paint)
            }
        }
    }

    private fun drawSpring(canvas: Canvas, w: Float, h: Float) {
        val palette = if (isDarkMode) SPRING_DARK else SPRING_LIGHT
        paint.style = Paint.Style.FILL
        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + sin(pPhase[i]) * pSwayAmp[i]
            val drawY = py[i]
            val sz = pSize[i]
            val fade = verticalFade(drawY, h, sz) * horizontalFade(drawX, w, sz * 0.5f)
            if (fade <= 0.01f) continue
            paint.color = palette[pColorIdx[i]]
            paint.alpha = (pAlpha[i] * fade * 255f).toInt().coerceIn(0, 255)
            val flutter = 0.55f + 0.45f * kotlin.math.abs(cos(pPhase[i] * 1.3f))
            canvas.save()
            canvas.translate(drawX, drawY)
            canvas.rotate(pRot[i])
            rectF.set(-sz, -sz * 0.56f * flutter, sz, sz * 0.56f * flutter)
            canvas.drawOval(rectF, paint)
            canvas.restore()
        }
    }

    private fun drawSummer(canvas: Canvas, w: Float, h: Float) {
        val palette = if (isDarkMode) SUMMER_DARK else SUMMER_LIGHT
        paint.style = Paint.Style.FILL
        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + sin(pPhase[i]) * pSwayAmp[i]
            val drawY = py[i] + cos(pPhase[i] * 0.7f) * (pSwayAmp[i] * 0.4f)
            val sz = pSize[i]
            val fade = verticalFade(drawY, h, sz * 2.9f) * horizontalFade(drawX, w, sz * 2.0f)
            if (fade <= 0.01f) continue
            val pulse = 0.5f + 0.5f * sin(elapsedSec * 1.8f + pPhase[i])
            val baseA = pAlpha[i] * fade * (0.45f + 0.55f * pulse)
            paint.color = palette[pColorIdx[i]]
            // Soft outer halo
            paint.alpha = (baseA * 0.30f * 255f).toInt().coerceIn(0, 255)
            canvas.drawCircle(drawX, drawY, sz * 2.9f, paint)
            // Warm glowing core
            paint.alpha = (baseA * 255f).toInt().coerceIn(0, 255)
            canvas.drawCircle(drawX, drawY, sz, paint)
        }
    }

    private fun drawAutumn(canvas: Canvas, w: Float, h: Float) {
        val palette = if (isDarkMode) AUTUMN_DARK else AUTUMN_LIGHT
        paint.style = Paint.Style.FILL
        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + sin(pPhase[i]) * pSwayAmp[i]
            val drawY = py[i]
            val sz = pSize[i]
            val fade = verticalFade(drawY, h, sz * 1.2f) * horizontalFade(drawX, w, sz * 0.5f)
            if (fade <= 0.01f) continue
            val tiltX = 0.58f + 0.42f * kotlin.math.abs(cos(pPhase[i] * 1.2f))
            paint.color = palette[pColorIdx[i]]
            paint.alpha = (pAlpha[i] * fade * 255f).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(drawX, drawY)
            canvas.rotate(pRot[i])
            canvas.scale(sz * tiltX, sz)
            canvas.drawPath(leafPath, paint)
            canvas.restore()
        }
    }

    private fun drawNewYear(canvas: Canvas, w: Float, h: Float) {
        val bulbs = if (isDarkMode) NY_BULBS_DARK else NY_BULBS_LIGHT

        // Soft snowfall / tiny golden sparkles underneath garland
        paint.style = Paint.Style.FILL
        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + sin(pPhase[i]) * pSwayAmp[i]
            val drawY = py[i]
            val sz = pSize[i]
            val fade = verticalFade(drawY, h, sz * 1.2f) * horizontalFade(drawX, w, sz * 0.5f)
            if (fade <= 0.01f) continue
            if (pLayer[i] == 2) {
                val twinkle = 0.35f + 0.65f * kotlin.math.abs(sin(elapsedSec * 2.4f + pPhase[i]))
                paint.color = bulbs[pColorIdx[i]]
                paint.alpha = (pAlpha[i] * twinkle * fade * 255f).toInt().coerceIn(0, 255)
                canvas.drawCircle(drawX, drawY, sz, paint)
            } else {
                paint.color = if (isDarkMode) 0xFFFFFFFF.toInt() else 0xFF7CA4C8.toInt()
                paint.alpha = (pAlpha[i] * fade * 255f).toInt().coerceIn(0, 255)
                canvas.drawCircle(drawX, drawY, sz, paint)
            }
        }

        // Thin delicate garland wire along top edge
        wirePaint.color = if (isDarkMode) 0x55E2E8F0 else 0x55475569
        canvas.drawPath(garlandPath, wirePaint)

        // Compact twinkling bulbs with soft halo kept above ActionBar title text
        val coreR = 2.0f * density
        val haloR = 5.2f * density
        val capR = 1.2f * density
        for (i in 0 until bulbCount) {
            val bxPos = bulbX[i]
            val byPos = bulbY[i]
            val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(elapsedSec * 2.3f + bulbPhase[i]))
            val color = bulbs[bulbColorIdx[i]]

            // Socket cap
            paint.color = if (isDarkMode) 0x99334155.toInt() else 0x9964748B.toInt()
            canvas.drawCircle(bxPos, byPos - 1.8f * density, capR, paint)

            // Outer soft glow halo
            paint.color = color
            paint.alpha = ((if (isDarkMode) 68f else 44f) * twinkle).toInt().coerceIn(0, 255)
            canvas.drawCircle(bxPos, byPos, haloR, paint)

            // Bulb body
            paint.alpha = ((if (isDarkMode) 235f else 208f) * (0.65f + 0.35f * twinkle)).toInt().coerceIn(0, 255)
            canvas.drawCircle(bxPos, byPos, coreR, paint)

            // Warm white specular dot on dark theme
            if (isDarkMode) {
                paint.color = 0xFFFFFFFF.toInt()
                paint.alpha = (180f * twinkle).toInt().coerceIn(0, 255)
                canvas.drawCircle(bxPos - 0.5f * density, byPos - 0.5f * density, coreR * 0.36f, paint)
            }
        }
    }

    private fun drawCelebration(canvas: Canvas, w: Float, h: Float, palette: IntArray) {
        paint.style = Paint.Style.FILL

        // Falling confetti ribbons and soft shimmer dots
        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + sin(pPhase[i]) * pSwayAmp[i]
            val drawY = py[i]
            val sz = pSize[i]
            val fade = verticalFade(drawY, h, sz * 1.2f) * horizontalFade(drawX, w, sz * 0.5f)
            if (fade <= 0.01f) continue
            val color = palette[pColorIdx[i]]
            paint.color = color
            if (pLayer[i] == 1) {
                val twinkle = 0.45f + 0.55f * kotlin.math.abs(sin(elapsedSec * 2.8f + pPhase[i]))
                paint.alpha = (pAlpha[i] * twinkle * fade * 255f).toInt().coerceIn(0, 255)
                canvas.drawCircle(drawX, drawY, sz, paint)
            } else {
                paint.alpha = (pAlpha[i] * fade * 255f).toInt().coerceIn(0, 255)
                val flip = 0.35f + 0.65f * kotlin.math.abs(cos(pPhase[i] * 1.6f))
                canvas.save()
                canvas.translate(drawX, drawY)
                canvas.rotate(pRot[i])
                rectF.set(-sz, -sz * 0.42f * flip, sz, sz * 0.42f * flip)
                canvas.drawRoundRect(rectF, sz * 0.2f, sz * 0.2f, paint)
                canvas.restore()
            }
        }

        // Periodic soft celebratory bursts
        for (i in 0 until MAX_BURST_SPARKS) {
            val life = bLife[i]
            if (life <= 0f) continue
            val maxL = bMaxLife[i]
            if (maxL <= 0f) continue
            val t = (life / maxL).coerceIn(0f, 1f)
            val fade = verticalFade(by[i], h, bSize[i] * 2.1f) * horizontalFade(bx[i], w, bSize[i] * 1.5f)
            if (fade <= 0.01f) continue
            paint.color = palette[bColorIdx[i]]
            val a = (t * t * fade * (if (isDarkMode) 220f else 170f)).toInt().coerceIn(0, 255)
            // Soft spark halo
            paint.alpha = (a * 0.32f).toInt()
            canvas.drawCircle(bx[i], by[i], bSize[i] * 2.1f, paint)
            // Core
            paint.alpha = a
            canvas.drawCircle(bx[i], by[i], bSize[i] * (0.65f + 0.35f * t), paint)
        }
    }

    private fun drawHalloween(canvas: Canvas, w: Float, h: Float) {
        val palette = if (isDarkMode) HALLOWEEN_DARK else HALLOWEEN_LIGHT
        paint.style = Paint.Style.FILL
        val silColor = if (isDarkMode) 0xFFDDD6FE.toInt() else 0xFF4C1D95.toInt()

        for (i in 0 until activeParticleCount) {
            val drawX = px[i] + if (pLayer[i] == 0) sin(pPhase[i]) * pSwayAmp[i] else 0f
            val drawY = py[i] + if (pLayer[i] == 1) sin(pPhase[i]) * pSwayAmp[i] else 0f
            val sz = pSize[i]
            val fadeMargin = if (pLayer[i] == 1) sz else sz * 2.5f
            val fade = verticalFade(drawY, h, fadeMargin) * horizontalFade(drawX, w, sz * 1.2f)
            if (fade <= 0.01f) continue

            if (pLayer[i] == 1) {
                // Ultra-minimalist subtle bat silhouette
                val flap = 0.72f + 0.28f * sin(elapsedSec * 5.2f + pPhase[i])
                paint.color = silColor
                paint.alpha = (pAlpha[i] * fade * 255f).toInt().coerceIn(0, 255)
                canvas.save()
                canvas.translate(drawX, drawY)
                canvas.scale(sz, sz * flap)
                canvas.drawPath(batPath, paint)
                canvas.restore()
            } else {
                // Soft rising warm orange/violet ember spark
                val pulse = 0.5f + 0.5f * sin(elapsedSec * 2.5f + pPhase[i])
                paint.color = palette[pColorIdx[i]]
                val a = (pAlpha[i] * fade * (0.5f + 0.5f * pulse) * 255f).toInt().coerceIn(0, 255)
                paint.alpha = (a * 0.30f).toInt()
                canvas.drawCircle(drawX, drawY, sz * 2.5f, paint)
                paint.alpha = a
                canvas.drawCircle(drawX, drawY, sz, paint)
            }
        }
    }
}
