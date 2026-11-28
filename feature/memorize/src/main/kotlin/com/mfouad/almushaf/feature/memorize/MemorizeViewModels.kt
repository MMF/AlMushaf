package com.mfouad.almushaf.feature.memorize

import android.graphics.Typeface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.data.MemoCard
import com.mfouad.almushaf.core.data.MemorisationOverview
import com.mfouad.almushaf.core.data.MemorisationRepository
import com.mfouad.almushaf.core.data.QuizQuestion
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.model.Ayah
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.Recall
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object MemorizeRoute

@Serializable
data object ReviewRoute

@Serializable
data object QuizRoute

@HiltViewModel
class MemorizeViewModel @Inject constructor(
    private val repository: MemorisationRepository,
    private val quran: QuranRepository,
) : ViewModel() {

    val overview: StateFlow<MemorisationOverview?> =
        repository.overview.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    init {
        viewModelScope.launch { _surahs.value = quran.surahs() }
    }

    fun addSurah(surah: Int) = viewModelScope.launch { repository.addSurah(surah) }
    fun removeSurah(surah: Int) = viewModelScope.launch { repository.removeSurah(surah) }
}

data class ReviewUiState(
    val loading: Boolean = true,
    val queue: List<MemoCard> = emptyList(),
    val index: Int = 0,
    val ayat: List<Ayah> = emptyList(),
    val surah: Surah? = null,
    val revealed: Boolean = false,
    val reviewed: Int = 0,
) {
    val current: MemoCard? get() = queue.getOrNull(index)
    val finished: Boolean get() = !loading && current == null
}

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val repository: MemorisationRepository,
    private val quran: QuranRepository,
    private val engine: PlaybackEngine,
    typefaces: MushafTypefaces,
) : ViewModel() {

    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _state = MutableStateFlow(ReviewUiState())
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = ReviewUiState(loading = false, queue = repository.due())
            loadCurrent()
        }
    }

    private suspend fun loadCurrent() {
        val card = _state.value.current ?: return
        val ayat = repository.ayat(card)
        val surah = quran.surah(card.surah)
        _state.update { it.copy(ayat = ayat, surah = surah, revealed = false) }
    }

    fun reveal() = _state.update { it.copy(revealed = true) }

    fun grade(recall: Recall) {
        val card = _state.value.current ?: return
        viewModelScope.launch {
            repository.review(card.id, recall)
            _state.update { it.copy(index = it.index + 1, reviewed = it.reviewed + 1, ayat = emptyList(), revealed = false) }
            loadCurrent()
        }
    }

    /** Plays the passage once, to check oneself by ear. */
    fun listen() {
        val card = _state.value.current ?: return
        engine.play(
            AyahKey(card.surah, card.fromAyah),
            repeat = RepeatSettings(rangeStart = AyahKey(card.surah, card.fromAyah), rangeEnd = AyahKey(card.surah, card.toAyah)),
        )
    }

    override fun onCleared() {
        engine.pause()
    }
}

data class QuizUiState(
    val loading: Boolean = true,
    val questions: List<QuizQuestion> = emptyList(),
    val index: Int = 0,
    val revealed: Boolean = false,
    /** For ordering questions: indices of the ayat picked so far, in the order picked. */
    val picked: List<Int> = emptyList(),
    val correct: Int = 0,
    val surahs: List<Surah> = emptyList(),
) {
    val current: QuizQuestion? get() = questions.getOrNull(index)
    val finished: Boolean get() = !loading && current == null
}

@HiltViewModel
class QuizViewModel @Inject constructor(
    private val repository: MemorisationRepository,
    private val quran: QuranRepository,
    typefaces: MushafTypefaces,
) : ViewModel() {

    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init {
        restart()
    }

    fun restart() {
        viewModelScope.launch {
            _state.value = QuizUiState(loading = false, questions = repository.quiz(), surahs = quran.surahs())
        }
    }

    fun reveal() = _state.update { it.copy(revealed = true) }

    /** Self-marked questions: the reader says whether they recalled it. */
    fun answer(knewIt: Boolean) = _state.update {
        it.copy(index = it.index + 1, revealed = false, picked = emptyList(), correct = it.correct + if (knewIt) 1 else 0)
    }

    /** Ordering question: pick the ayah that comes next. */
    fun pick(ayahIndex: Int) {
        val s = _state.value
        val q = s.current as? QuizQuestion.OrderAyat ?: return
        if (ayahIndex in s.picked || s.revealed) return
        val picked = s.picked + ayahIndex
        _state.update { it.copy(picked = picked, revealed = picked.size == q.ayat.size) }
    }

    fun resetPicks() = _state.update { it.copy(picked = emptyList(), revealed = false) }

    /** Ordering question is marked by the app: right only when the picks are 0, 1, 2, ... */
    fun continueAfterOrdering() {
        val s = _state.value
        val q = s.current as? QuizQuestion.OrderAyat ?: return
        answer(s.picked == q.ayat.indices.toList())
    }
}
