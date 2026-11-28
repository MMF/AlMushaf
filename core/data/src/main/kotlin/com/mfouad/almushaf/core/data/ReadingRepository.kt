package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.user.LastReadEntity
import com.mfouad.almushaf.core.database.user.ReadingDao
import com.mfouad.almushaf.core.database.user.ReadingHistoryEntity
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LastRead
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class HistoryEntry(val id: Long, val mushaf: MushafId, val page: Int, val ayah: AyahKey, val timestamp: Long)

@Singleton
class ReadingRepository @Inject constructor(
    private val dao: ReadingDao,
) {
    fun observeLastRead(mushaf: MushafId): Flow<LastRead?> =
        dao.observeLastRead(mushaf.value).map { it?.toModel() }

    suspend fun lastRead(mushaf: MushafId): LastRead? = dao.lastRead(mushaf.value)?.toModel()

    /**
     * Saves the reading position. Consecutive saves within one sitting update a single history
     * entry instead of adding one per page turned.
     */
    suspend fun savePosition(mushaf: MushafId, page: Int, ayah: AyahKey, now: Long = System.currentTimeMillis()) {
        dao.upsertLastRead(LastReadEntity(mushaf.value, page, ayah.surah, ayah.ayah, now))
        val latest = dao.latestHistory()
        if (latest != null && latest.mushaf == mushaf.value && now - latest.timestamp < SESSION_GAP_MS) {
            dao.updateHistory(latest.id, page, ayah.surah, ayah.ayah, now)
        } else {
            dao.insertHistory(ReadingHistoryEntity(mushaf = mushaf.value, page = page, surah = ayah.surah, ayah = ayah.ayah, timestamp = now))
            dao.trimHistory(HISTORY_SIZE)
        }
    }

    fun observeHistory(limit: Int = HISTORY_SIZE): Flow<List<HistoryEntry>> =
        dao.observeHistory(limit).map { list ->
            list.map { HistoryEntry(it.id, MushafId(it.mushaf), it.page, AyahKey(it.surah, it.ayah), it.timestamp) }
        }

    suspend fun clearHistory() = dao.clearHistory()

    private fun LastReadEntity.toModel() = LastRead(MushafId(mushaf), page, AyahKey(surah, ayah), updatedAt)

    companion object {
        const val SESSION_GAP_MS = 20 * 60 * 1000L
        const val HISTORY_SIZE = 30
    }
}
