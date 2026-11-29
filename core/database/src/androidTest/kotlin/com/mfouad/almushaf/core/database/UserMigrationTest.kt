package com.mfouad.almushaf.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.AudioDownloadEntity
import com.mfouad.almushaf.core.database.user.UserDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserMigrationTest {
    private val name = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), UserDatabase::class.java)

    @Test fun migrate1To2KeepsUserDataAndAddsNewTables() {
        helper.createDatabase(name, 1).use { db ->
            db.execSQL("INSERT INTO last_read (mushaf, page, surah, ayah, updated_at) VALUES ('hafs_madinah_1422', 42, 2, 253, 1000)")
            db.execSQL("INSERT INTO bookmark_folder (id, name, created_at) VALUES (1, 'Hifz', 1000)")
            db.execSQL("INSERT INTO bookmark (surah, ayah, is_page, color, folder_id, created_at) VALUES (2, 255, 0, 1, 1, 1000)")
            db.execSQL("INSERT INTO note (surah, ayah, text, created_at, updated_at) VALUES (94, 5, 'ease', 1000, 2000)")
            db.execSQL("INSERT INTO highlight (surah, ayah, color, created_at) VALUES (1, 5, 2, 1000)")
        }
        // Validates the migrated schema against Room's expected version 2 schema.
        helper.runMigrationsAndValidate(name, 2, true, UserMigrations.MIGRATION_1_2).use { db ->
            db.query("SELECT page FROM last_read").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getInt(0)).isEqualTo(42)
            }
            db.query("SELECT COUNT(*) FROM bookmark").use { c ->
                c.moveToFirst()
                assertThat(c.getInt(0)).isEqualTo(1)
            }
            db.query("SELECT text FROM note").use { c ->
                c.moveToFirst()
                assertThat(c.getString(0)).isEqualTo("ease")
            }
            db.query("SELECT COUNT(*) FROM audio_download").use { c ->
                c.moveToFirst()
                assertThat(c.getInt(0)).isEqualTo(0)
            }
        }
    }

    @Test fun migrate2To3KeepsDownloadsAndAddsPlanningTables() {
        helper.createDatabase(name, 2).use { db ->
            db.execSQL("INSERT INTO audio_download (reciter_id, surah, state, bytes_downloaded, total_bytes, queued_at) VALUES (7, 1, 3, 100, 100, 1)")
            db.execSQL("INSERT INTO search_history (query, searched_at) VALUES ('الصبر', 5)")
            db.execSQL("INSERT INTO bookmark (surah, ayah, is_page, color, folder_id, created_at) VALUES (18, 1, 0, 0, NULL, 1000)")
        }
        helper.runMigrationsAndValidate(name, 3, true, UserMigrations.MIGRATION_2_3).use { db ->
            db.query("SELECT state FROM audio_download").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getInt(0)).isEqualTo(3)
            }
            db.query("SELECT query FROM search_history").use { c ->
                c.moveToFirst()
                assertThat(c.getString(0)).isEqualTo("الصبر")
            }
            for (table in listOf("khatmah", "khatmah_log", "memo_card", "memo_review", "reminder")) {
                db.query("SELECT COUNT(*) FROM $table").use { c ->
                    c.moveToFirst()
                    assertThat(c.getInt(0)).isEqualTo(0)
                }
            }
        }
    }

    @Test fun migrate3To4KeepsRemindersAndAddsPlanTables() {
        helper.createDatabase(name, 3).use { db ->
            db.execSQL("INSERT INTO reminder (type, hour, minute, days_mask, enabled, khatmah_id) VALUES (1, 9, 30, 16, 1, NULL)")
        }
        helper.runMigrationsAndValidate(name, 4, true, UserMigrations.MIGRATION_3_4).use { db ->
            db.query("SELECT hour, minute, plan_id FROM reminder").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getInt(0)).isEqualTo(9)
                assertThat(c.getInt(1)).isEqualTo(30)
                assertThat(c.isNull(2)).isTrue()
            }
            for (table in listOf("plan_state", "plan_completion", "plan_reading")) {
                db.query("SELECT COUNT(*) FROM $table").use { c ->
                    c.moveToFirst()
                    assertThat(c.getInt(0)).isEqualTo(0)
                }
            }
        }
    }

    @Test fun migrate4To5KeepsKhatmatAndAddsReadingStatistics() {
        helper.createDatabase(name, 4).use { db ->
            db.execSQL("INSERT INTO khatmah (name, start_day, goal_days, start_page, end_page, current_page, completed_day, created_at) VALUES ('kept', 1, 30, 1, 604, 40, NULL, 1)")
        }
        helper.runMigrationsAndValidate(name, 5, true, UserMigrations.MIGRATION_4_5).use { db ->
            db.query("SELECT name, current_page FROM khatmah").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getString(0)).isEqualTo("kept")
                assertThat(c.getInt(1)).isEqualTo(40)
            }
            db.execSQL("INSERT INTO reading_time (day, seconds) VALUES (20000, 600)")
            db.execSQL("INSERT INTO reading_page (day, page) VALUES (20000, 3)")
            for (table in listOf("reading_time", "reading_page")) {
                db.query("SELECT COUNT(*) FROM $table").use { c ->
                    c.moveToFirst()
                    assertThat(c.getInt(0)).isEqualTo(1)
                }
            }
        }
    }

    @Test fun migratesFromTheFirstVersionToTheLatest() {
        helper.createDatabase(name, 1).use { db ->
            db.execSQL("INSERT INTO note (surah, ayah, text, created_at, updated_at) VALUES (2, 255, 'kept', 1, 1)")
        }
        helper.runMigrationsAndValidate(name, 5, true, *UserMigrations.ALL).use { db ->
            db.query("SELECT text FROM note").use { c ->
                c.moveToFirst()
                assertThat(c.getString(0)).isEqualTo("kept")
            }
        }
    }

    @Test fun allMigrationsOpenWithTheCurrentRoomDatabase() = runTest {
        helper.createDatabase(name, 1).close()
        val db = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java, name)
            .addMigrations(*UserMigrations.ALL)
            .build()
        db.audioDownloadDao().upsert(AudioDownloadEntity(7, 1, 0, 0, 100, 1))
        assertThat(db.audioDownloadDao().observeAll().first()).hasSize(1)
        db.close()
    }
}
