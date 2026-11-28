package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.ReminderEntity
import com.mfouad.almushaf.core.database.user.UserDatabase
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.Recall
import com.mfouad.almushaf.core.model.TajweedRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private lateinit var db: UserDatabase
    private lateinit var other: UserDatabase
    private val time = FakeTime()

    @Before fun setUp() {
        db = TestDatabases.inMemoryUserDb()
        other = TestDatabases.inMemoryUserDb()
    }

    @After fun tearDown() {
        db.close()
        other.close()
    }

    private suspend fun fill(db: UserDatabase) {
        val annotations = AnnotationRepository(db.annotationDao())
        val folder = annotations.createFolder("Hifz")
        annotations.toggleBookmark(AyahKey(2, 255), isPage = false)
        annotations.moveBookmark(annotations.bookmarks.first().single().id, folder)
        annotations.saveNote(AyahKey(94, 5), "ease")
        annotations.setHighlight(AyahKey(1, 5), 2)
        ReadingRepository(db.readingDao()).savePosition(MushafId.HAFS_MADINAH_1422, 42, AyahKey(2, 253))
        val khatmat = KhatmahRepository(db.khatmahDao(), time)
        val k = khatmat.create("Monthly", 30)
        khatmat.markPortionDone(k)
        val memo = MemorisationRepository(db.memorisationDao(), TestDatabases.quranRepository, TestDatabases.mushafRepository, time)
        memo.addSurah(112)
        memo.review(memo.due().single().id, Recall.GOOD)
        db.reminderDao().upsert(ReminderEntity(type = 0, hour = 20, minute = 30, daysMask = 127, enabled = true, khatmahId = k))
    }

    @Test fun exportThenRestoreOnAnotherDeviceBringsEverythingBack() = runTest {
        fill(db)
        val file = BackupRepository(db.backupDao(), Dispatchers.IO).export()
        assertThat(file).contains("almushaf-backup")

        val result = BackupRepository(other.backupDao(), Dispatchers.IO).restore(file)
        assertThat(result).isInstanceOf(RestoreResult.Restored::class.java)

        val annotations = AnnotationRepository(other.annotationDao())
        val bookmark = annotations.bookmarks.first().single()
        assertThat(bookmark.ayah).isEqualTo(AyahKey(2, 255))
        assertThat(annotations.folders.first().single().id).isEqualTo(bookmark.folderId)
        assertThat(annotations.note(AyahKey(94, 5))).isEqualTo("ease")
        assertThat(annotations.highlights.first()).containsExactly(AyahKey(1, 5), 2)
        assertThat(ReadingRepository(other.readingDao()).lastRead(MushafId.HAFS_MADINAH_1422)!!.page).isEqualTo(42)
        val khatmah = KhatmahRepository(other.khatmahDao(), time).all.first().single()
        assertThat(khatmah.khatmah.currentPage).isEqualTo(22)
        assertThat(khatmah.pagesReadToday).isEqualTo(21)
        val card = other.memorisationDao().cards().single()
        assertThat(card.reps).isEqualTo(1)
        assertThat(other.reminderDao().all().single().hour).isEqualTo(20)
    }

    @Test fun restoreReplacesWhatWasThere() = runTest {
        fill(db)
        val file = BackupRepository(db.backupDao(), Dispatchers.IO).export()
        AnnotationRepository(other.annotationDao()).saveNote(AyahKey(3, 3), "to be replaced")
        BackupRepository(other.backupDao(), Dispatchers.IO).restore(file)
        val notes = AnnotationRepository(other.annotationDao()).notes.first()
        assertThat(notes.map { it.ayah }).containsExactly(AyahKey(94, 5))
    }

    @Test fun rejectsFilesThatAreNotBackupsAndLeavesDataAlone() = runTest {
        fill(other)
        val repo = BackupRepository(other.backupDao(), Dispatchers.IO)
        assertThat(repo.restore("hello")).isEqualTo(RestoreResult.NotABackup)
        assertThat(repo.restore("{\"format\":\"something-else\",\"version\":1}")).isEqualTo(RestoreResult.NotABackup)
        assertThat(repo.restore("{\"format\":\"almushaf-backup\",\"version\":99}")).isEqualTo(RestoreResult.TooNew)
        // A bookmark on an ayah that cannot exist.
        val bad = "{\"format\":\"almushaf-backup\",\"version\":1,\"bookmarks\":[{\"id\":1,\"surah\":200,\"ayah\":1,\"isPage\":false,\"color\":0,\"createdAt\":1}]}"
        assertThat(repo.restore(bad)).isEqualTo(RestoreResult.NotABackup)
        assertThat(AnnotationRepository(other.annotationDao()).bookmarks.first()).hasSize(1)
    }

    @Test fun emptyBackupRestoresToEmpty() = runTest {
        val file = BackupRepository(db.backupDao(), Dispatchers.IO).export()
        fill(other)
        assertThat(BackupRepository(other.backupDao(), Dispatchers.IO).restore(file)).isEqualTo(RestoreResult.Restored(0))
        assertThat(AnnotationRepository(other.annotationDao()).bookmarks.first()).isEmpty()
    }

    @Test fun cloudSyncAndMissingDatasetsReportThemselvesUnavailable() {
        assertThat(BackupRepository(db.backupDao(), Dispatchers.IO).cloud.available).isFalse()
        assertThat(QiraatRepository.Unavailable.available).isFalse()
        assertThat(TopicRepository.Unavailable.available).isFalse()
        assertThat(IrabRepository.Unavailable.available).isFalse()
    }
}

@RunWith(AndroidJUnit4::class)
class TajweedTest {
    private val tajweed = TajweedRepository(TestDatabases.quran.quranDao(), TestDatabases.quranRepository, Dispatchers.IO)

    @Test fun everyAyahHasSpansInsideItsText() = runTest {
        val all = tajweed.allSpans()
        assertThat(all).hasSize(6236)
        val ayat = TestDatabases.quranRepository.ayahRange(1, 6236)
        for (ayah in ayat) {
            val spans = all.getValue(ayah.id)
            var last = 0
            for (span in spans) {
                assertThat(span.start).isAtLeast(last)
                assertThat(span.end).isAtMost(ayah.text.length)
                last = span.end
            }
        }
    }

    @Test fun basmalaIsMarkedAsReadersExpect() = runTest {
        val text = TestDatabases.quranRepository.ayahById(1)!!.text
        val spans = tajweed.spans(1)
        fun textOf(rule: TajweedRule) = spans.filter { it.rule == rule }.map { text.substring(it.start, it.end) }
        // The three hamzat al-wasl of "Allah", "ar-Rahman", "ar-Rahim".
        assertThat(textOf(TajweedRule.HAMZAT_WASL)).hasSize(3)
        // The lam of the article is silent before ra in both names.
        assertThat(textOf(TajweedRule.LAM_SHAMSIYYAH)).containsExactly("ل", "ل")
        assertThat(spans.map { it.rule }).containsAtLeast(TajweedRule.MADD_NORMAL, TajweedRule.MADD_PERMISSIBLE)
    }

    @Test fun findsExamplesOfARule() = runTest {
        val examples = tajweed.examples(TajweedRule.QALQALAH, count = 3)
        assertThat(examples).hasSize(3)
        for (e in examples) assertThat(e.spans.any { it.rule == TajweedRule.QALQALAH }).isTrue()
        // Every rule in the list has at least one example in the mushaf.
        for (rule in TajweedRule.entries) assertThat(tajweed.examples(rule, 1)).isNotEmpty()
    }
}
