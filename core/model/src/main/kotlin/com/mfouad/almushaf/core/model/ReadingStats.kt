package com.mfouad.almushaf.core.model

/** What was read on one day: time with the mushaf open, and how many different pages were rested on. */
data class ReadingDay(val day: Long, val seconds: Int, val pages: Int = 0) {
    val minutes: Int get() = seconds / 60
}

/** The reader's habit, worked out from the days on record. */
data class ReadingSummary(
    val today: ReadingDay,
    /** Minutes a day the reader set as a goal; 0 when there is none. */
    val goalMinutes: Int,
    /** Days in a row with reading, counting today if it has any, otherwise up to yesterday. */
    val streak: Int,
    val longestStreak: Int,
    /** The last [ReadingStats.WEEK] days, oldest first, today last; days without reading are present with zero. */
    val week: List<ReadingDay>,
    /** The last [ReadingStats.MONTH] days, in the same order. */
    val month: List<ReadingDay>,
    val weekSeconds: Int,
    /** The seven days before [week], for comparison. */
    val previousWeekSeconds: Int,
    val monthSeconds: Int,
    val weekPages: Int,
    /** Days of the last seven with any reading. */
    val activeDaysThisWeek: Int,
    /** The day with the most reading on record, or null when nothing is. */
    val best: ReadingDay?,
    val totalSeconds: Long,
    val totalDays: Int,
) {
    /** How far today is towards the goal, 0..1; 0 when there is no goal. */
    val goalFraction: Float
        get() = if (goalMinutes <= 0) 0f else (today.seconds / (goalMinutes * 60f)).coerceIn(0f, 1f)
    val goalMet: Boolean get() = goalMinutes > 0 && today.seconds >= goalMinutes * 60

    /** Average over the last seven days, including the days without reading. */
    val weekAverageSeconds: Int get() = weekSeconds / ReadingStats.WEEK
    val hasAnyReading: Boolean get() = totalSeconds > 0
}

object ReadingStats {
    const val WEEK = 7
    const val MONTH = 30

    /** Reading shorter than this does not make a day count towards a streak. */
    const val STREAK_SECONDS = 60

    /** Goals offered, in minutes a day; 0 is "no goal". */
    val GOALS: List<Int> = listOf(0, 5, 10, 15, 20, 30, 45, 60)
    const val DEFAULT_GOAL = 10

    fun summarise(days: List<ReadingDay>, today: Long, goalMinutes: Int): ReadingSummary {
        val byDay = days.filter { it.day <= today }.associateBy { it.day }
        fun on(day: Long) = byDay[day] ?: ReadingDay(day, 0, 0)
        val week = (today - WEEK + 1..today).map(::on)
        val month = (today - MONTH + 1..today).map(::on)
        val counted = byDay.values.filter { it.seconds >= STREAK_SECONDS }.map { it.day }.toSortedSet()

        // Today not read yet does not break a streak: it still stands until the day ends.
        var cursor = if (today in counted) today else today - 1
        var streak = 0
        while (cursor in counted) {
            streak++
            cursor--
        }
        var longest = 0
        var run = 0
        var previous: Long? = null
        for (day in counted) {
            run = if (previous != null && day == previous + 1) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        return ReadingSummary(
            today = on(today),
            goalMinutes = goalMinutes,
            streak = streak,
            longestStreak = longest,
            week = week,
            month = month,
            weekSeconds = week.sumOf { it.seconds },
            previousWeekSeconds = (today - 2 * WEEK + 1..today - WEEK).sumOf { on(it).seconds },
            monthSeconds = month.sumOf { it.seconds },
            weekPages = week.sumOf { it.pages },
            activeDaysThisWeek = week.count { it.seconds >= STREAK_SECONDS },
            best = byDay.values.filter { it.seconds >= STREAK_SECONDS }.maxByOrNull { it.seconds },
            totalSeconds = byDay.values.sumOf { it.seconds.toLong() },
            totalDays = counted.size,
        )
    }
}

/**
 * Decides which seconds count as reading. The reader reports a tick every few seconds while a
 * page is on screen and the app is in front; a tick counts only if something was touched or
 * turned recently enough that someone is plausibly still reading.
 */
class ReadingClock(private val idleLimitMs: Long = IDLE_LIMIT_MS) {
    private var lastActivity = 0L

    /** When the last tick was taken; null while not counting. */
    private var lastTick: Long? = null

    /** The reader opened, a page turned, the screen was touched. */
    fun activity(nowMs: Long) {
        lastActivity = nowMs
        if (lastTick == null) lastTick = nowMs
    }

    /** Left the reader or the app: the time until the next activity is not reading. */
    fun pause() {
        lastTick = null
    }

    /** Seconds of reading since the last tick; 0 while idle or paused. */
    fun tick(nowMs: Long): Int {
        val since = lastTick ?: return 0
        val elapsed = nowMs - since
        lastTick = nowMs
        // Idle too long: stop counting until the next activity. A gap longer than a tick should
        // ever be (the device slept) is not reading either.
        if (nowMs - lastActivity > idleLimitMs) {
            lastTick = null
            return 0
        }
        if (elapsed <= 0 || elapsed > MAX_TICK_MS) return 0
        return (elapsed / 1000).toInt()
    }

    companion object {
        /** A full page read slowly takes a few minutes; longer than this without a touch or a turn is not counted. */
        const val IDLE_LIMIT_MS = 5 * 60_000L
        const val TICK_MS = 10_000L
        const val MAX_TICK_MS = 3 * TICK_MS

        /** A page counts as read once it has been on screen this long. */
        const val PAGE_SECONDS = 20
    }
}
