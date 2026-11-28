package com.mfouad.almushaf.core.model

/** Helpers for the displayed (KFGQPC-encoded) ayah text. They split text; they never change it. */
object QuranText {
    private const val RUB_EL_HIZB = '۞'
    private const val SAJDA = '۩'

    /**
     * Splits an ayah into its written words followed by the ayah-number marker. The quarter sign
     * stays with the word after it and the sajda sign with the word before it.
     *
     * For display only (previews, the basmala). To address a word by position use the word
     * data: in seven ayat its units differ from the written words (e.g. "بعد ما" is one unit).
     */
    fun displayWords(ayahText: String): List<String> {
        val tokens = ayahText.replace(' ', ' ').split(' ').filter { it.isNotEmpty() }
        val out = ArrayList<String>(tokens.size)
        var pendingPrefix: String? = null
        for (token in tokens) {
            when {
                token.length == 1 && token[0] == RUB_EL_HIZB -> pendingPrefix = token
                token.length == 1 && token[0] == SAJDA && out.isNotEmpty() -> out[out.lastIndex] = out.last() + " " + token
                pendingPrefix != null -> {
                    out += "$pendingPrefix $token"
                    pendingPrefix = null
                }
                else -> out += token
            }
        }
        return out
    }

    /** The ayah's words without the trailing ayah-number marker. */
    fun words(ayahText: String): List<String> = displayWords(ayahText).dropLast(1)

    /** The ayah text without its trailing ayah-number marker. */
    fun withoutMarker(ayahText: String): String = words(ayahText).joinToString(" ")
}
