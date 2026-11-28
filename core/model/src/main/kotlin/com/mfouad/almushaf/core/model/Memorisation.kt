package com.mfouad.almushaf.core.model

import kotlin.math.roundToInt

/** How well a passage was recalled in a review. */
enum class Recall { AGAIN, HARD, GOOD, EASY }

/** The review state of one memorised passage. */
data class ReviewState(
    /** Days until the next review after the last one; 0 = new. */
    val intervalDays: Int = 0,
    /** Growth factor of the interval; lower for passages that keep being forgotten. */
    val ease: Float = 2.5f,
    /** Successful reviews in a row. */
    val reps: Int = 0,
    /** Times the passage was forgotten. */
    val lapses: Int = 0,
    val dueDay: Long = 0,
) {
    /** Reviewed successfully often enough to count as held. */
    val isSolid: Boolean get() = intervalDays >= SpacedRepetition.SOLID_INTERVAL

    /** Forgotten repeatedly: belongs on the list of passages needing extra work. */
    val isWeak: Boolean get() = lapses >= 2 || (reps > 0 && ease < 1.8f)
}

/**
 * Spaced repetition in the style of SM-2, tuned for Quran memorisation: new passages come back
 * the next day, then after three days, then at growing intervals; a forgotten passage returns
 * tomorrow and its interval grows more slowly afterwards.
 */
object SpacedRepetition {
    const val SOLID_INTERVAL = 21
    private const val MAX_INTERVAL = 120
    private const val MIN_EASE = 1.3f

    fun review(state: ReviewState, recall: Recall, today: Long): ReviewState {
        if (recall == Recall.AGAIN) {
            return state.copy(
                intervalDays = 1,
                ease = (state.ease - 0.2f).coerceAtLeast(MIN_EASE),
                reps = 0,
                lapses = state.lapses + if (state.reps > 0 || state.intervalDays > 0) 1 else 0,
                dueDay = today + 1,
            )
        }
        val ease = when (recall) {
            Recall.HARD -> (state.ease - 0.15f).coerceAtLeast(MIN_EASE)
            Recall.EASY -> state.ease + 0.15f
            else -> state.ease
        }
        val interval = when {
            state.reps == 0 -> if (recall == Recall.EASY) 3 else 1
            state.reps == 1 -> if (recall == Recall.HARD) 2 else 3
            else -> {
                val factor = when (recall) {
                    Recall.HARD -> 1.2f
                    Recall.EASY -> ease * 1.3f
                    else -> ease
                }
                (state.intervalDays * factor).roundToInt().coerceAtLeast(state.intervalDays + 1)
            }
        }.coerceAtMost(MAX_INTERVAL)
        return state.copy(intervalDays = interval, ease = ease, reps = state.reps + 1, dueDay = today + interval)
    }
}
