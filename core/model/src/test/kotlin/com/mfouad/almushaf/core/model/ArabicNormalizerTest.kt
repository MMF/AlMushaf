package com.mfouad.almushaf.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ArabicNormalizerTest {
    @Test fun stripsDiacritics() {
        assertThat(ArabicNormalizer.normalize("ٱلْحَمْدُ لِلَّهِ")).isEqualTo("الحمد لله")
    }

    @Test fun unifiesAlifAndHamzaForms() {
        assertThat(ArabicNormalizer.normalize("أإآٱ")).isEqualTo("اااا")
        assertThat(ArabicNormalizer.normalize("مؤمن")).isEqualTo("مومن")
        assertThat(ArabicNormalizer.normalize("شئ")).isEqualTo("شي")
    }

    @Test fun unifiesTaMarbutaAndAlifMaqsura() {
        assertThat(ArabicNormalizer.normalize("رحمة")).isEqualTo("رحمه")
        assertThat(ArabicNormalizer.normalize("هدى")).isEqualTo("هدي")
    }

    @Test fun removesTatweelAndCollapsesSpaces() {
        assertThat(ArabicNormalizer.normalize("  الـرحمن   الرحيم ")).isEqualTo("الرحمن الرحيم")
    }

    @Test fun ayahKeyParsing() {
        assertThat(AyahKey.parse("2:255")).isEqualTo(AyahKey(2, 255))
        assertThat(AyahKey.parse("2 255")).isEqualTo(AyahKey(2, 255))
        assertThat(AyahKey.parse("abc")).isNull()
    }
}

class SearchQueryTest {
    @Test fun buildsPrefixQueryFromNormalisedTerms() {
        assertThat(SearchQuery.match("الرَّحْمَٰنِ الرحيم")).isEqualTo("الرحمن* الرحيم*")
        assertThat(SearchQuery.match("إله")).isEqualTo("اله*")
    }

    @Test fun exactPhraseKeepsTermsTogether() {
        assertThat(SearchQuery.match("رب العالمين", exactPhrase = true)).isEqualTo("\"رب العالمين\"")
    }

    @Test fun stripsQuerySyntaxAndRejectsEmptyInput() {
        assertThat(SearchQuery.match("\"موسى* -(")).isEqualTo("موسي*")
        assertThat(SearchQuery.match("  \" * ")).isNull()
    }

    @Test fun findsAnAyahByNumbersBySurahNameOrWithinAChosenSurah() {
        fun surah(n: Int, ar: String, latin: String, ayat: Int) =
            Surah(n, ar, latin, latin, RevelationPlace.MAKKAH, n, ayat, hasBasmala = n != 1, firstAyahId = 1)
        val surahs = listOf(
            surah(1, "الفاتحة", "Al-Fatihah", 7), surah(2, "البقرة", "Al-Baqarah", 286),
            surah(3, "آل عمران", "Ali 'Imran", 200), surah(4, "النساء", "An-Nisa", 176),
        )
        fun ref(q: String, within: Int = 0) = SearchQuery.reference(q, surahs, within)
        assertThat(ref("2:255")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("2:999")).isNull()
        // A surah's name and an ayah number, however it is phrased.
        assertThat(ref("البقرة 255")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("بقرة 255")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("سورة البقرة آية 255")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("255 البقرة")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("آل عمران 7")).isEqualTo(AyahKey(3, 7))
        assertThat(ref("baqarah 255")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("Al-Baqarah 255")).isEqualTo(AyahKey(2, 255))
        assertThat(ref("surah an-nisa verse 3")).isEqualTo(AyahKey(4, 3))
        // Not an ayah of that surah, not a surah, or not a reference at all.
        assertThat(ref("الفاتحة 8")).isNull()
        assertThat(ref("الكهف 10")).isNull()
        assertThat(ref("البقرة")).isNull()
        assertThat(ref("البقرة 2 255")).isNull()
        // A number alone means an ayah only when the search is limited to one surah.
        assertThat(ref("255")).isNull()
        assertThat(ref("255", within = 2)).isEqualTo(AyahKey(2, 255))
        assertThat(ref("300", within = 2)).isNull()
    }

    @Test fun highlightsUthmaniSpellingForEverydayQuery() {
        // The page shows الصلوة / العلمين where people type الصلاة / العالمين.
        val words = listOf("وَأَقِيمُواْ", "ٱلصَّلَوٰةَ", "رَبِّ", "ٱلۡعَٰلَمِينَ")
        assertThat(SearchQuery.matchingWords(words, SearchQuery.terms("الصلاة"))).containsExactly(1)
        assertThat(SearchQuery.matchingWords(words, SearchQuery.terms("رب العالمين"))).containsExactly(2, 3)
        assertThat(SearchQuery.matchingWords(words, emptyList())).isEmpty()
    }
}

class TextCleanerTest {
    @Test fun removesFootnoteMarkersAndTags() {
        val html = "In the name of Allāh,<sup foot_note=195932>1</sup> the Entirely Merciful.<sup foot_note=1>2</sup>"
        assertThat(TextCleaner.clean(html)).isEqualTo("In the name of Allāh, the Entirely Merciful.")
    }

    @Test fun keepsParagraphsAndInlineText() {
        val html = "<p>أبتدئ قراءة القرآن <span class=\"green\">(اللهِ)</span> علم على الرب</p><p>الفقرة الثانية</p>"
        assertThat(TextCleaner.clean(html)).isEqualTo("أبتدئ قراءة القرآن (اللهِ) علم على الرب\nالفقرة الثانية")
    }

    @Test fun decodesEntitiesAndCollapsesSpace() {
        assertThat(TextCleaner.clean("a&nbsp;&amp;&nbsp;b &quot;c&quot;<br/>d &#1575; &#x627;")).isEqualTo("a & b \"c\"\nd ا ا")
        assertThat(TextCleaner.clean("<h2>Title</h2>\n\n\n<div>one</div><div>two</div>")).isEqualTo("Title\n\none\ntwo")
    }
}
