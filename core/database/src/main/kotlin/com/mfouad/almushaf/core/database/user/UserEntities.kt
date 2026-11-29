package com.mfouad.almushaf.core.database.user

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "last_read")
data class LastReadEntity(
    @PrimaryKey val mushaf: String,
    val page: Int,
    val surah: Int,
    val ayah: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "reading_history", indices = [Index("timestamp")])
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mushaf: String,
    val page: Int,
    val surah: Int,
    val ayah: Int,
    val timestamp: Long,
)

@Entity(tableName = "bookmark_folder")
data class BookmarkFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "bookmark",
    foreignKeys = [
        ForeignKey(
            entity = BookmarkFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folder_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["surah", "ayah", "is_page"], unique = true), Index("folder_id")],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val ayah: Int,
    /** True when the user bookmarked the page rather than a specific ayah. */
    @ColumnInfo(name = "is_page") val isPage: Boolean,
    /** Index into the bookmark colour palette. */
    val color: Int,
    @ColumnInfo(name = "folder_id") val folderId: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "note", indices = [Index(value = ["surah", "ayah"], unique = true)])
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val ayah: Int,
    val text: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "highlight", indices = [Index(value = ["surah", "ayah"], unique = true)])
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val ayah: Int,
    val color: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** One surah of one reciter, queued for or stored as an offline download. */
@Entity(tableName = "audio_download", primaryKeys = ["reciter_id", "surah"], indices = [Index("state")])
data class AudioDownloadEntity(
    @ColumnInfo(name = "reciter_id") val reciterId: Int,
    val surah: Int,
    /** 0 queued, 1 downloading, 2 paused, 3 done, 4 failed. */
    val state: Int,
    @ColumnInfo(name = "bytes_downloaded") val bytesDownloaded: Long,
    @ColumnInfo(name = "total_bytes") val totalBytes: Long,
    @ColumnInfo(name = "queued_at") val queuedAt: Long,
)

@Entity(tableName = "search_history", indices = [Index(value = ["query"], unique = true)])
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    @ColumnInfo(name = "searched_at") val searchedAt: Long,
)

@Entity(tableName = "khatmah")
data class KhatmahEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "start_day") val startDay: Long,
    @ColumnInfo(name = "goal_days") val goalDays: Int,
    @ColumnInfo(name = "start_page") val startPage: Int,
    @ColumnInfo(name = "end_page") val endPage: Int,
    /** Next page to read. */
    @ColumnInfo(name = "current_page") val currentPage: Int,
    @ColumnInfo(name = "completed_day") val completedDay: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** Pages read for a khatmah on one day. */
@Entity(tableName = "khatmah_log", indices = [Index(value = ["khatmah_id", "day"])])
data class KhatmahLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "khatmah_id") val khatmahId: Long,
    val day: Long,
    @ColumnInfo(name = "from_page") val fromPage: Int,
    @ColumnInfo(name = "to_page") val toPage: Int,
)

/** A passage being memorised (the ayat of one surah that share a page) and its review state. */
@Entity(tableName = "memo_card", indices = [Index(value = ["surah", "from_ayah"], unique = true), Index("due_day")])
data class MemoCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    @ColumnInfo(name = "from_ayah") val fromAyah: Int,
    @ColumnInfo(name = "to_ayah") val toAyah: Int,
    val page: Int,
    @ColumnInfo(name = "interval_days") val intervalDays: Int,
    val ease: Float,
    val reps: Int,
    val lapses: Int,
    @ColumnInfo(name = "due_day") val dueDay: Long,
    @ColumnInfo(name = "last_review_day") val lastReviewDay: Long?,
    @ColumnInfo(name = "created_day") val createdDay: Long,
)

@Entity(tableName = "memo_review", indices = [Index("card_id"), Index("day")])
data class MemoReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "card_id") val cardId: Long,
    val day: Long,
    /** 0 again, 1 hard, 2 good, 3 easy. */
    val grade: Int,
)

@Entity(tableName = "reminder")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 0 wird, 1 al-Kahf on Friday, 2 memorisation review. */
    val type: Int,
    val hour: Int,
    val minute: Int,
    /** Bit 0 = Monday ... bit 6 = Sunday. */
    @ColumnInfo(name = "days_mask") val daysMask: Int,
    val enabled: Boolean,
    @ColumnInfo(name = "khatmah_id") val khatmahId: Long?,
    /** Ready-made plan a type-3 reminder belongs to. */
    @ColumnInfo(name = "plan_id") val planId: String? = null,
)

/** What the user chose for a ready-made plan. Kept when the plan is removed, so its history stays meaningful. */
@Entity(tableName = "plan_state")
data class PlanStateEntity(
    @PrimaryKey @ColumnInfo(name = "plan_id") val planId: String,
    val enabled: Boolean,
    val paused: Boolean,
    @ColumnInfo(name = "enabled_day") val enabledDay: Long,
    /** Comma-separated minutes after midnight. */
    @ColumnInfo(name = "reminder_times") val reminderTimes: String,
    @ColumnInfo(name = "repeat_override") val repeatOverride: Int?,
    val loop: Boolean,
    @ColumnInfo(name = "ramadan_pace") val ramadanPace: Int,
    @ColumnInfo(name = "custom_days") val customDays: Int,
    @ColumnInfo(name = "moon_adjustment") val moonAdjustment: Int,
    @ColumnInfo(name = "khatmah_id") val khatmahId: Long?,
)

/** One time a plan was done. Never deleted with the plan. */
@Entity(tableName = "plan_completion", indices = [Index(value = ["plan_id", "day"])])
data class PlanCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_id") val planId: String,
    val day: Long,
    /** 0 read, 1 listened. */
    val source: Int,
    val at: Long,
)

/** Pages of a plan's reading shown on a day; the reading counts when all of them have been. */
@Entity(tableName = "plan_reading", primaryKeys = ["plan_id", "day", "page"])
data class PlanReadingEntity(
    @ColumnInfo(name = "plan_id") val planId: String,
    val day: Long,
    val page: Int,
)

/** Time spent reading on one day (an epoch day in the device's time zone), in seconds. */
@Entity(tableName = "reading_time")
data class ReadingTimeEntity(
    @PrimaryKey val day: Long,
    val seconds: Int,
)

/** A page rested on long enough to count as read on a day; one row however often it is returned to. */
@Entity(tableName = "reading_page", primaryKeys = ["day", "page"])
data class ReadingPageEntity(
    val day: Long,
    val page: Int,
)
