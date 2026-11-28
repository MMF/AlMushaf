package com.mfouad.almushaf.core.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.library.LibraryDatabase
import com.mfouad.almushaf.core.model.AyahKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WordToolsTest {
    private val words = WordRepository(TestDatabases.quran.quranDao(), TestDatabases.quranRepository, Dispatchers.IO)

    @Test fun wordHasMeaningRootLemmaAndSegments() = runTest {
        // 1:1 word 3: الرحمن = article + noun from the root ر ح م.
        val w = words.word(ayahId = 1, position = 3)!!
        assertThat(w.key).isEqualTo(AyahKey(1, 1))
        assertThat(w.root).isEqualTo("رحم")
        assertThat(w.lemma).isNotEmpty()
        assertThat(w.meaningEn).isNotEmpty()
        assertThat(w.transliteration).isNotEmpty()
        assertThat(w.segments).hasSize(2)
        assertThat(w.segments[0].isPrefix).isTrue()
        assertThat(w.segments[1].tag).isEqualTo("N")
        assertThat(w.segments[1].value("ROOT")).isEqualTo("رحم")
        assertThat(w.segments[1].features).contains("GEN")
        assertThat(w.rootOccurrences).isEqualTo(339)
    }

    @Test fun particlesHaveNoRoot() = runTest {
        // 2:255 word 2: لا
        val w = words.word(ayahId = 262, position = 2)!!
        assertThat(w.root).isNull()
        assertThat(w.rootOccurrences).isEqualTo(0)
        assertThat(w.segments.single().tag).isEqualTo("P")
    }

    @Test fun listsOtherOccurrencesOfARoot() = runTest {
        val all = words.occurrences("رحم", limit = 1000)
        assertThat(all).hasSize(339)
        assertThat(all.first().key).isEqualTo(AyahKey(1, 1))
        assertThat(all.map { it.ayahId }).isInOrder()
        assertThat(words.occurrences("رحم", limit = 10)).hasSize(10)
    }

    @Test fun missingWordIsNull() = runTest {
        assertThat(words.word(ayahId = 1, position = 99)).isNull()
    }
}

@RunWith(AndroidJUnit4::class)
class LibraryTest {
    private val server = MockWebServer()
    private lateinit var db: LibraryDatabase
    private lateinit var library: LibraryRepository
    private var online = true

    private fun gzip(text: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPOutputStream(out).use { it.write(text.toByteArray()) }
        return out.toByteArray()
    }

    // A commentary that explains ayat 6 and 7 together under ayah 6.
    private val tafsirFile = gzip(
        """{"tafsirs":[""" + (1..7).joinToString(",") { a ->
            val text = if (a == 7) "" else "<p>شرح الآية $a <span class='green'>(كلمة)</span></p>"
            """{"verse_key":"1:$a","text":"$text"}"""
        } + "]}",
    )
    private val translationFile = gzip(
        """{"translations":[""" + (1..7).joinToString(",") { a ->
            """{"resource_id":20,"text":"Translation of ayah $a<sup foot_note=1>1</sup> mercy"}"""
        } + "]}",
    )
    /** What the server sends for the tafsir; a test can swap it to simulate tampering. */
    private var served = tafsirFile

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(TestDatabases.context, LibraryDatabase::class.java).build()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (!online) return MockResponse().setResponseCode(503)
                val path = request.path!!
                return when {
                    path.endsWith("/tafsir-16/001.json.gz") -> MockResponse().setBody(okio.Buffer().write(served))
                    path.endsWith("/translation-20/001.json.gz") -> MockResponse().setBody(okio.Buffer().write(translationFile))
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        // Pins as the content pipeline would record them: the hash of each published file.
        val pins = LibraryPins(
            version = "test",
            baseUrl = server.url("/library/test").toString().trimEnd('/'),
            works = mapOf(
                "tafsir-16" to listOf(Checksums.sha256(tafsirFile)),
                "translation-20" to listOf(Checksums.sha256(translationFile)),
            ),
        )
        library = LibraryRepository(TestDatabases.context, db.libraryDao(), TestDatabases.quranRepository, OkHttpClient(), { pins }, Dispatchers.IO)
    }

    @After fun tearDown() {
        server.shutdown()
        db.close()
    }

    @Test fun fetchesCleansAndStoresATafsirSurah() = runTest {
        val result = library.text("tafsir-16", AyahKey(1, 2)) as TextResult.Found
        assertThat(result.text).isEqualTo("شرح الآية 2 (كلمة)")
        assertThat(result.fromAyah).isEqualTo(2)
        // The whole surah came in one request and is now stored: no more network.
        online = false
        assertThat(library.text("tafsir-16", AyahKey(1, 5))).isInstanceOf(TextResult.Found::class.java)
        assertThat(server.requestCount).isEqualTo(1)
        assertThat(library.missingSurahs("tafsir-16")).doesNotContain(1)
        assertThat(library.missingSurahs("tafsir-16")).hasSize(113)
    }

    @Test fun anAyahExplainedWithThePreviousOneShowsThatPassage() = runTest {
        val result = library.text("tafsir-16", AyahKey(1, 7)) as TextResult.Found
        assertThat(result.fromAyah).isEqualTo(6)
        assertThat(result.text).contains("شرح الآية 6")
    }

    @Test fun translationsAreAlignedByOrderAndFootnotesRemoved() = runTest {
        val result = library.text("translation-20", AyahKey(1, 3)) as TextResult.Found
        assertThat(result.text).isEqualTo("Translation of ayah 3 mercy")
        assertThat(library.storedTexts("translation-20", 1, 7)).hasSize(7)
    }

    @Test fun aFileThatDoesNotMatchItsPinnedChecksumIsRefused() = runTest {
        // One byte differs from the pinned file.
        served = gzip("""{"tafsirs":[{"verse_key":"1:1","text":"tampered"}]}""")
        assertThat(library.text("tafsir-16", AyahKey(1, 1))).isEqualTo(TextResult.Offline)
        // Nothing was stored: the surah is still missing and the text is not searchable.
        assertThat(library.missingSurahs("tafsir-16")).contains(1)
        assertThat(library.search("tampered", TextKind.TAFSIR)).isEmpty()
        // The genuine file is accepted afterwards.
        served = tafsirFile
        assertThat(library.text("tafsir-16", AyahKey(1, 1))).isInstanceOf(TextResult.Found::class.java)
    }

    @Test fun aSurahWithoutAPinnedChecksumIsNeverFetched() = runTest {
        assertThat(library.text("tafsir-16", AyahKey(2, 1))).isEqualTo(TextResult.Offline)
        assertThat(library.text("tafsir-91", AyahKey(1, 1))).isEqualTo(TextResult.Offline)
        assertThat(server.requestCount).isEqualTo(0)
    }

    @Test fun reportsOfflineWhenNothingIsStored() = runTest {
        online = false
        assertThat(library.text("tafsir-16", AyahKey(1, 1))).isEqualTo(TextResult.Offline)
        assertThat(library.text("no-such-pack", AyahKey(1, 1))).isEqualTo(TextResult.Empty)
    }

    @Test fun searchesStoredTextInBothLanguagesAndDeletes() = runTest {
        library.text("tafsir-16", AyahKey(1, 1))
        library.text("translation-20", AyahKey(1, 1))
        val arabic = library.search("شرح", TextKind.TAFSIR)
        assertThat(arabic).hasSize(6)
        assertThat(arabic.first().snippet).contains("شرح")
        val english = library.search("Mercy", TextKind.TRANSLATION)
        assertThat(english).hasSize(7)
        assertThat(library.search("mercy", TextKind.TAFSIR)).isEmpty()
        library.delete("translation-20")
        assertThat(library.search("mercy", TextKind.TRANSLATION)).isEmpty()
        assertThat(library.missingSurahs("translation-20")).hasSize(114)
    }

    @Test fun catalogueOffersTheRequestedWorks() {
        val names = library.packs(TextKind.TAFSIR).map { it.nameEn }
        for (wanted in listOf("Muyassar", "Sa'di", "Ibn Kathir", "Tabari", "Qurtubi", "Baghawi")) {
            assertThat(names.any { it.contains(wanted) }).isTrue()
        }
        assertThat(library.packs(TextKind.TRANSLATION)).isNotEmpty()
        assertThat(library.catalogue.map { it.id }).containsNoDuplicates()
    }
}
