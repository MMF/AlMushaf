package com.mfouad.almushaf.feature.wordtools

import android.graphics.Typeface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.RootOccurrence
import com.mfouad.almushaf.core.data.WordInfo
import com.mfouad.almushaf.core.data.WordRepository
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WordUiState(
    val loading: Boolean = true,
    val word: WordInfo? = null,
    val surahs: List<Surah> = emptyList(),
    val occurrences: List<RootOccurrence> = emptyList(),
)

@HiltViewModel
class WordViewModel @Inject constructor(
    private val words: WordRepository,
    private val quran: QuranRepository,
    typefaces: MushafTypefaces,
) : ViewModel() {

    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _state = MutableStateFlow(WordUiState())
    val state: StateFlow<WordUiState> = _state.asStateFlow()

    private var shown: Pair<Int, Int>? = null

    fun show(ayahId: Int, position: Int) {
        if (shown == ayahId to position) return
        shown = ayahId to position
        _state.value = WordUiState()
        viewModelScope.launch {
            val word = words.word(ayahId, position)
            val occurrences = word?.root?.let { words.occurrences(it, OCCURRENCE_LIMIT) }.orEmpty()
            _state.value = WordUiState(loading = false, word = word, surahs = quran.surahs(), occurrences = occurrences)
        }
    }

    companion object {
        const val OCCURRENCE_LIMIT = 150
    }
}
