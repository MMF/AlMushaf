package com.mfouad.almushaf.core.database.user

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {
    @Upsert
    suspend fun upsertLastRead(entity: LastReadEntity)

    @Query("SELECT * FROM last_read WHERE mushaf = :mushaf")
    fun observeLastRead(mushaf: String): Flow<LastReadEntity?>

    @Query("SELECT * FROM last_read WHERE mushaf = :mushaf")
    suspend fun lastRead(mushaf: String): LastReadEntity?

    @Insert
    suspend fun insertHistory(entity: ReadingHistoryEntity)

    @Query("SELECT * FROM reading_history ORDER BY timestamp DESC LIMIT :limit")
    fun observeHistory(limit: Int): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history ORDER BY timestamp DESC LIMIT 1")
    suspend fun latestHistory(): ReadingHistoryEntity?

    @Query("DELETE FROM reading_history WHERE id NOT IN (SELECT id FROM reading_history ORDER BY timestamp DESC LIMIT :keep)")
    suspend fun trimHistory(keep: Int)

    @Query("UPDATE reading_history SET page = :page, surah = :surah, ayah = :ayah, timestamp = :timestamp WHERE id = :id")
    suspend fun updateHistory(id: Long, page: Int, surah: Int, ayah: Int, timestamp: Long)

    @Query("DELETE FROM reading_history")
    suspend fun clearHistory()
}

@Dao
interface AnnotationDao {
    // Bookmarks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: BookmarkEntity): Long

    @Query("DELETE FROM bookmark WHERE surah = :surah AND ayah = :ayah AND is_page = :isPage")
    suspend fun deleteBookmark(surah: Int, ayah: Int, isPage: Boolean)

    @Query("DELETE FROM bookmark WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("SELECT * FROM bookmark ORDER BY created_at DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmark WHERE surah = :surah AND ayah = :ayah AND is_page = :isPage")
    suspend fun bookmark(surah: Int, ayah: Int, isPage: Boolean): BookmarkEntity?

    @Query("UPDATE bookmark SET folder_id = :folderId WHERE id = :id")
    suspend fun moveBookmark(id: Long, folderId: Long?)

    @Query("UPDATE bookmark SET color = :color WHERE id = :id")
    suspend fun recolorBookmark(id: Long, color: Int)

    @Insert
    suspend fun insertFolder(entity: BookmarkFolderEntity): Long

    @Query("DELETE FROM bookmark_folder WHERE id = :id")
    suspend fun deleteFolder(id: Long)

    @Query("UPDATE bookmark_folder SET name = :name WHERE id = :id")
    suspend fun renameFolder(id: Long, name: String)

    @Query("SELECT * FROM bookmark_folder ORDER BY name")
    fun observeFolders(): Flow<List<BookmarkFolderEntity>>

    // Notes
    @Query("SELECT * FROM note WHERE surah = :surah AND ayah = :ayah")
    suspend fun note(surah: Int, ayah: Int): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(entity: NoteEntity): Long

    @Query("DELETE FROM note WHERE surah = :surah AND ayah = :ayah")
    suspend fun deleteNote(surah: Int, ayah: Int)

    @Query("SELECT * FROM note ORDER BY updated_at DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Transaction
    suspend fun saveNote(surah: Int, ayah: Int, text: String, now: Long) {
        val existing = note(surah, ayah)
        if (text.isBlank()) {
            deleteNote(surah, ayah)
        } else {
            insertNote(
                NoteEntity(
                    id = existing?.id ?: 0,
                    surah = surah,
                    ayah = ayah,
                    text = text,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                ),
            )
        }
    }

    // Highlights
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(entity: HighlightEntity): Long

    @Query("DELETE FROM highlight WHERE surah = :surah AND ayah = :ayah")
    suspend fun deleteHighlight(surah: Int, ayah: Int)

    @Query("SELECT * FROM highlight")
    fun observeHighlights(): Flow<List<HighlightEntity>>
}

@Dao
interface AudioDownloadDao {
    @Upsert
    suspend fun upsert(entity: AudioDownloadEntity)

    @Upsert
    suspend fun upsertAll(entities: List<AudioDownloadEntity>)

    @Query("SELECT * FROM audio_download ORDER BY queued_at, reciter_id, surah")
    fun observeAll(): Flow<List<AudioDownloadEntity>>

    @Query("SELECT * FROM audio_download WHERE reciter_id = :reciterId ORDER BY surah")
    fun observeReciter(reciterId: Int): Flow<List<AudioDownloadEntity>>

    @Query("SELECT * FROM audio_download WHERE reciter_id = :reciterId AND surah = :surah")
    suspend fun get(reciterId: Int, surah: Int): AudioDownloadEntity?

    /** The next surah to fetch: anything queued, or left "downloading" by an interrupted run. */
    @Query("SELECT * FROM audio_download WHERE state IN (0, 1) ORDER BY queued_at, reciter_id, surah LIMIT 1")
    suspend fun next(): AudioDownloadEntity?

    @Query("UPDATE audio_download SET state = :state, bytes_downloaded = :bytes, total_bytes = :total WHERE reciter_id = :reciterId AND surah = :surah")
    suspend fun update(reciterId: Int, surah: Int, state: Int, bytes: Long, total: Long)

    @Query("UPDATE audio_download SET state = :to WHERE state IN (:from)")
    suspend fun setStateWhere(from: List<Int>, to: Int)

    @Query("DELETE FROM audio_download WHERE reciter_id = :reciterId AND surah = :surah")
    suspend fun delete(reciterId: Int, surah: Int)

    @Query("DELETE FROM audio_download WHERE reciter_id = :reciterId")
    suspend fun deleteReciter(reciterId: Int)

    @Query("DELETE FROM audio_download WHERE state != 3")
    suspend fun deleteUnfinished()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searched_at DESC, id DESC LIMIT :limit")
    fun observe(limit: Int): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY searched_at DESC, id DESC LIMIT :keep)")
    suspend fun trim(keep: Int)
}

@Dao
interface KhatmahDao {
    @Insert
    suspend fun insert(entity: KhatmahEntity): Long

    @Query("SELECT * FROM khatmah ORDER BY completed_day IS NOT NULL, created_at DESC")
    fun observeAll(): Flow<List<KhatmahEntity>>

    @Query("SELECT * FROM khatmah WHERE id = :id")
    suspend fun get(id: Long): KhatmahEntity?

    @Query("SELECT * FROM khatmah WHERE completed_day IS NULL ORDER BY created_at DESC LIMIT 1")
    suspend fun latestActive(): KhatmahEntity?

    @Query("UPDATE khatmah SET current_page = :currentPage, completed_day = :completedDay WHERE id = :id")
    suspend fun updateProgress(id: Long, currentPage: Int, completedDay: Long?)

    @Query("DELETE FROM khatmah WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM khatmah_log WHERE khatmah_id = :id")
    suspend fun deleteLogs(id: Long)

    @Insert
    suspend fun insertLog(entity: KhatmahLogEntity)

    @Query("SELECT * FROM khatmah_log ORDER BY day")
    fun observeLogs(): Flow<List<KhatmahLogEntity>>

    @Query("SELECT * FROM khatmah_log WHERE khatmah_id = :id ORDER BY day")
    suspend fun logs(id: Long): List<KhatmahLogEntity>

    @Query("SELECT * FROM khatmah_log WHERE khatmah_id = :id ORDER BY id DESC LIMIT 1")
    suspend fun lastLog(id: Long): KhatmahLogEntity?

    @Query("DELETE FROM khatmah_log WHERE id = :logId")
    suspend fun deleteLog(logId: Long)
}

@Dao
interface MemorisationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCards(cards: List<MemoCardEntity>)

    @Query("SELECT * FROM memo_card ORDER BY surah, from_ayah")
    fun observeCards(): Flow<List<MemoCardEntity>>

    @Query("SELECT * FROM memo_card WHERE due_day <= :today ORDER BY due_day, surah, from_ayah")
    suspend fun due(today: Long): List<MemoCardEntity>

    @Query("SELECT * FROM memo_card WHERE id = :id")
    suspend fun card(id: Long): MemoCardEntity?

    @Query("SELECT * FROM memo_card ORDER BY surah, from_ayah")
    suspend fun cards(): List<MemoCardEntity>

    @androidx.room.Update
    suspend fun update(card: MemoCardEntity)

    @Insert
    suspend fun insertReview(review: MemoReviewEntity)

    @Query("DELETE FROM memo_card WHERE surah = :surah")
    suspend fun deleteSurah(surah: Int)

    @Query("DELETE FROM memo_review WHERE card_id NOT IN (SELECT id FROM memo_card)")
    suspend fun deleteOrphanReviews()

    @Query("SELECT COUNT(*) FROM memo_review WHERE day = :day")
    suspend fun reviewsOn(day: Long): Int
}

@Dao
interface ReminderDao {
    @Upsert
    suspend fun upsert(entity: ReminderEntity): Long

    @Query("SELECT * FROM reminder ORDER BY type, hour, minute")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminder")
    suspend fun all(): List<ReminderEntity>

    @Query("SELECT * FROM reminder WHERE id = :id")
    suspend fun get(id: Long): ReminderEntity?

    @Query("DELETE FROM reminder WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM plan_state")
    fun observeStates(): Flow<List<PlanStateEntity>>

    @Query("SELECT * FROM plan_state WHERE plan_id = :planId")
    suspend fun state(planId: String): PlanStateEntity?

    @Query("SELECT * FROM plan_state")
    suspend fun states(): List<PlanStateEntity>

    @Upsert
    suspend fun saveState(state: PlanStateEntity)

    @Query("SELECT * FROM plan_completion ORDER BY at DESC")
    fun observeCompletions(): Flow<List<PlanCompletionEntity>>

    @Query("SELECT * FROM plan_completion WHERE plan_id = :planId ORDER BY at DESC")
    suspend fun completions(planId: String): List<PlanCompletionEntity>

    @Query("SELECT COUNT(*) FROM plan_completion WHERE plan_id = :planId AND day = :day")
    suspend fun completionsOn(planId: String, day: Long): Int

    @Insert
    suspend fun addCompletion(completion: PlanCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addReading(pages: List<PlanReadingEntity>)

    @Query("SELECT page FROM plan_reading WHERE plan_id = :planId AND day = :day")
    suspend fun readingPages(planId: String, day: Long): List<Int>

    /** Only today's pages matter; older rows are dropped as the days pass. */
    @Query("DELETE FROM plan_reading WHERE day < :day")
    suspend fun deleteReadingBefore(day: Long)

    @Query("SELECT * FROM reminder WHERE plan_id = :planId")
    suspend fun reminders(planId: String): List<ReminderEntity>
}

/** Reading time and pages read, a row per day. */
@Dao
interface ReadingStatsDao {
    /**
     * Adds to the day's time, starting the day if need be. Two plain statements on purpose:
     * "ON CONFLICT ... DO UPDATE" needs SQLite 3.24, and Android 10 and older have less.
     */
    @Transaction
    suspend fun addSeconds(day: Long, seconds: Int) {
        startDay(ReadingTimeEntity(day, 0))
        addToDay(day, seconds)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun startDay(day: ReadingTimeEntity)

    @Query("UPDATE reading_time SET seconds = seconds + :seconds WHERE day = :day")
    suspend fun addToDay(day: Long, seconds: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addPage(page: ReadingPageEntity)

    @Query("SELECT * FROM reading_time ORDER BY day")
    fun observeTime(): Flow<List<ReadingTimeEntity>>

    @Query("SELECT day, COUNT(*) AS pages FROM reading_page GROUP BY day")
    fun observePages(): Flow<List<PagesOnDay>>

    @Query("DELETE FROM reading_time") suspend fun clearTime()
    @Query("DELETE FROM reading_page") suspend fun clearPages()
}

data class PagesOnDay(val day: Long, val pages: Int)

/** Whole-table reads and writes for backup and restore. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM last_read") suspend fun lastRead(): List<LastReadEntity>
    @Query("SELECT * FROM bookmark_folder") suspend fun folders(): List<BookmarkFolderEntity>
    @Query("SELECT * FROM bookmark") suspend fun bookmarks(): List<BookmarkEntity>
    @Query("SELECT * FROM note") suspend fun notes(): List<NoteEntity>
    @Query("SELECT * FROM highlight") suspend fun highlights(): List<HighlightEntity>
    @Query("SELECT * FROM khatmah") suspend fun khatmat(): List<KhatmahEntity>
    @Query("SELECT * FROM khatmah_log") suspend fun khatmahLogs(): List<KhatmahLogEntity>
    @Query("SELECT * FROM memo_card") suspend fun memoCards(): List<MemoCardEntity>
    @Query("SELECT * FROM memo_review") suspend fun memoReviews(): List<MemoReviewEntity>
    @Query("SELECT * FROM reminder") suspend fun reminders(): List<ReminderEntity>
    @Query("SELECT * FROM reading_time") suspend fun readingTime(): List<ReadingTimeEntity>
    @Query("SELECT * FROM reading_page") suspend fun readingPages(): List<ReadingPageEntity>

    @Query("DELETE FROM last_read") suspend fun clearLastRead()
    @Query("DELETE FROM bookmark") suspend fun clearBookmarks()
    @Query("DELETE FROM bookmark_folder") suspend fun clearFolders()
    @Query("DELETE FROM note") suspend fun clearNotes()
    @Query("DELETE FROM highlight") suspend fun clearHighlights()
    @Query("DELETE FROM khatmah_log") suspend fun clearKhatmahLogs()
    @Query("DELETE FROM khatmah") suspend fun clearKhatmat()
    @Query("DELETE FROM memo_review") suspend fun clearMemoReviews()
    @Query("DELETE FROM memo_card") suspend fun clearMemoCards()
    @Query("DELETE FROM reminder") suspend fun clearReminders()
    @Query("DELETE FROM reading_time") suspend fun clearReadingTime()
    @Query("DELETE FROM reading_page") suspend fun clearReadingPages()

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertLastRead(rows: List<LastReadEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertFolders(rows: List<BookmarkFolderEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertBookmarks(rows: List<BookmarkEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertNotes(rows: List<NoteEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertHighlights(rows: List<HighlightEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertKhatmat(rows: List<KhatmahEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertKhatmahLogs(rows: List<KhatmahLogEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMemoCards(rows: List<MemoCardEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMemoReviews(rows: List<MemoReviewEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertReminders(rows: List<ReminderEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertReadingTime(rows: List<ReadingTimeEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertReadingPages(rows: List<ReadingPageEntity>)

    /** Replaces everything the user has with the contents of a backup, all or nothing. */
    @Transaction
    suspend fun replaceAll(
        lastRead: List<LastReadEntity>,
        folders: List<BookmarkFolderEntity>,
        bookmarks: List<BookmarkEntity>,
        notes: List<NoteEntity>,
        highlights: List<HighlightEntity>,
        khatmat: List<KhatmahEntity>,
        khatmahLogs: List<KhatmahLogEntity>,
        memoCards: List<MemoCardEntity>,
        memoReviews: List<MemoReviewEntity>,
        reminders: List<ReminderEntity>,
        /** Null for a backup made before reading time was recorded: what is on the device is then kept. */
        readingTime: List<ReadingTimeEntity>? = null,
        readingPages: List<ReadingPageEntity>? = null,
    ) {
        clearBookmarks(); clearFolders(); clearNotes(); clearHighlights(); clearLastRead()
        clearKhatmahLogs(); clearKhatmat(); clearMemoReviews(); clearMemoCards(); clearReminders()
        insertLastRead(lastRead); insertFolders(folders); insertBookmarks(bookmarks); insertNotes(notes); insertHighlights(highlights)
        insertKhatmat(khatmat); insertKhatmahLogs(khatmahLogs); insertMemoCards(memoCards); insertMemoReviews(memoReviews); insertReminders(reminders)
        if (readingTime != null) {
            clearReadingTime(); clearReadingPages()
            insertReadingTime(readingTime); insertReadingPages(readingPages.orEmpty())
        }
    }
}
