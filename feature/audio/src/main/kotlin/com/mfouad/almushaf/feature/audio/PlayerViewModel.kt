package com.mfouad.almushaf.feature.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.audio.ReciterRepository
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.audio.cast.CastController
import com.mfouad.almushaf.core.audio.cast.CastUiState
import com.mfouad.almushaf.core.audio.cast.TvMode
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.Surah
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Backs the mini player and the player sheet wherever they appear. */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val engine: PlaybackEngine,
    private val reciterRepository: ReciterRepository,
    private val quran: QuranRepository,
    private val preferences: UserPreferencesStore,
    private val castController: CastController,
) : ViewModel() {

    /** Cast availability, connection and what the TV is showing. */
    val cast: StateFlow<CastUiState> = castController.state

    fun setTvMode(mode: TvMode) = castController.setMode(mode)
    fun setTvTranslation(show: Boolean) = castController.setShowTranslation(show)
    fun stopCasting() = castController.endSession()

    val playback: StateFlow<PlaybackState> = engine.state

    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    private val _reciters = MutableStateFlow<List<Reciter>>(emptyList())
    val reciters: StateFlow<List<Reciter>> = _reciters.asStateFlow()

    val followAudio: StateFlow<Boolean> = preferences.preferences.map { it.followAudio }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        viewModelScope.launch {
            _surahs.value = quran.surahs()
            _reciters.value = reciterRepository.reciters()
        }
    }

    fun togglePlayPause() = engine.togglePlayPause()
    fun next() = engine.nextAyah()
    fun previous() = engine.previousAyah()
    fun stop() = engine.stop()
    fun setSpeed(speed: Float) = engine.setSpeed(speed)
    fun setSleepTimer(minutes: Int?) = engine.setSleepTimer(minutes)
    fun setReciter(id: Int) = engine.setReciter(id)
    fun setRepeat(repeat: RepeatSettings) = engine.setRepeat(repeat)
    fun setFollowAudio(on: Boolean) = viewModelScope.launch { preferences.setFollowAudio(on) }
}
