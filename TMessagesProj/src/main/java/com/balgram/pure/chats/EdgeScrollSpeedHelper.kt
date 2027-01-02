package com.balgram.pure.chats

import com.balgram.pure.config.BalgramChatsConfig
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.utils.BalgramChatUtils
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Pure math helpers for multiselect edge-zone scroll acceleration (1.0x..8.0x)
 * and encrypted-chat-safe message selection limits.
 *
 * Pure JVM methods have no Android framework dependencies so they can be verified
 * directly with unit tests.
 */
object EdgeScrollSpeedHelper {

    const val STOCK_SELECTION_LIMIT = 100
    const val MIN_MULTIPLIER = BalgramChatsConfig.MIN_EDGE_SCROLL_MAX_MULTIPLIER
    const val MAX_MULTIPLIER = BalgramChatsConfig.MAX_EDGE_SCROLL_MAX_MULTIPLIER

    private const val MULTIPLIER_EPSILON = 0.001f

    @JvmStatic
    fun clampMultiplier(multiplier: Float): Float =
        if (!multiplier.isFinite()) MIN_MULTIPLIER
        else multiplier.coerceIn(MIN_MULTIPLIER, MAX_MULTIPLIER)

    /**
     * Pure selection limit resolver:
     * - Secret/encrypted chats are always capped at [STOCK_SELECTION_LIMIT] (100).
     * - Normal chats return [Int.MAX_VALUE] when [unlimitedSelection] is true,
     *   otherwise [STOCK_SELECTION_LIMIT] (100).
     */
    @JvmStatic
    fun resolveMaxSelectedMessages(isEncryptedChat: Boolean, unlimitedSelection: Boolean): Int {
        if (isEncryptedChat) return STOCK_SELECTION_LIMIT
        return if (unlimitedSelection) Int.MAX_VALUE else STOCK_SELECTION_LIMIT
    }

    /**
     * Computes normalized penetration depth inside the top or bottom edge auto-scroll zone.
     *
     * @return `0f` outside both edge zones, or `(0f..1f]` increasing toward the outer edge.
     */
    @JvmStatic
    fun computeEdgeDepth(
        pointerY: Float,
        topPadding: Float,
        bottomEdge: Float,
        edgeZonePx: Float
    ): Float {
        if (!pointerY.isFinite() || !topPadding.isFinite() || !bottomEdge.isFinite() || !edgeZonePx.isFinite()) {
            return 0f
        }
        if (edgeZonePx <= 0f || bottomEdge <= topPadding) return 0f

        val topZoneEnd = topPadding + edgeZonePx
        val bottomZoneStart = bottomEdge - edgeZonePx

        return when {
            pointerY < topZoneEnd -> ((topZoneEnd - pointerY) / edgeZonePx).coerceIn(0f, 1f)
            pointerY > bottomZoneStart -> ((pointerY - bottomZoneStart) / edgeZonePx).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    /**
     * Quadratic acceleration curve from `1.0f` at the inner edge of the zone up to
     * `clampMultiplier(maxMultiplier)` at the outer edge.
     */
    @JvmStatic
    fun computeSpeedMultiplierForDepth(depth: Float, maxMultiplier: Float): Float {
        val clampedMax = clampMultiplier(maxMultiplier)
        if (!depth.isFinite() || depth <= 0f) return MIN_MULTIPLIER
        val clampedDepth = depth.coerceIn(0f, 1f)
        return (MIN_MULTIPLIER + (clampedMax - MIN_MULTIPLIER) * clampedDepth * clampedDepth)
            .coerceIn(MIN_MULTIPLIER, clampedMax)
    }

    @JvmStatic
    fun computeSpeedMultiplier(
        pointerY: Float,
        topPadding: Float,
        bottomEdge: Float,
        edgeZonePx: Float,
        maxMultiplier: Float
    ): Float {
        val depth = computeEdgeDepth(pointerY, topPadding, bottomEdge, edgeZonePx)
        return computeSpeedMultiplierForDepth(depth, maxMultiplier)
    }

    /**
     * Scales a base scroll delta while preserving direction and avoiding rounding to zero.
     */
    @JvmStatic
    fun scaleScrollDelta(baseDy: Int, multiplier: Float): Int {
        if (baseDy == 0) return 0
        val clamped = clampMultiplier(multiplier)
        val scaled = (baseDy.toFloat() * clamped).roundToInt()
        return if (scaled == 0) baseDy.sign else scaled
    }

    /**
     * Runtime selection limit hook for `ChatActivity`:
     * - Encrypted/secret chats strictly keep the stock `100` limit.
     * - Normal chats return `Int.MAX_VALUE` when `unlimited_selection` is enabled,
     *   otherwise delegate to legacy [BalgramChatUtils.getMaxSelectedMessages]
     *   (respecting existing `pure_unlimited_selection` 1000-message mode).
     */
    @JvmStatic
    fun getMaxSelectedMessages(isEncryptedChat: Boolean): Int {
        if (isEncryptedChat) return STOCK_SELECTION_LIMIT
        return if (BalgramConfig.isChatUnlimitedSelectionEnabled()) {
            Int.MAX_VALUE
        } else {
            BalgramChatUtils.getMaxSelectedMessages()
        }
    }

    @JvmStatic
    fun isEdgeScrollBoostActive(): Boolean =
        abs(BalgramConfig.getEdgeScrollMaxMultiplier() - MIN_MULTIPLIER) > MULTIPLIER_EPSILON

    @JvmStatic
    fun scaleMultiselectScrollDelta(dy: Int): Int =
        scaleScrollDelta(dy, BalgramConfig.getEdgeScrollMaxMultiplier())
}
