package com.mfouad.almushaf.core.model

/**
 * Folds Arabic text to a search key: no diacritics, no Quranic annotation marks,
 * unified alif / hamza / ta marbuta / alif maqsura forms.
 *
 * Used both when building the search index (pipeline mirrors these rules) and on user queries.
 */
object ArabicNormalizer {

    fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val c = ch.code
            when {
                // Tashkeel, Quranic annotation signs, superscript alef, tatweel.
                c in 0x0610..0x061A || c in 0x064B..0x065F || c == 0x0670 ||
                    c in 0x06D6..0x06ED || c == 0x0640 || c in 0x08D3..0x08FF -> Unit
                // Zero-width and directional marks.
                c == 0x200B || c == 0x200C || c == 0x200D || c == 0x200E || c == 0x200F || c == 0xFEFF -> Unit
                // Alif forms: madda, hamza above/below, wasla.
                c == 0x0622 || c == 0x0623 || c == 0x0625 || c == 0x0671 -> sb.append('ا')
                // Hamza carriers.
                c == 0x0624 -> sb.append('و')
                c == 0x0626 -> sb.append('ي')
                // Ta marbuta -> ha.
                c == 0x0629 -> sb.append('ه')
                // Alif maqsura and Farsi yeh -> yeh.
                c == 0x0649 || c == 0x06CC -> sb.append('ي')
                // Farsi kaf.
                c == 0x06A9 -> sb.append('ك')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().trim().replace(WHITESPACE, " ")
    }

    private val WHITESPACE = Regex("\\s+")
}

/** Turns what a user typed into a full-text query, and finds which displayed words to highlight. */
object SearchQuery {

    /** Normalised search terms; empty when the input has nothing searchable. */
    fun terms(input: String): List<String> =
        ArabicNormalizer.normalize(input)
            .map { if (it.isLetterOrDigit() || it == ' ') it else ' ' }
            .joinToString("")
            .split(' ')
            .filter { it.isNotEmpty() }

    /**
     * FTS MATCH expression: every term must occur, each as a prefix ("رحم" finds "رحمة");
     * with [exactPhrase] the terms must occur as written, side by side.
     */
    fun match(input: String, exactPhrase: Boolean = false): String? {
        val terms = terms(input)
        if (terms.isEmpty()) return null
        return if (exactPhrase) "\"${terms.joinToString(" ")}\"" else terms.joinToString(" ") { "$it*" }
    }

    /**
     * The ayah a query points at, or null when it is not a reference. Three ways of writing one:
     * two numbers ("2:255"), a surah's name and a number ("البقرة 255", "سورة الكهف آية 10",
     * "Yusuf 4"), or a number alone when the search is limited to one surah ([withinSurah]).
     * Digits must already be Western. An ayah the surah does not have is not a reference.
     */
    fun reference(input: String, surahs: List<Surah>, withinSurah: Int = 0): AyahKey? {
        fun valid(surah: Int, ayah: Int): AyahKey? =
            surahs.getOrNull(surah - 1)?.takeIf { ayah in 1..it.ayahCount }?.let { AyahKey(surah, ayah) }

        val text = input.trim()
        AyahKey.parse(text)?.let { return valid(it.surah, it.ayah) }
        val words = terms(text).filterNot { it in REFERENCE_WORDS }
        val numbers = words.mapNotNull { it.toIntOrNull() }
        if (numbers.size != 1) return null
        val name = words.filter { it.toIntOrNull() == null }.joinToString("")
        if (name.isEmpty()) return if (withinSurah > 0) valid(withinSurah, numbers[0]) else null

        fun bare(s: String) = s.removePrefix("ال")
        fun arabic(s: Surah) = ArabicNormalizer.normalize(s.nameArabic).replace(" ", "")
        // "Al-Baqarah" is found by "baqarah", "al baqarah" and "albaqarah".
        fun latin(s: Surah) = s.nameLatin.lowercase().filter { it.isLetter() }
        fun latinBare(s: Surah) = s.nameLatin.lowercase().substringAfter('-').filter { it.isLetter() }
        val surah = surahs.firstOrNull { arabic(it) == name || latin(it) == name }
            ?: surahs.firstOrNull { bare(arabic(it)) == bare(name) || latinBare(it) == name }
            // A part of a name counts only when it leaves no doubt which surah is meant.
            ?: surahs.filter { name.length >= 3 && (arabic(it).contains(name) || latin(it).contains(name)) }.singleOrNull()
            ?: return null
        return valid(surah.number, numbers[0])
    }

    /** Words people put around a reference; they carry no meaning of their own here. */
    private val REFERENCE_WORDS = setOf("سوره", "ايه", "الايه", "رقم", "surah", "sura", "ayah", "aya", "verse")

    /**
     * Consonant skeleton used only to decide which words to highlight. The Uthmani spelling
     * shown on screen differs from the everyday spelling people type (الصلوة / الصلاة), so
     * long vowels and hamza seats are dropped before comparing.
     */
    fun skeleton(word: String): String =
        ArabicNormalizer.normalize(word).filterNot { it == 'ا' || it == 'و' || it == 'ي' || it == 'ء' || it == ' ' }

    /** Indices of the words of [displayWords] that a query term matches. */
    fun matchingWords(displayWords: List<String>, terms: List<String>): Set<Int> {
        if (terms.isEmpty()) return emptySet()
        val keys = terms.map(::skeleton).filter { it.isNotEmpty() }
        val result = HashSet<Int>()
        displayWords.forEachIndexed { i, word ->
            val s = skeleton(word)
            if (s.isNotEmpty() && keys.any { s.startsWith(it) || (it.length >= 3 && s.contains(it)) }) result += i
        }
        return result
    }
}
