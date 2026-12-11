package com.mfouad.almushaf.core.database.user

import androidx.room.Database
import androidx.room.RoomDatabase

/** Everything the user creates. The only database with migrations, and the only one backed up. */
@Database(
    entities = [
        LastReadEntity::class,
        ReadingHistoryEntity::class,
        BookmarkFolderEntity::class,
        BookmarkEntity::class,
        NoteEntity::class,
        HighlightEntity::class,
        AudioDownloadEntity::class,
        SearchHistoryEntity::class,
        KhatmahEntity::class,
        KhatmahLogEntity::class,
        MemoCardEntity::class,
        MemoReviewEntity::class,
        ReminderEntity::class,
        PlanStateEntity::class,
        PlanCompletionEntity::class,
        PlanReadingEntity::class,
        ReadingTimeEntity::class,
        ReadingPageEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun readingDao(): ReadingDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun audioDownloadDao(): AudioDownloadDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun khatmahDao(): KhatmahDao
    abstract fun memorisationDao(): MemorisationDao
    abstract fun reminderDao(): ReminderDao
    abstract fun planDao(): PlanDao
    abstract fun readingStatsDao(): ReadingStatsDao
    abstract fun backupDao(): BackupDao

    companion object {
        // Prefixed: this app installs over an older one with the same package, whose files must never be mistaken for its own.
        const val FILE = "almushaf_user.db"
    }
}
