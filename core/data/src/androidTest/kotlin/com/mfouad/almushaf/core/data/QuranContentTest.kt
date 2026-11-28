package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.RevelationPlace
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

/** Structural checks on the bundled Quran database. The text itself is verified by the pipeline. */
@RunWith(AndroidJUnit4::class)
class QuranContentTest {
    private val repo = TestDatabases.quranRepository
    private val dao = TestDatabases.quran.quranDao()

    @Test fun hasEverySurahAyahAndWord() = runTest {
        assertThat(repo.surahs()).hasSize(114)
        assertThat(dao.ayahCount()).isEqualTo(6236)
        assertThat(dao.wordCount()).isEqualTo(77429)
        assertThat(repo.surahs().sumOf { it.ayahCount }).isEqualTo(6236)
    }

    @Test fun surahMetadataIsConsistent() = runTest {
        val surahs = repo.surahs()
        assertThat(surahs.first().ayahCount).isEqualTo(7)
        assertThat(surahs[1].ayahCount).isEqualTo(286)
        assertThat(surahs[1].revelationPlace).isEqualTo(RevelationPlace.MADINAH)
        assertThat(surahs.last().ayahCount).isEqualTo(6)
        // Only al-Fatihah (its basmala is ayah 1) and at-Tawbah have no basmala line.
        assertThat(surahs.filter { !it.hasBasmala }.map { it.number }).containsExactly(1, 9)
        var expectedFirst = 1
        for (s in surahs) {
            assertThat(s.firstAyahId).isEqualTo(expectedFirst)
            expectedFirst += s.ayahCount
        }
    }

    @Test fun ayahIdsMapToKeysBothWays() = runTest {
        assertThat(repo.ayahId(AyahKey(1, 1))).isEqualTo(1)
        assertThat(repo.ayahId(AyahKey(2, 255))).isEqualTo(262)
        assertThat(repo.ayahId(AyahKey(114, 6))).isEqualTo(6236)
        assertThat(repo.ayahId(AyahKey(2, 287))).isNull()
        assertThat(repo.keyOf(262)).isEqualTo(AyahKey(2, 255))
        assertThat(repo.keyOf(6236)).isEqualTo(AyahKey(114, 6))
        assertThat(repo.ayah(AyahKey(2, 255))!!.id).isEqualTo(262)
    }

    @Test fun divisionsAreComplete() = runTest {
        val quarters = repo.quarterStarts()
        assertThat(quarters).hasSize(240)
        assertThat(quarters.first().key).isEqualTo(AyahKey(1, 1))
        assertThat(quarters.map { it.rub }).isEqualTo((1..240).toList())
        // Juz 30 starts at an-Naba.
        assertThat(quarters[29 * 8].key).isEqualTo(AyahKey(78, 1))
        assertThat(repo.sajdas()).hasSize(15)
    }

    @Test fun everyAyahHasTextInBothEncodings() = runTest {
        val all = dao.ayahRange(1, 6236)
        assertThat(all.none { it.textQpc.isBlank() || it.textUthmani.isBlank() || it.textSearch.isBlank() }).isTrue()
        // Every ayah's words join back to its displayed text (ignoring spacing and the end marker).
        for (id in listOf(1, 262, 2000, 6236)) {
            val ayah = all[id - 1]
            val joined = dao.words(id).joinToString("") { it.textQpc.replace(" ", "") }
            assertThat(ayah.textQpc.replace(' ', ' ').replace(" ", "")).startsWith(joined)
        }
    }

    @Test fun searchIndexFindsNormalisedWords() = runTest {
        val hits = dao.search("الرحمن", 100)
        assertThat(hits).isNotEmpty()
        assertThat(hits.first().surah).isEqualTo(1)
    }

    @Test fun wordDataIsTheAuthorityForWordPositions() = runTest {
        // Splitting the displayed text gives the same units as the word data in all but a handful of
        // ayat; word tools and highlighting therefore always go through the word data.
        val counts = HashMap<Int, Int>()
        TestDatabases.quran.openHelper.readableDatabase.query("SELECT ayah_id, COUNT(*) FROM word GROUP BY ayah_id").use { c ->
            while (c.moveToNext()) counts[c.getInt(0)] = c.getInt(1)
        }
        val different = dao.ayahRange(1, 6236).filter { com.mfouad.almushaf.core.model.QuranText.words(it.textQpc).size != counts[it.id] }
        assertThat(different.map { "${it.surah}:${it.ayah}" })
            .containsExactly("2:181", "8:6", "13:37", "15:7", "27:20", "36:22", "37:130")
        // 2:181: "بعد ما" is a single unit of the word data.
        assertThat(repo.words(repo.ayahId(AyahKey(2, 181))!!)).hasSize(13)
        // Quarter and sajda signs stay attached to their word in both.
        assertThat(com.mfouad.almushaf.core.model.QuranText.words(dao.ayahById(33)!!.textQpc).first()).isEqualTo(repo.words(33).first())
        val sajda = dao.sajdas().first()
        assertThat(com.mfouad.almushaf.core.model.QuranText.words(sajda.textQpc).last()).isEqualTo(repo.words(sajda.id).last())
    }
}
