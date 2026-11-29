package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.user.BackupDao
import com.mfouad.almushaf.core.database.user.BookmarkEntity
import com.mfouad.almushaf.core.database.user.BookmarkFolderEntity
import com.mfouad.almushaf.core.database.user.HighlightEntity
import com.mfouad.almushaf.core.database.user.KhatmahEntity
import com.mfouad.almushaf.core.database.user.KhatmahLogEntity
import com.mfouad.almushaf.core.database.user.LastReadEntity
import com.mfouad.almushaf.core.database.user.MemoCardEntity
import com.mfouad.almushaf.core.database.user.MemoReviewEntity
import com.mfouad.almushaf.core.database.user.NoteEntity
import com.mfouad.almushaf.core.database.user.ReadingPageEntity
import com.mfouad.almushaf.core.database.user.ReadingTimeEntity
import com.mfouad.almushaf.core.database.user.ReminderEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** The backup file: plain JSON, so it can be read without the app and kept anywhere. */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val createdAt: Long = 0,
    val lastRead: List<LastReadRow> = emptyList(),
    val folders: List<FolderRow> = emptyList(),
    val bookmarks: List<BookmarkRow> = emptyList(),
    val notes: List<NoteRow> = emptyList(),
    val highlights: List<HighlightRow> = emptyList(),
    val khatmat: List<KhatmahRow> = emptyList(),
    val khatmahLogs: List<KhatmahLogRow> = emptyList(),
    val memoCards: List<MemoCardRow> = emptyList(),
    val memoReviews: List<MemoReviewRow> = emptyList(),
    val reminders: List<ReminderRow> = emptyList(),
    /** Reading time per day; null in backups made before it was recorded. */
    val readingTime: List<ReadingTimeRow>? = null,
    val readingPages: List<ReadingPageRow>? = null,
) {
    @Serializable data class ReadingTimeRow(val day: Long, val seconds: Int)
    @Serializable data class ReadingPageRow(val day: Long, val page: Int)
    @Serializable data class LastReadRow(val mushaf: String, val page: Int, val surah: Int, val ayah: Int, val updatedAt: Long)
    @Serializable data class FolderRow(val id: Long, val name: String, val createdAt: Long)
    @Serializable data class BookmarkRow(val id: Long, val surah: Int, val ayah: Int, val isPage: Boolean, val color: Int, val folderId: Long? = null, val createdAt: Long)
    @Serializable data class NoteRow(val id: Long, val surah: Int, val ayah: Int, val text: String, val createdAt: Long, val updatedAt: Long)
    @Serializable data class HighlightRow(val id: Long, val surah: Int, val ayah: Int, val color: Int, val createdAt: Long)
    @Serializable data class KhatmahRow(
        val id: Long, val name: String, val startDay: Long, val goalDays: Int, val startPage: Int, val endPage: Int,
        val currentPage: Int, val completedDay: Long? = null, val createdAt: Long,
    )
    @Serializable data class KhatmahLogRow(val id: Long, val khatmahId: Long, val day: Long, val fromPage: Int, val toPage: Int)
    @Serializable data class MemoCardRow(
        val id: Long, val surah: Int, val fromAyah: Int, val toAyah: Int, val page: Int, val intervalDays: Int, val ease: Float,
        val reps: Int, val lapses: Int, val dueDay: Long, val lastReviewDay: Long? = null, val createdDay: Long,
    )
    @Serializable data class MemoReviewRow(val id: Long, val cardId: Long, val day: Long, val grade: Int)
    @Serializable data class ReminderRow(val id: Long, val type: Int, val hour: Int, val minute: Int, val daysMask: Int, val enabled: Boolean, val khatmahId: Long? = null)

    val itemCount: Int get() = bookmarks.size + notes.size + highlights.size + khatmat.size + memoCards.size + reminders.size

    companion object {
        const val FORMAT = "almushaf-backup"
        const val VERSION = 1
    }
}

sealed interface RestoreResult {
    data class Restored(val items: Int) : RestoreResult
    /** Not a backup of this app, or damaged. */
    data object NotABackup : RestoreResult
    /** Written by a newer version of the app than this one can read. */
    data object TooNew : RestoreResult
}

/**
 * Sync of the backup with a cloud account. Not implemented: a provider (and the owner's choice
 * of one) is needed first. The settings screen offers it only when [available] is true.
 */
interface CloudSync {
    val available: Boolean
    suspend fun upload(backupJson: String)
    suspend fun download(): String?

    object Unavailable : CloudSync {
        override val available = false
        override suspend fun upload(backupJson: String) = Unit
        override suspend fun download(): String? = null
    }
}

/** Export and restore of everything the user has created: bookmarks, notes, highlights, khatmat, plans, reminders. */
@Singleton
class BackupRepository @Inject constructor(
    private val dao: BackupDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    val cloud: CloudSync = CloudSync.Unavailable

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun export(): String = withContext(io) {
        json.encodeToString(
            BackupFile.serializer(),
            BackupFile(
                createdAt = System.currentTimeMillis(),
                lastRead = dao.lastRead().map { BackupFile.LastReadRow(it.mushaf, it.page, it.surah, it.ayah, it.updatedAt) },
                folders = dao.folders().map { BackupFile.FolderRow(it.id, it.name, it.createdAt) },
                bookmarks = dao.bookmarks().map { BackupFile.BookmarkRow(it.id, it.surah, it.ayah, it.isPage, it.color, it.folderId, it.createdAt) },
                notes = dao.notes().map { BackupFile.NoteRow(it.id, it.surah, it.ayah, it.text, it.createdAt, it.updatedAt) },
                highlights = dao.highlights().map { BackupFile.HighlightRow(it.id, it.surah, it.ayah, it.color, it.createdAt) },
                khatmat = dao.khatmat().map {
                    BackupFile.KhatmahRow(it.id, it.name, it.startDay, it.goalDays, it.startPage, it.endPage, it.currentPage, it.completedDay, it.createdAt)
                },
                khatmahLogs = dao.khatmahLogs().map { BackupFile.KhatmahLogRow(it.id, it.khatmahId, it.day, it.fromPage, it.toPage) },
                memoCards = dao.memoCards().map {
                    BackupFile.MemoCardRow(it.id, it.surah, it.fromAyah, it.toAyah, it.page, it.intervalDays, it.ease, it.reps, it.lapses, it.dueDay, it.lastReviewDay, it.createdDay)
                },
                memoReviews = dao.memoReviews().map { BackupFile.MemoReviewRow(it.id, it.cardId, it.day, it.grade) },
                reminders = dao.reminders().filter { it.planId == null }.map { BackupFile.ReminderRow(it.id, it.type, it.hour, it.minute, it.daysMask, it.enabled, it.khatmahId) },
                readingTime = dao.readingTime().map { BackupFile.ReadingTimeRow(it.day, it.seconds) },
                readingPages = dao.readingPages().map { BackupFile.ReadingPageRow(it.day, it.page) },
            ),
        )
    }

    /**
     * Replaces the user's data with the backup. Nothing is changed unless the whole file is
     * valid: rows that refer to ayat or pages outside the Quran make the file invalid.
     */
    suspend fun restore(text: String): RestoreResult = withContext(io) {
        val backup = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (_: SerializationException) {
            return@withContext RestoreResult.NotABackup
        } catch (_: IllegalArgumentException) {
            return@withContext RestoreResult.NotABackup
        }
        if (backup.format != BackupFile.FORMAT) return@withContext RestoreResult.NotABackup
        if (backup.version > BackupFile.VERSION) return@withContext RestoreResult.TooNew
        if (!valid(backup)) return@withContext RestoreResult.NotABackup
        val folderIds = backup.folders.map { it.id }.toSet()
        dao.replaceAll(
            lastRead = backup.lastRead.map { LastReadEntity(it.mushaf, it.page, it.surah, it.ayah, it.updatedAt) },
            folders = backup.folders.map { BookmarkFolderEntity(it.id, it.name, it.createdAt) },
            bookmarks = backup.bookmarks.map {
                BookmarkEntity(it.id, it.surah, it.ayah, it.isPage, it.color, it.folderId?.takeIf { f -> f in folderIds }, it.createdAt)
            },
            notes = backup.notes.map { NoteEntity(it.id, it.surah, it.ayah, it.text, it.createdAt, it.updatedAt) },
            highlights = backup.highlights.map { HighlightEntity(it.id, it.surah, it.ayah, it.color, it.createdAt) },
            khatmat = backup.khatmat.map {
                KhatmahEntity(it.id, it.name, it.startDay, it.goalDays, it.startPage, it.endPage, it.currentPage, it.completedDay, it.createdAt)
            },
            khatmahLogs = backup.khatmahLogs.map { KhatmahLogEntity(it.id, it.khatmahId, it.day, it.fromPage, it.toPage) },
            memoCards = backup.memoCards.map {
                MemoCardEntity(it.id, it.surah, it.fromAyah, it.toAyah, it.page, it.intervalDays, it.ease, it.reps, it.lapses, it.dueDay, it.lastReviewDay, it.createdDay)
            },
            memoReviews = backup.memoReviews.map { MemoReviewEntity(it.id, it.cardId, it.day, it.grade) },
            reminders = backup.reminders.map { ReminderEntity(it.id, it.type, it.hour, it.minute, it.daysMask, it.enabled, it.khatmahId) },
            readingTime = backup.readingTime?.map { ReadingTimeEntity(it.day, it.seconds) },
            readingPages = backup.readingPages?.map { ReadingPageEntity(it.day, it.page) },
        )
        RestoreResult.Restored(backup.itemCount)
    }

    private fun valid(b: BackupFile): Boolean {
        fun ayah(surah: Int, ayah: Int) = surah in 1..114 && ayah in 1..286
        return b.bookmarks.all { ayah(it.surah, it.ayah) } &&
            b.notes.all { ayah(it.surah, it.ayah) } &&
            b.highlights.all { ayah(it.surah, it.ayah) } &&
            b.lastRead.all { ayah(it.surah, it.ayah) && it.page in 1..700 } &&
            b.khatmat.all { it.startPage in 1..700 && it.endPage >= it.startPage && it.goalDays >= 1 } &&
            b.memoCards.all { ayah(it.surah, it.fromAyah) && it.toAyah >= it.fromAyah } &&
            b.reminders.all { it.hour in 0..23 && it.minute in 0..59 } &&
            b.readingTime.orEmpty().all { it.day > 0 && it.seconds in 0..86_400 } &&
            b.readingPages.orEmpty().all { it.day > 0 && it.page in 1..700 }
    }
}
