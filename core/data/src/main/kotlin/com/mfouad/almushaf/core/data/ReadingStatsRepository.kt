package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.user.ReadingPageEntity
import com.mfouad.almushaf.core.database.user.ReadingStatsDao
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.ReadingDay
import com.mfouad.almushaf.core.model.ReadingStats
import com.mfouad.almushaf.core.model.ReadingSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * How long the reader spends with the mushaf each day, and what follows from it: a daily goal,
 * days in a row, the week and the month. Everything stays in the user database on the device.
 */
@Singleton
class ReadingStatsRepository @Inject constructor(
    private val dao: ReadingStatsDao,
    private val preferences: UserPreferencesStore,
    private val time: TimeSource,
) {
    /** The days on record with their time and pages, oldest first. */
    val days: Flow<List<ReadingDay>> = combine(dao.observeTime(), dao.observePages()) { times, pages ->
        val pagesByDay = pages.associate { it.day to it.pages }
        val recorded = times.map { ReadingDay(it.day, it.seconds, pagesByDay[it.day] ?: 0) }
        // A page can be on record on a day whose time has not been written yet.
        val pagesOnly = pages.filter { p -> times.none { it.day == p.day } }.map { ReadingDay(it.day, 0, it.pages) }
        (recorded + pagesOnly).sortedBy { it.day }
    }

    /** The summary for today, recalculated as reading is recorded and when the goal changes. */
    val summary: Flow<ReadingSummary> =
        combine(days, preferences.preferences.map { it.readingGoalMinutes }.distinctUntilChanged()) { days, goal ->
            ReadingStats.summarise(days, time.today(), goal)
        }

    /** Adds reading time to today. */
    suspend fun addSeconds(seconds: Int) {
        if (seconds > 0) dao.addSeconds(time.today(), seconds)
    }

    /** Counts a page as read today; counting it again changes nothing. */
    suspend fun addPage(page: Int) = dao.addPage(ReadingPageEntity(time.today(), page))

    suspend fun setGoal(minutes: Int) = preferences.setReadingGoalMinutes(minutes)

    suspend fun clear() {
        dao.clearTime()
        dao.clearPages()
    }
}
