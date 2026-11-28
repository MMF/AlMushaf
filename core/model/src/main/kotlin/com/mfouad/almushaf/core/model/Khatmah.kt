package com.mfouad.almushaf.core.model

import kotlin.math.ceil

/** A plan to read the whole mushaf (or a page range of it) within a number of days. */
data class Khatmah(
    val id: Long,
    val name: String,
    /** Epoch day the plan starts. */
    val startDay: Long,
    val goalDays: Int,
    val startPage: Int,
    val endPage: Int,
    /** The next page to read; endPage + 1 once finished. */
    val currentPage: Int,
    val completedDay: Long? = null,
) {
    val totalPages: Int get() = endPage - startPage + 1
    val pagesRead: Int get() = (currentPage - startPage).coerceIn(0, totalPages)
    val finished: Boolean get() = currentPage > endPage
    val fraction: Float get() = pagesRead.toFloat() / totalPages
}

/** What a khatmah asks of the reader on a given day. */
data class DailyPortion(
    /** First and last page of today's reading; null when the khatmah is finished or today's part is done. */
    val fromPage: Int?,
    val toPage: Int?,
    /** Pages still to read today. */
    val pagesToday: Int,
    /** Pages the original pace expected to be read by the end of yesterday, minus pages read: > 0 means behind. */
    val pagesBehind: Int,
    /** Days left including today; 0 when the goal date has passed. */
    val daysLeft: Int,
    val doneToday: Boolean,
)

object KhatmahPlanner {

    /** Days needed at a fixed number of pages per day. */
    fun daysFor(totalPages: Int, pagesPerDay: Int): Int = ceil(totalPages / pagesPerDay.coerceAtLeast(1).toDouble()).toInt()

    /** Pages per day at the original pace. */
    fun basePace(khatmah: Khatmah): Int = ceil(khatmah.totalPages / khatmah.goalDays.coerceAtLeast(1).toDouble()).toInt()

    /**
     * Today's portion. The remaining pages are spread over the remaining days, so a reader who
     * fell behind catches up gradually instead of facing everything at once; a reader who is
     * ahead simply keeps the original pace.
     *
     * @param pagesReadToday pages already read today (from the log)
     */
    fun portion(khatmah: Khatmah, today: Long, pagesReadToday: Int): DailyPortion {
        val dayIndex = (today - khatmah.startDay).coerceAtLeast(0).toInt()
        val daysLeft = (khatmah.goalDays - dayIndex).coerceAtLeast(0)
        val base = basePace(khatmah)
        val expectedBeforeToday = (base.toLong() * dayIndex).coerceAtMost(khatmah.totalPages.toLong()).toInt()
        val readBeforeToday = khatmah.pagesRead - pagesReadToday
        val behind = (expectedBeforeToday - readBeforeToday).coerceAtLeast(0)
        if (khatmah.finished) return DailyPortion(null, null, 0, 0, daysLeft, doneToday = true)

        val remainingAtStartOfDay = khatmah.totalPages - readBeforeToday
        // Past the goal date everything left is due; before it, share the remainder over the days left.
        val target = if (daysLeft <= 0) {
            remainingAtStartOfDay
        } else {
            maxOf(base.coerceAtMost(remainingAtStartOfDay), ceil(remainingAtStartOfDay / daysLeft.toDouble()).toInt())
        }
        val left = (target - pagesReadToday).coerceAtLeast(0)
        if (left == 0) return DailyPortion(null, null, 0, behind, daysLeft, doneToday = true)
        val from = khatmah.currentPage
        val to = (from + left - 1).coerceAtMost(khatmah.endPage)
        return DailyPortion(from, to, to - from + 1, behind, daysLeft, doneToday = false)
    }

    /**
     * Consecutive days with reading, counted back from today (or from yesterday when nothing
     * has been read yet today, so the streak is not shown as broken before the day is over).
     */
    fun streak(daysWithReading: Set<Long>, today: Long): Int {
        var day = if (today in daysWithReading) today else today - 1
        var count = 0
        while (day in daysWithReading) {
            count++
            day--
        }
        return count
    }
}
