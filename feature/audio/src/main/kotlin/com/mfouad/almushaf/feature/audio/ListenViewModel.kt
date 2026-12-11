package com.mfouad.almushaf.feature.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mfouad.almushaf.core.audio.PlaylistPlayer
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.audio.ReciterRepository
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.PlanSegment
import com.mfouad.almushaf.core.model.Surah
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListenState(
    val surahs: List<Surah> = emptyList(),
    val reciters: List<Reciter> = emptyList(),
    val reciter: Reciter? = null,
    val from: AyahKey = AyahKey(1, 1),
    val to: AyahKey = AyahKey(1, 7),
    val ayahRepeats: Int = 1,
    val passageRepeats: Int = 1,
) {
    val ready: Boolean get() = surahs.isNotEmpty() && reciter != null && from <= to
    fun surah(number: Int): Surah? = surahs.getOrNull(number - 1)

    /** Ayat in the passage, both ends included. */
    val ayahCount: Int
        get() {
            val first = surah(from.surah) ?: return 0
            val last = surah(to.surah) ?: return 0
            return (last.firstAyahId + to.ayah) - (first.firstAyahId + from.ayah) + 1
        }
}

@HiltViewModel
class ListenViewModel @Inject constructor(
    savedStateHandle: androidx.lifecycle.SavedStateHandle,
    private val quran: QuranRepository,
    private val reciterRepository: ReciterRepository,
    private val preferences: UserPreferencesStore,
    private val playlist: PlaylistPlayer,
) : ViewModel() {
    private val _state = MutableStateFlow(ListenState())
    val state: StateFlow<ListenState> = _state.asStateFlow()

    private val route = savedStateHandle.toRoute<ListenRoute>()

    init {
        viewModelScope.launch {
            val surahs = quran.surahs()
            val reciters = reciterRepository.reciters()
            val prefs = preferences.preferences.first()
            // Opened from an ayah (the word sheet): that ayah alone, ready to repeat.
            val asked = surahs.getOrNull(route.surah - 1)?.takeIf { route.ayah in 1..it.ayahCount }
            // Otherwise it starts where listening last was, to the end of that surah.
            val surah = asked ?: surahs.getOrNull(prefs.lastListenedSurah - 1) ?: surahs.first()
            val ayah = if (asked != null) route.ayah else prefs.lastListenedAyah.coerceIn(1, surah.ayahCount)
            _state.value = ListenState(
                surahs = surahs,
                reciters = reciters,
                // The reciter last chosen, here or anywhere else in the app.
                reciter = reciterRepository.reciterOrDefault(prefs.reciterId),
                from = AyahKey(surah.number, ayah),
                to = AyahKey(surah.number, if (asked != null) ayah else surah.ayahCount),
            )
        }
    }

    /** A new starting surah starts at its first ayah; the end follows if it would fall before the start. */
    fun setFromSurah(number: Int) = _state.update { s ->
        val surah = s.surah(number) ?: return@update s
        val from = AyahKey(number, 1)
        s.copy(from = from, to = if (s.to.surah == s.from.surah || s.to < from) AyahKey(number, surah.ayahCount) else s.to)
    }

    fun setFromAyah(ayah: Int) = _state.update { s ->
        val surah = s.surah(s.from.surah) ?: return@update s
        val from = AyahKey(surah.number, ayah.coerceIn(1, surah.ayahCount))
        s.copy(from = from, to = if (s.to < from) from else s.to)
    }

    /** A new ending surah ends at its last ayah; the start follows if it would fall after the end. */
    fun setToSurah(number: Int) = _state.update { s ->
        val surah = s.surah(number) ?: return@update s
        val to = AyahKey(number, surah.ayahCount)
        s.copy(to = to, from = if (s.from > to) AyahKey(number, 1) else s.from)
    }

    fun setToAyah(ayah: Int) = _state.update { s ->
        val surah = s.surah(s.to.surah) ?: return@update s
        val to = AyahKey(surah.number, ayah.coerceIn(1, surah.ayahCount))
        s.copy(to = to, from = if (s.from > to) to else s.from)
    }

    fun setAyahRepeats(times: Int) = _state.update { it.copy(ayahRepeats = times.coerceAtLeast(1)) }
    fun setPassageRepeats(times: Int) = _state.update { it.copy(passageRepeats = times.coerceAtLeast(1)) }

    fun setReciter(id: Int) {
        val reciter = _state.value.reciters.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(reciter = reciter) }
        viewModelScope.launch { preferences.setReciter(id) }
    }

    fun play() {
        val s = _state.value
        val reciter = s.reciter ?: return
        if (!s.ready) return
        playlist.play(
            id = "listen",
            title = "",
            segments = listOf(PlanSegment(s.from, s.to, s.passageRepeats)),
            reciterId = reciter.id,
            ayahRepeats = s.ayahRepeats,
        )
    }
}
