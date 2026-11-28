package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MushafLayoutTest {
    private val repo = TestDatabases.mushafRepository
    private val id = MushafId.HAFS_MADINAH_1422

    @Test fun has604PagesCoveringEveryAyahInOrder() = runTest {
        val pages = repo.pages(id)
        assertThat(pages).hasSize(604)
        assertThat(pages.first().firstAyahId).isEqualTo(1)
        assertThat(pages.last().lastAyahId).isEqualTo(6236)
        for (i in 1 until pages.size) {
            assertThat(pages[i].firstAyahId).isEqualTo(pages[i - 1].lastAyahId + 1)
        }
    }

    @Test fun openingPageIsAlFatihah() = runTest {
        val page = repo.page(id, 1)!!
        assertThat(page.lines.first().type).isEqualTo(LineType.SURAH_HEADER)
        assertThat(page.lines.count { it.type == LineType.AYAH }).isEqualTo(7)
        assertThat(page.linesPerPage).isEqualTo(8)
        val words = page.lines.flatMap { it.words }
        assertThat(words.first().key).isEqualTo(AyahKey(1, 1))
        assertThat(words.count { it.isAyahEnd }).isEqualTo(7)
    }

    @Test fun ordinaryPageHasFifteenLinesOfWords() = runTest {
        val page = repo.page(id, 3)!!
        assertThat(page.lines).hasSize(15)
        assertThat(page.linesPerPage).isEqualTo(15)
        assertThat(page.lines.all { it.type == LineType.AYAH && it.words.isNotEmpty() && !it.centered }).isTrue()
        // Words are in reading order: ayah ids never decrease across the page.
        val ids = page.lines.flatMap { it.words }.map { it.ayahId }
        assertThat(ids).isInOrder()
        assertThat(ids.first()).isEqualTo(page.firstAyahId)
        assertThat(ids.last()).isEqualTo(page.lastAyahId)
    }

    @Test fun surahStartingMidPageHasHeaderAndBasmala() = runTest {
        // Al Imran begins at the top of page 50.
        val page = repo.page(id, 50)!!
        assertThat(page.lines[0].type).isEqualTo(LineType.SURAH_HEADER)
        assertThat(page.lines[0].surah).isEqualTo(3)
        assertThat(page.lines[1].type).isEqualTo(LineType.BASMALA)
        // The last page holds three surahs.
        val last = repo.page(id, 604)!!
        assertThat(last.lines.filter { it.type == LineType.SURAH_HEADER }.map { it.surah }).containsExactly(112, 113, 114).inOrder()
    }

    @Test fun findsThePageOfAnAyah() = runTest {
        assertThat(repo.pageOfAyah(id, 1)).isEqualTo(1)
        assertThat(repo.pageOfAyah(id, 8)).isEqualTo(2)
        // Ayat al-Kursi (2:255) is on page 42.
        assertThat(repo.pageOfAyah(id, 262)).isEqualTo(42)
        assertThat(repo.pageOfAyah(id, 6236)).isEqualTo(604)
    }

    @Test fun everyPageLoadsWithWordsOnEveryAyahLine() = runTest {
        var glyphs = 0
        for (p in 1..604) {
            val page = repo.page(id, p)!!
            assertThat(page.lines.size).isAtMost(15)
            for (line in page.lines) {
                if (line.type == LineType.AYAH) assertThat(line.words).isNotEmpty() else assertThat(line.words).isEmpty()
                glyphs += line.words.size
            }
        }
        assertThat(glyphs).isEqualTo(77429 + 6236)
    }
}
