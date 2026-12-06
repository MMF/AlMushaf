package com.mfouad.almushaf.feature.tafsir

import android.graphics.Typeface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.LibraryRepository
import com.mfouad.almushaf.core.data.PackStatus
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.TextKind
import com.mfouad.almushaf.core.data.TextPack
import com.mfouad.almushaf.core.data.TextResult
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Text of one pack for the ayah on show; null [result] while loading. */
data class PaneState(val pack: TextPack, val result: TextResult? = null)

data class TafsirUiState(
    val key: AyahKey? = null,
    val surah: Surah? = null,
    val ayahText: String = "",
    val juz: Int = 0,
    val primary: PaneState? = null,
    /** Second work shown alongside, when comparing. */
    val secondary: PaneState? = null,
    val fontScale: Float = 1f,
)

@HiltViewModel
class TafsirViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val quran: QuranRepository,
    private val preferences: UserPreferencesStore,
    typefaces: MushafTypefaces,
) : ViewModel() {

    val quranTypeface: Typeface = typefaces.unicodeHafs
    val packs: List<TextPack> = library.catalogue

    private val _state = MutableStateFlow(TafsirUiState())
    val state: StateFlow<TafsirUiState> = _state.asStateFlow()

    private var primaryJob: Job? = null
    private var secondaryJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.preferences.map { it.secondaryFontScale }.collect { scale -> _state.update { it.copy(fontScale = scale) } }
        }
    }

    /** Shows [key]; keeps the works already chosen. */
    fun show(key: AyahKey) {
        if (_state.value.key == key) return
        viewModelScope.launch {
            val surah = quran.surah(key.surah)
            val ayah = quran.ayah(key)
            val text = ayah?.text.orEmpty()
            val current = _state.value
            val primaryPack = current.primary?.pack ?: library.pack(preferences.preferences.first().tafsirId) ?: packs.first()
            _state.update {
                it.copy(
                    key = key, surah = surah, ayahText = text, juz = ayah?.juz ?: 0,
                    primary = PaneState(primaryPack),
                    secondary = it.secondary?.let { s -> PaneState(s.pack) },
                )
            }
            loadPrimary()
            loadSecondary()
        }
    }

    fun next() = step(+1)
    fun previous() = step(-1)

    private fun step(delta: Int) {
        val key = _state.value.key ?: return
        viewModelScope.launch {
            val id = quran.ayahId(key) ?: return@launch
            quran.keyOf(id + delta)?.let(::show)
        }
    }

    fun selectPrimary(pack: TextPack) {
        _state.update { it.copy(primary = PaneState(pack)) }
        viewModelScope.launch {
            // Remember the choice as the default for its kind.
            if (pack.kind == TextKind.TAFSIR) preferences.setTafsir(pack.id) else preferences.setTranslation(pack.id)
        }
        loadPrimary()
    }

    /** Null stops comparing. */
    fun selectSecondary(pack: TextPack?) {
        _state.update { it.copy(secondary = pack?.let(::PaneState)) }
        loadSecondary()
    }

    fun retry() {
        loadPrimary()
        loadSecondary()
    }

    fun setFontScale(scale: Float) = viewModelScope.launch { preferences.setSecondaryFontScale(scale) }

    private fun loadPrimary() {
        primaryJob?.cancel()
        val key = _state.value.key ?: return
        val pack = _state.value.primary?.pack ?: return
        primaryJob = viewModelScope.launch {
            val result = library.text(pack.id, key)
            _state.update { if (it.key == key && it.primary?.pack == pack) it.copy(primary = PaneState(pack, result)) else it }
        }
    }

    private fun loadSecondary() {
        secondaryJob?.cancel()
        val key = _state.value.key ?: return
        val pack = _state.value.secondary?.pack ?: return
        secondaryJob = viewModelScope.launch {
            val result = library.text(pack.id, key)
            _state.update { if (it.key == key && it.secondary?.pack == pack) it.copy(secondary = PaneState(pack, result)) else it }
        }
    }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val preferences: UserPreferencesStore,
) : ViewModel() {

    val status: StateFlow<List<PackStatus>> =
        library.status().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun download(packId: String) = viewModelScope.launch {
        library.download(packId, preferences.preferences.first().downloadOverWifiOnly)
    }

    fun cancel(packId: String) = library.cancelDownload(packId)
    fun delete(packId: String) = viewModelScope.launch { library.delete(packId) }
}
