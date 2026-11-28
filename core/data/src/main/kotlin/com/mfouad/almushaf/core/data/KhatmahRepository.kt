package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.user.KhatmahDao
import com.mfouad.almushaf.core.database.user.KhatmahEntity
import com.mfouad.almushaf.core.database.user.KhatmahLogEntity
import com.mfouad.almushaf.core.model.DailyPortion
import com.mfouad.almushaf.core.model.Khatmah
import com.mfouad.almushaf.core.model.KhatmahPlanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

data class KhatmahStatus(
    val khatmah: Khatmah,
    val portion: DailyPortion,
    /** Consecutive days with reading for this khatmah. */
    val streak: Int,
    val pagesReadToday: Int,
)

/** Reading plans: create, record progress, undo, and work out each day's portion. */
@Singleton
class KhatmahRepository @Inject constructor(
    private val dao: KhatmahDao,
    private val time: TimeSource,
) {
    /** Active khatmat first, then completed ones, each with today's portion and streak. */
    val all: Flow<List<KhatmahStatus>> = combine(dao.observeAll(), dao.observeLogs()) { khatmat, logs ->
        val today = time.today()
        val byKhatmah = logs.groupBy { it.khatmahId }
        khatmat.map { status(it.toModel(), byKhatmah[it.id].orEmpty(), today) }
    }

    suspend fun status(id: Long): KhatmahStatus? {
        val k = dao.get(id) ?: return null
        return status(k.toModel(), dao.logs(id), time.today())
    }

    /** The most recently created unfinished khatmah: the one the home screen and widget show. */
    suspend fun current(): KhatmahStatus? = dao.latestActive()?.let { status(it.toModel(), dao.logs(it.id), time.today()) }

    private fun status(khatmah: Khatmah, logs: List<KhatmahLogEntity>, today: Long): KhatmahStatus {
        val readToday = logs.filter { it.day == today }.sumOf { it.toPage - it.fromPage + 1 }
        return KhatmahStatus(
            khatmah = khatmah,
            portion = KhatmahPlanner.portion(khatmah, today, readToday),
            streak = KhatmahPlanner.streak(logs.map { it.day }.toSet(), today),
            pagesReadToday = readToday,
        )
    }

    suspend fun create(name: String, goalDays: Int, startPage: Int = 1, endPage: Int = 604, startDay: Long? = null): Long =
        dao.insert(
            KhatmahEntity(
                name = name.trim(),
                // A plan may be set up ahead of its first day (a Ramadan khatmah enabled in Sha'ban).
                startDay = startDay ?: time.today(),
                goalDays = goalDays.coerceIn(1, 3650),
                startPage = startPage,
                endPage = endPage,
                currentPage = startPage,
                completedDay = null,
                createdAt = System.currentTimeMillis(),
            ),
        )

    /** Records that the reader has read up to and including [toPage]. */
    suspend fun markReadTo(id: Long, toPage: Int) {
        val k = dao.get(id) ?: return
        val to = toPage.coerceAtMost(k.endPage)
        if (to < k.currentPage) return
        val today = time.today()
        dao.insertLog(KhatmahLogEntity(khatmahId = id, day = today, fromPage = k.currentPage, toPage = to))
        val next = to + 1
        dao.updateProgress(id, next, if (next > k.endPage) today else null)
    }

    /** Marks today's remaining portion as read. */
    suspend fun markPortionDone(id: Long) {
        val to = status(id)?.portion?.toPage ?: return
        markReadTo(id, to)
    }

    /** Takes back the last recorded reading. */
    suspend fun undoLast(id: Long) {
        val last = dao.lastLog(id) ?: return
        dao.deleteLog(last.id)
        dao.updateProgress(id, last.fromPage, null)
    }

    suspend fun delete(id: Long) {
        dao.deleteLogs(id)
        dao.delete(id)
    }

    private fun KhatmahEntity.toModel() = Khatmah(id, name, startDay, goalDays, startPage, endPage, currentPage, completedDay)
}
