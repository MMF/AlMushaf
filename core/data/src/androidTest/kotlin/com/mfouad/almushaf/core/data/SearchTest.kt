package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.UserDatabase
import com.mfouad.almushaf.core.model.AyahKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchTest {
    private lateinit var db: UserDatabase
    private lateinit var search: SearchRepository

    @Before fun setUp() {
        db = TestDatabases.inMemoryUserDb()
        search = SearchRepository(TestDatabases.quran.quranDao(), db.searchHistoryDao(), TestDatabases.quranRepository, Dispatchers.IO)
    }

    @After fun tearDown() = db.close()

    @Test fun findsAWordTypedWithoutDiacritics() = runTest {
        val r = search.search("الرحمن")
        assertThat(r.total).isAtLeast(45)
        assertThat(r.hits.first().key).isEqualTo(AyahKey(1, 1))
        assertThat(r.hits.first().matched).isNotEmpty()
    }

    @Test fun diacriticsAndHamzaFormsInTheQueryDoNotMatter() = runTest {
        val plain = search.search("الرحمن الرحيم").total
        assertThat(search.search("ٱلرَّحْمَٰنِ ٱلرَّحِيمِ").total).isEqualTo(plain)
        assertThat(search.search("إله").total).isEqualTo(search.search("اله").total)
        assertThat(search.search("رحمة").total).isEqualTo(search.search("رحمه").total)
    }

    @Test fun everydaySpellingFindsUthmaniSpellingAndHighlightsIt() = runTest {
        // Written الصلوة in the mushaf.
        val r = search.search("الصلاة")
        assertThat(r.total).isAtLeast(50)
        val hit = r.hits.first { it.key == AyahKey(2, 3) }
        assertThat(hit.matched).isNotEmpty()
    }

    @Test fun findsWordsWithAttachedParticles() = runTest {
        // "بالرحمن" and "للرحمن" contain the word but do not start with it.
        val keys = search.search("رحمن").hits.map { it.key }
        assertThat(keys).contains(AyahKey(21, 36))
        assertThat(keys).contains(AyahKey(19, 26))
        assertThat(search.search("رحمن").total).isAtLeast(search.search("الرحمن").total)
    }

    @Test fun exactPhraseIsStricterThanAllWords() = runTest {
        val all = search.search("الله الصمد")
        val phrase = search.search("الله الصمد", SearchFilter(exactPhrase = true))
        assertThat(phrase.total).isAtMost(all.total)
        assertThat(phrase.hits.map { it.key }).contains(AyahKey(112, 2))
    }

    @Test fun filtersBySurahAndJuz() = runTest {
        // "لله" occurs in "الله" (1:1) and in "لله" (1:2).
        val inFatihah = search.search("لله", SearchFilter(surah = 1))
        assertThat(inFatihah.hits.map { it.key }).containsExactly(AyahKey(1, 1), AyahKey(1, 2)).inOrder()
        val juz30 = search.search("الله", SearchFilter(juz = 30))
        assertThat(juz30.hits.all { it.key.surah >= 78 }).isTrue()
        assertThat(juz30.total).isLessThan(search.search("الله").total)
    }

    @Test fun largeResultSetsAreCappedButCounted() = runTest {
        val r = search.search("الله")
        assertThat(r.hits).hasSize(SearchRepository.LIMIT)
        assertThat(r.total).isGreaterThan(1500)
    }

    @Test fun recognisesReferencesAndSurahNames() = runTest {
        assertThat(search.search("2:255").reference).isEqualTo(AyahKey(2, 255))
        assertThat(search.search("٢:٢٥٥").reference).isEqualTo(AyahKey(2, 255))
        assertThat(search.search("2:999").reference).isNull()
        // By surah name and ayah number, and by number alone inside a chosen surah.
        assertThat(search.search("البقرة ٢٥٥").reference).isEqualTo(AyahKey(2, 255))
        assertThat(search.search("الكهف 10").reference).isEqualTo(AyahKey(18, 10))
        assertThat(search.search("yusuf 4").reference).isEqualTo(AyahKey(12, 4))
        assertThat(search.search("255", SearchFilter(surah = 2)).reference).isEqualTo(AyahKey(2, 255))
        assertThat(search.search("255").reference).isNull()
        assertThat(search.search("البقرة").surahs.map { it.number }).contains(2)
        assertThat(search.search("yusuf").surahs.map { it.number }).contains(12)
    }

    @Test fun nonsenseAndSyntaxCharactersAreHarmless() = runTest {
        assertThat(search.search("\"*-()").total).isEqualTo(0)
        assertThat(search.search("zzzzqqq").total).isEqualTo(0)
    }

    @Test fun remembersRecentQueriesWithoutDuplicates() = runTest {
        search.remember("الصبر")
        search.remember("الشكر")
        search.remember("الصبر")
        search.remember("a")
        assertThat(search.recentQueries.first()).containsExactly("الصبر", "الشكر").inOrder()
        search.forget("الشكر")
        assertThat(search.recentQueries.first()).containsExactly("الصبر")
        search.clearHistory()
        assertThat(search.recentQueries.first()).isEmpty()
    }

    @Test fun rootSearchFindsEveryDerivedWord() = runTest {
        val r = search.searchMorphology("رحم", SearchMode.ROOT)
        val keys = r.hits.map { it.key }
        // الرحمن الرحيم (1:1), رحمة (2:157), ارحمنا (2:286) all come from the root.
        assertThat(keys).containsAtLeast(AyahKey(1, 1), AyahKey(2, 157), AyahKey(2, 286))
        assertThat(r.total).isAtLeast(200)
        assertThat(r.hits.first().matched).containsExactly(2, 3)
        // A root with a hamza can be typed without it.
        assertThat(search.searchMorphology("امن", SearchMode.ROOT).total).isEqualTo(search.searchMorphology("أمن", SearchMode.ROOT).total)
        assertThat(search.searchMorphology("أمن", SearchMode.ROOT).total).isAtLeast(500)
        assertThat(search.searchMorphology("ققق", SearchMode.ROOT).total).isEqualTo(0)
    }

    @Test fun lemmaSearchIsNarrowerThanRootSearch() = runTest {
        val lemma = search.searchMorphology("رحمة", SearchMode.LEMMA)
        val root = search.searchMorphology("رحم", SearchMode.ROOT)
        assertThat(lemma.total).isGreaterThan(50)
        assertThat(lemma.total).isLessThan(root.total)
        assertThat(lemma.hits.map { it.key }).contains(AyahKey(2, 157))
    }
}
