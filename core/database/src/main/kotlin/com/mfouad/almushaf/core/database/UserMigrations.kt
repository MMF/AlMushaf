package com.mfouad.almushaf.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Hand-written migrations for the user database. Every schema change adds one here plus a test. */
object UserMigrations {

    /** Phase 2: offline recitation downloads and search history. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `audio_download` (`reciter_id` INTEGER NOT NULL, `surah` INTEGER NOT NULL, " +
                    "`state` INTEGER NOT NULL, `bytes_downloaded` INTEGER NOT NULL, `total_bytes` INTEGER NOT NULL, " +
                    "`queued_at` INTEGER NOT NULL, PRIMARY KEY(`reciter_id`, `surah`))",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_audio_download_state` ON `audio_download` (`state`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`query` TEXT NOT NULL, `searched_at` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_search_history_query` ON `search_history` (`query`)")
        }
    }

    /** Phase 4: khatmat, memorisation cards and reviews, reminders. Statements are Room's own, from the exported schema. */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `khatmah` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `start_day` INTEGER NOT NULL, `goal_days` INTEGER NOT NULL, `start_page` INTEGER NOT NULL, `end_page` INTEGER NOT NULL, `current_page` INTEGER NOT NULL, `completed_day` INTEGER, `created_at` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `khatmah_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `khatmah_id` INTEGER NOT NULL, `day` INTEGER NOT NULL, `from_page` INTEGER NOT NULL, `to_page` INTEGER NOT NULL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_khatmah_log_khatmah_id_day` ON `khatmah_log` (`khatmah_id`, `day`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `memo_card` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `surah` INTEGER NOT NULL, `from_ayah` INTEGER NOT NULL, `to_ayah` INTEGER NOT NULL, `page` INTEGER NOT NULL, `interval_days` INTEGER NOT NULL, `ease` REAL NOT NULL, `reps` INTEGER NOT NULL, `lapses` INTEGER NOT NULL, `due_day` INTEGER NOT NULL, `last_review_day` INTEGER, `created_day` INTEGER NOT NULL)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_memo_card_surah_from_ayah` ON `memo_card` (`surah`, `from_ayah`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_memo_card_due_day` ON `memo_card` (`due_day`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `memo_review` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `card_id` INTEGER NOT NULL, `day` INTEGER NOT NULL, `grade` INTEGER NOT NULL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_memo_review_card_id` ON `memo_review` (`card_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_memo_review_day` ON `memo_review` (`day`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `reminder` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` INTEGER NOT NULL, `hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `days_mask` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, `khatmah_id` INTEGER)")
        }
    }

    /** Ready-made plans: their state, completions and reading progress; reminders can belong to a plan. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `reminder` ADD COLUMN `plan_id` TEXT")
            db.execSQL("CREATE TABLE IF NOT EXISTS `plan_state` (`plan_id` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `paused` INTEGER NOT NULL, `enabled_day` INTEGER NOT NULL, `reminder_times` TEXT NOT NULL, `repeat_override` INTEGER, `loop` INTEGER NOT NULL, `ramadan_pace` INTEGER NOT NULL, `custom_days` INTEGER NOT NULL, `moon_adjustment` INTEGER NOT NULL, `khatmah_id` INTEGER, PRIMARY KEY(`plan_id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `plan_completion` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `plan_id` TEXT NOT NULL, `day` INTEGER NOT NULL, `source` INTEGER NOT NULL, `at` INTEGER NOT NULL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_completion_plan_id_day` ON `plan_completion` (`plan_id`, `day`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `plan_reading` (`plan_id` TEXT NOT NULL, `day` INTEGER NOT NULL, `page` INTEGER NOT NULL, PRIMARY KEY(`plan_id`, `day`, `page`))")
        }
    }

    /** Reading statistics: seconds read and pages read, per day. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `reading_time` (`day` INTEGER NOT NULL, `seconds` INTEGER NOT NULL, PRIMARY KEY(`day`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `reading_page` (`day` INTEGER NOT NULL, `page` INTEGER NOT NULL, PRIMARY KEY(`day`, `page`))")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
}
