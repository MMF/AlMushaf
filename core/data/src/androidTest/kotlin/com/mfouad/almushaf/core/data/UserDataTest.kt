package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.UserDatabase
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDataTest {
    private lateinit var db: UserDatabase
    private lateinit var reading: ReadingRepository
    private lateinit var annotations: AnnotationRepository
    private val mushaf = MushafId.HAFS_MADINAH_1422

    @Before fun setUp() {
        db = TestDatabases.inMemoryUserDb()
        reading = ReadingRepository(db.readingDao())
        annotations = AnnotationRepository(db.annotationDao())
    }

    @After fun tearDown() = db.close()

    @Test fun lastReadIsKeptPerMushaf() = runTest {
        assertThat(reading.lastRead(mushaf)).isNull()
        reading.savePosition(mushaf, 42, AyahKey(2, 253), now = 1_000)
        reading.savePosition(MushafId("other"), 7, AyahKey(2, 38), now = 2_000)
        assertThat(reading.lastRead(mushaf)!!.page).isEqualTo(42)
        assertThat(reading.lastRead(MushafId("other"))!!.page).isEqualTo(7)
    }

    @Test fun oneSittingMakesOneHistoryEntry() = runTest {
        val t0 = 10_000_000L
        reading.savePosition(mushaf, 1, AyahKey(1, 1), now = t0)
        reading.savePosition(mushaf, 2, AyahKey(2, 1), now = t0 + 60_000)
        reading.savePosition(mushaf, 3, AyahKey(2, 6), now = t0 + 120_000)
        var history = reading.observeHistory().first()
        assertThat(history).hasSize(1)
        assertThat(history.single().page).isEqualTo(3)

        // Coming back after a long break starts a new entry.
        reading.savePosition(mushaf, 50, AyahKey(3, 1), now = t0 + 120_000 + ReadingRepository.SESSION_GAP_MS + 1)
        history = reading.observeHistory().first()
        assertThat(history.map { it.page }).containsExactly(50, 3).inOrder()
    }

    @Test fun historyIsCapped() = runTest {
        repeat(ReadingRepository.HISTORY_SIZE + 10) { i ->
            reading.savePosition(mushaf, i + 1, AyahKey(2, 1), now = i * (ReadingRepository.SESSION_GAP_MS + 1))
        }
        assertThat(reading.observeHistory(100).first()).hasSize(ReadingRepository.HISTORY_SIZE)
    }

    @Test fun bookmarkTogglesAndSeparatesPageFromAyah() = runTest {
        val key = AyahKey(2, 255)
        assertThat(annotations.toggleBookmark(key, isPage = false)).isTrue()
        assertThat(annotations.toggleBookmark(key, isPage = true)).isTrue()
        assertThat(annotations.bookmarks.first()).hasSize(2)
        assertThat(annotations.toggleBookmark(key, isPage = false)).isFalse()
        assertThat(annotations.bookmarks.first().single().isPage).isTrue()
    }

    @Test fun deletingAFolderKeepsItsBookmarks() = runTest {
        val folder = annotations.createFolder("Hifz")
        annotations.toggleBookmark(AyahKey(18, 1), isPage = false)
        val bookmark = annotations.bookmarks.first().single()
        annotations.moveBookmark(bookmark.id, folder)
        assertThat(annotations.bookmarks.first().single().folderId).isEqualTo(folder)
        annotations.deleteFolder(folder)
        assertThat(annotations.folders.first()).isEmpty()
        assertThat(annotations.bookmarks.first().single().folderId).isNull()
    }

    @Test fun noteIsSavedUpdatedAndClearedByBlankText() = runTest {
        val key = AyahKey(94, 5)
        annotations.saveNote(key, "  With hardship comes ease  ")
        assertThat(annotations.note(key)).isEqualTo("With hardship comes ease")
        annotations.saveNote(key, "Updated")
        assertThat(annotations.notes.first()).hasSize(1)
        assertThat(annotations.note(key)).isEqualTo("Updated")
        annotations.saveNote(key, "   ")
        assertThat(annotations.note(key)).isNull()
    }

    @Test fun highlightSetReplaceAndClear() = runTest {
        val key = AyahKey(1, 5)
        annotations.setHighlight(key, 1)
        annotations.setHighlight(key, 3)
        assertThat(annotations.highlights.first()).containsExactly(key, 3)
        annotations.setHighlight(key, null)
        assertThat(annotations.highlights.first()).isEmpty()
    }
}

@RunWith(AndroidJUnit4::class)
class DefaultsTest {
    private val store = com.mfouad.almushaf.core.datastore.UserPreferencesStore(TestDatabases.context)

    @Test fun freshInstallGetsTheNewDefaultReciterAndKeepsIt() = runTest {
        store.reset()
        assertThat(store.preferences.first().reciterId).isEqualTo(com.mfouad.almushaf.core.model.Defaults.RECITER)
        store.setOnboardingDone()
        assertThat(store.preferences.first().reciterId).isEqualTo(com.mfouad.almushaf.core.model.Defaults.RECITER)
    }

    @Test fun aReciterTheUserChoseIsNeverOverridden() = runTest {
        store.reset()
        store.setReciter(2)
        store.setOnboardingDone()
        assertThat(store.preferences.first().reciterId).isEqualTo(2)
        // Finishing onboarding again (e.g. after a restore) changes nothing.
        store.setOnboardingDone()
        assertThat(store.preferences.first().reciterId).isEqualTo(2)
        store.reset()
    }
}
