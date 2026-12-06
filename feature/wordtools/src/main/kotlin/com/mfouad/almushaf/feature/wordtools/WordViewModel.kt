package com.mfouad.almushaf.feature.wordtools

import android.graphics.Typeface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.RootOccurrence
import com.mfouad.almushaf.core.data.Topic
import com.mfouad.almushaf.core.data.TopicRepository
import com.mfouad.almushaf.core.data.TopicSegment
import com.mfouad.almushaf.core.data.WordInfo
import com.mfouad.almushaf.core.data.WordRepository
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WordUiState(
    val loading: Boolean = true,
    val ayahId: Int = 0,
    val key: AyahKey? = null,
    val juz: Int = 0,
    /** The chosen word is being said aloud (or its recording is being fetched). */
    val speaking: Boolean = false,
    /** The recording could not be played: shown once, then cleared. */
    val speakFailed: Boolean = false,
    /** The complete ayah, word by word (index 0 = position 1), and its ayah-number marker. */
    val words: List<String> = emptyList(),
    /** The meaning shown under each word, in the same order as [words]. */
    val meanings: List<String> = emptyList(),
    /** Arabic explanations of the ayah's difficult words and phrases. */
    val glosses: List<com.mfouad.almushaf.core.data.WordGloss> = emptyList(),
    val marker: String = "",
    /** 1-based position of the highlighted word. */
    val selected: Int = 0,
    /** Details of the highlighted word; null while they load or when there are none. */
    val word: WordInfo? = null,
    val occurrences: List<RootOccurrence> = emptyList(),
    val surahs: List<Surah> = emptyList(),
    /** Thematic classification of the ayah; empty (and the section hidden) when no dataset is installed. */
    val topics: List<Topic> = emptyList(),
    /** Ayat of the topic the reader opened, or null. */
    val topicAyat: TopicAyat? = null,
)

data class TopicAyat(val topic: Topic, val segments: List<TopicSegment>)

/**
 * State of the word sheet: one ayah shown whole, one of its words highlighted, and what is
 * known about that word. Selecting another word keeps the ayah and swaps the details.
 */
@HiltViewModel
class WordViewModel @Inject constructor(
    private val words: WordRepository,
    private val quran: QuranRepository,
    private val topics: TopicRepository,
    typefaces: MushafTypefaces,
    private val pronouncer: WordPronouncer,
) : ViewModel() {

    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _state = MutableStateFlow(WordUiState())
    val state: StateFlow<WordUiState> = _state.asStateFlow()

    private var detailsJob: Job? = null

    /** Opens the sheet on an ayah with the word at [position] highlighted. */
    fun show(ayahId: Int, position: Int) {
        if (_state.value.ayahId == ayahId && _state.value.selected == position) return
        viewModelScope.launch { load(ayahId, position) }
    }

    internal suspend fun load(ayahId: Int, position: Int) {
        if (_state.value.ayahId != ayahId) {
            val ayah = quran.ayahById(ayahId)
            val ayahWords = quran.words(ayahId)
            val key = ayah?.key
            _state.value = WordUiState(
                loading = true,
                ayahId = ayahId,
                key = key,
                juz = ayah?.juz ?: 0,
                words = ayahWords,
                meanings = quran.wordMeanings(ayahId),
                glosses = quran.glosses(ayahId),
                marker = ayah?.text?.let { com.mfouad.almushaf.core.model.QuranText.displayWords(it).lastOrNull() }.orEmpty(),
                surahs = quran.surahs(),
                topics = if (topics.available && key != null) topics.topicsOf(key) else emptyList(),
            )
        }
        selectNow(position)
    }

    /** Moves the highlight to another word of the same ayah. */
    fun select(position: Int) {
        stopSpeaking()
        detailsJob?.cancel()
        detailsJob = viewModelScope.launch { selectNow(position) }
    }

    internal suspend fun selectNow(position: Int) {
        val s = _state.value
        if (position !in 1..s.words.size) {
            _state.update { it.copy(loading = false) }
            return
        }
        _state.update { it.copy(selected = position, loading = true) }
        val word = words.word(s.ayahId, position)
        val occurrences = word?.root?.let { words.occurrences(it, OCCURRENCE_LIMIT) }.orEmpty()
        // Ignore the answer if the reader has already tapped another word.
        _state.update { if (it.ayahId == s.ayahId && it.selected == position) it.copy(loading = false, word = word, occurrences = occurrences) else it }
    }

    /** Says the chosen word aloud; a second press while it is being said stops it. */
    fun speak() {
        val s = _state.value
        val key = s.key ?: return
        if (s.speaking) return stopSpeaking()
        if (s.selected !in 1..s.words.size) return
        _state.update { it.copy(speaking = true, speakFailed = false) }
        pronouncer.say(key, s.selected) { ok -> _state.update { it.copy(speaking = false, speakFailed = !ok) } }
    }

    fun stopSpeaking() {
        pronouncer.stop()
        _state.update { it.copy(speaking = false) }
    }

    fun speakFailureShown() = _state.update { it.copy(speakFailed = false) }

    override fun onCleared() = pronouncer.stop()

    fun openTopic(topic: Topic) {
        viewModelScope.launch { _state.update { it.copy(topicAyat = TopicAyat(topic, topics.segments(topic.id))) } }
    }

    fun closeTopic() = _state.update { it.copy(topicAyat = null) }

    companion object {
        const val OCCURRENCE_LIMIT = 150
    }
}
