package com.mfouad.almushaf.feature.reader

import com.mfouad.almushaf.core.data.QuranRepository
import javax.inject.Inject

/** The words of an ayah as displayed, for the word picker of the actions sheet. */
class SelectedWordsSource @Inject constructor(
    private val quran: QuranRepository,
) {
    suspend fun words(ayahId: Int): List<SelectedWord> {
        // Positions are 1-based, like the word data.
        return quran.words(ayahId).mapIndexed { i, word -> SelectedWord(i + 1, word) }
    }
}
