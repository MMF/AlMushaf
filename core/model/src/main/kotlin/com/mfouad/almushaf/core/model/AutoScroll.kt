package com.mfouad.almushaf.core.model

import kotlin.math.pow

/** Speed levels of the automatic scroll of the ayah list. */
object AutoScrollSpeed {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 15
    const val DEFAULT_LEVEL = 5

    private const val SLOWEST_DP_PER_SECOND = 5f
    private const val FASTEST_DP_PER_SECOND = 90f

    fun clamp(level: Int): Int = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    fun faster(level: Int): Int = clamp(level + 1)
    fun slower(level: Int): Int = clamp(level - 1)

    /**
     * Density-independent pixels per second. Each level is the same ratio faster than the one
     * before, so the steps feel even: small in absolute terms at the slow end, where slow
     * recitation needs fine control.
     */
    fun dpPerSecond(level: Int): Float {
        val l = clamp(level)
        val ratio = (FASTEST_DP_PER_SECOND / SLOWEST_DP_PER_SECOND).pow(1f / (MAX_LEVEL - MIN_LEVEL))
        return SLOWEST_DP_PER_SECOND * ratio.pow(l - MIN_LEVEL)
    }
}

/**
 * Whether the automatic scroll is moving. It is on or off by the reader's choice; while on, a
 * finger on the screen holds it, and it starts again a moment after the finger lifts.
 */
data class AutoScrollState(
    val enabled: Boolean = false,
    val touching: Boolean = false,
    /** Time (ms) before which scrolling stays held after the last touch; 0 = not held. */
    val heldUntil: Long = 0,
    /** Reached the end of the surah and waiting for the reader to continue or stop. */
    val atSurahEnd: Boolean = false,
) {
    fun isMoving(now: Long): Boolean = enabled && !touching && !atSurahEnd && now >= heldUntil

    fun toggled(): AutoScrollState = if (enabled) AutoScrollState() else AutoScrollState(enabled = true)
    fun touchDown(): AutoScrollState = if (enabled) copy(touching = true) else this
    fun touchUp(now: Long): AutoScrollState = if (enabled) copy(touching = false, heldUntil = now + RESUME_DELAY_MS) else this
    fun reachedSurahEnd(): AutoScrollState = if (enabled) copy(atSurahEnd = true) else this
    fun continued(): AutoScrollState = copy(atSurahEnd = false)

    companion object {
        const val RESUME_DELAY_MS = 1200L
    }
}

object AutoScrollMath {
    /** Pixels to move for a frame of [frameMs] at [level]; fractions are carried by the caller. */
    fun step(level: Int, density: Float, frameMs: Long): Float =
        AutoScrollSpeed.dpPerSecond(level) * density * frameMs.coerceIn(0, 100) / 1000f

    /**
     * Following a recitation: how far (px) the ayah being recited should have scrolled past the
     * reading line, given how much of it has been recited. The ayah's top meets the line as it
     * starts and its bottom as it ends, so the speed follows the reciter.
     */
    fun followOffset(ayahHeightPx: Int, positionMs: Long, fromMs: Long, toMs: Long): Float {
        if (toMs <= fromMs) return 0f
        val fraction = ((positionMs - fromMs).toFloat() / (toMs - fromMs)).coerceIn(0f, 1f)
        return ayahHeightPx * fraction
    }
}
