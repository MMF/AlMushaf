package com.mfouad.almushaf.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.AudioDownloadRepository
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.audio.ReciterRepository
import com.mfouad.almushaf.core.audio.ReciterSampler
import com.mfouad.almushaf.core.data.LibraryRepository
import com.mfouad.almushaf.core.data.MushafDownloader
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.PageFontStore
import com.mfouad.almushaf.core.data.TextKind
import com.mfouad.almushaf.core.data.TextPack
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.model.UserPreferences
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.mushaf.PageFonts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The page shown small on the page-colour step. */
class SetupPage(val layout: PageLayout, val fonts: PageFonts)

/**
 * The first-run setup: theme, reciter, tafsir, page colour and downloads. Every choice is saved
 * the moment it is made (so the theme changes in front of the reader); the downloads start, and
 * the setup ends, with "Start".
 */
@HiltViewModel
class SetupViewModel @Inject constructor(
    private val store: UserPreferencesStore,
    private val reciterRepository: ReciterRepository,
    private val sampler: ReciterSampler,
    private val audioDownloads: AudioDownloadRepository,
    private val mushafDownloader: MushafDownloader,
    private val mushafRepository: MushafRepository,
    private val fonts: PageFontStore,
    private val typefaces: MushafTypefaces,
    library: LibraryRepository,
) : ViewModel() {

    val prefs: StateFlow<UserPreferences?> = store.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _reciters = MutableStateFlow<List<Reciter>>(emptyList())
    val reciters: StateFlow<List<Reciter>> = _reciters.asStateFlow()

    /** Arabic tafsir first; the English abridgement last. */
    val tafasir: List<TextPack> = library.packs(TextKind.TAFSIR).sortedBy { it.language != "ar" }

    val samplePlaying: StateFlow<Int> = sampler.playing
    val sampleLoading: StateFlow<Int> = sampler.loading

    /** The first page of the chosen mushaf: al-Fatihah, in its own font. */
    val page: StateFlow<SetupPage?> = store.preferences.map { it.mushaf }.distinctUntilChanged().map { id ->
        val layout = mushafRepository.page(id, 1) ?: return@map null
        SetupPage(
            layout = layout,
            fonts = PageFonts(
                page = fonts.local(id, 1)?.let(typefaces::load),
                fallback = typefaces.unicodeHafs,
                surahNames = typefaces.surahNames,
                basmalaFont = fonts.local(id, 1)?.let(typefaces::load),
                basmala = layout.lines.firstOrNull { it.type == LineType.AYAH }?.words
                    ?.filter { it.key == AyahKey(1, 1) && !it.isAyahEnd }.orEmpty(),
                lineWidthEm = fonts.catalog(id).lineWidthEm,
                banner = typefaces.surahBanner,
            ),
        )
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Download every page of the mushaf, for reading without a connection. */
    val downloadPages = MutableStateFlow(true)

    /** Download the chosen reciter's whole recitation. */
    val downloadRecitation = MutableStateFlow(false)

    init {
        viewModelScope.launch { _reciters.value = withContext(Dispatchers.IO) { reciterRepository.reciters() } }
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { store.setThemeMode(mode) }
    fun setReciter(id: Int) = viewModelScope.launch { store.setReciter(id) }
    fun setTafsir(id: String) = viewModelScope.launch { store.setTafsir(id) }
    fun setPageBackground(bg: PageBackground) = viewModelScope.launch { store.setPageBackground(bg) }
    fun setPageBorder(on: Boolean) = viewModelScope.launch { store.setPageBorder(on) }

    fun toggleSample(reciterId: Int) = viewModelScope.launch { sampler.toggle(reciterId) }
    fun stopSample() = sampler.stop()

    /** Starts what was asked for and ends the setup. */
    fun finish(onDone: () -> Unit) = viewModelScope.launch {
        sampler.stop()
        val p = store.preferences.first()
        if (downloadPages.value) mushafDownloader.start(p.mushaf, wifiOnly = p.downloadOverWifiOnly)
        if (downloadRecitation.value) audioDownloads.enqueue(p.reciterId, (1..114).toList())
        store.setOnboardingDone()
        onDone()
    }

    override fun onCleared() {
        sampler.release()
    }
}
