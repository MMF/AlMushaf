package com.mfouad.almushaf.feature.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.audio.cast.CastController
import com.mfouad.almushaf.core.data.AnnotationRepository
import com.mfouad.almushaf.core.data.Bookmark
import com.mfouad.almushaf.core.data.LibraryRepository
import com.mfouad.almushaf.core.data.TajweedRepository
import com.mfouad.almushaf.core.data.TextResult
import com.mfouad.almushaf.core.model.TajweedSpan
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.PageFontStore
import com.mfouad.almushaf.core.data.PageInfo
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.ReadingRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.Ayah
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.MushafDescriptor
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.model.PageWord
import com.mfouad.almushaf.core.model.ReaderMode
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.model.UserPreferences
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.mushaf.PageFonts
import com.mfouad.almushaf.core.mushaf.ShareWord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Everything a page view needs to draw itself. */
class PageContent(val layout: PageLayout, val fonts: PageFonts)

/** A word of the selected ayah, as shown for picking in the actions sheet. */
data class SelectedWord(val position: Int, val text: String)

data class SelectedAyah(
    val ayahId: Int,
    val key: AyahKey,
    /** Position of the word that was long-pressed, or 0 when the press was not on a word. */
    val wordPosition: Int = 0,
    val words: List<SelectedWord> = emptyList(),
    val surahName: Surah?,
    val bookmarked: Boolean,
    val highlight: Int?,
    val note: String?,
)

data class ReaderUiState(
    val ready: Boolean = false,
    val mushaf: MushafDescriptor = MushafRepository.HAFS_MADINAH_1422,
    val initialPage: Int = 1,
    /** Ayah to bring into view and pulse when the reader opens on a specific ayah. */
    val targetAyahId: Int? = null,
    val surahs: List<Surah> = emptyList(),
    val pages: List<PageInfo> = emptyList(),
    val selected: SelectedAyah? = null,
    val editingNote: Boolean = false,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val quran: QuranRepository,
    private val mushafRepository: MushafRepository,
    private val fontStore: PageFontStore,
    private val typefaces: MushafTypefaces,
    private val reading: ReadingRepository,
    private val annotations: AnnotationRepository,
    private val preferencesStore: UserPreferencesStore,
    private val engine: PlaybackEngine,
    private val words: SelectedWordsSource,
    private val library: LibraryRepository,
    private val tajweed: TajweedRepository,
    private val cast: CastController,
    private val plans: com.mfouad.almushaf.core.data.PlanRepository,
    private val readingStats: com.mfouad.almushaf.core.data.ReadingStatsRepository,
) : ViewModel() {

    // Reading time: counted while a page is in front of someone who is plausibly reading it.
    private val readingClock = com.mfouad.almushaf.core.model.ReadingClock()
    private var timedPage = 0
    private var secondsOnPage = 0

    private var visiblePage = 0
    private var timingJob: Job? = null

    /** A page turned or the screen was touched; [page] is the page now on screen (0 = unchanged). */
    fun readingActivity(page: Int = 0) {
        if (page > 0) visiblePage = page
        readingClock.activity(android.os.SystemClock.elapsedRealtime())
    }

    /** The reader is in front: count from now, a tick every few seconds. */
    fun readingResumed() {
        readingActivity()
        timingJob?.cancel()
        timingJob = viewModelScope.launch {
            while (true) {
                delay(com.mfouad.almushaf.core.model.ReadingClock.TICK_MS)
                readingTick(visiblePage)
            }
        }
    }

    /** The reader left the front: nothing counts until it is back. */
    fun readingPaused() {
        // What was read since the last tick is kept.
        readingTick(visiblePage)
        timingJob?.cancel()
        timingJob = null
        readingClock.pause()
    }

    /**
     * Runs every few seconds while the reader is in front. Adds the time since the last run
     * to today's reading, and counts [page] as read once it has been on screen long enough.
     * Following a recitation counts as reading without a touch.
     */
    private fun readingTick(page: Int) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (playback.value.playing && preferences.value.followAudio) readingClock.activity(now)
        val seconds = readingClock.tick(now)
        if (seconds <= 0 || page <= 0) return
        if (page != timedPage) {
            timedPage = page
            secondsOnPage = 0
        }
        val before = secondsOnPage
        secondsOnPage += seconds
        val limit = com.mfouad.almushaf.core.model.ReadingClock.PAGE_SECONDS
        viewModelScope.launch {
            readingStats.addSeconds(seconds)
            if (before < limit && secondsOnPage >= limit) readingStats.addPage(page)
        }
    }

    /** What the reciter is on right now; drives ayah and word highlighting and page following. */
    val playback: StateFlow<PlaybackState> = engine.state

    private val route = savedStateHandle.toRoute<ReaderRoute>()

    /** Opened without a destination: resumes at the last place read. */
    val resumes: Boolean = route.page == 0 && route.surah == 0

    private val _state = MutableStateFlow(ReaderUiState())
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    val preferences: StateFlow<UserPreferences> =
        preferencesStore.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val highlights: StateFlow<Map<AyahKey, Int>> =
        annotations.highlights.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val bookmarks: StateFlow<List<Bookmark>> =
        annotations.bookmarks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var basmala: List<PageWord> = emptyList()
    private var lineWidthEm = 15.75f
    private var saveJob: Job? = null
    private var allAyat: List<Ayah>? = null

    init {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            val mushaf = mushafRepository.descriptor(prefs.mushaf)
            val surahs = quran.surahs()
            val pages = mushafRepository.pages(mushaf.id)
            lineWidthEm = fontStore.catalog(mushaf.id).lineWidthEm
            basmala = mushafRepository.page(mushaf.id, 1)?.lines
                ?.firstOrNull { it.type == LineType.AYAH }?.words
                ?.filter { it.key == AyahKey(1, 1) && !it.isAyahEnd }.orEmpty()

            var targetAyahId: Int? = null
            val page = when {
                route.surah > 0 -> {
                    val id = quran.ayahId(AyahKey(route.surah, route.ayah.coerceAtLeast(1)))
                    if (id != null && route.ayah > 0) targetAyahId = id
                    if (id != null) mushafRepository.pageOfAyah(mushaf.id, id) else 1
                }
                route.page > 0 -> route.page
                else -> reading.lastRead(mushaf.id)?.page ?: 1
            }.coerceIn(1, mushaf.pageCount)
            _state.update {
                it.copy(
                    ready = true, mushaf = mushaf, initialPage = page, targetAyahId = targetAyahId,
                    surahs = surahs, pages = pages,
                )
            }
        }
    }

    /**
     * Emits the page in its own font. When that font is not on the device yet it is waited for
     * a moment, the page left empty meanwhile, so that the page does not appear in the plain
     * font and then change; only if it still has not come (slow or no network) is the page
     * shown in the plain font, and again in its own once that has been downloaded and verified.
     */
    fun pageContent(page: Int, tajweed: Boolean = false): Flow<PageContent> = flow {
        val mushaf = _state.value.mushaf
        val layout = mushafRepository.page(mushaf.id, page) ?: return@flow
        fun fonts(pageFont: android.graphics.Typeface?, basmalaFont: android.graphics.Typeface?, width: Float, colour: Boolean) = PageFonts(
            page = pageFont,
            fallback = typefaces.unicodeHafs,
            surahNames = typefaces.surahNames,
            basmalaFont = basmalaFont,
            basmala = basmala,
            lineWidthEm = width,
            colorGlyphs = colour,
            banner = typefaces.surahBanner,
        )
        val plainBasmala = fontStore.local(mushaf.id, 1)?.let(typefaces::load)
        val local = fontStore.local(mushaf.id, page)?.let(typefaces::load)
        if (!tajweed) {
            if (local != null) {
                emit(PageContent(layout, fonts(local, plainBasmala, lineWidthEm, false)))
                return@flow
            }
            // The download goes on in the reader's own scope: leaving the page does not stop it.
            val pending = viewModelScope.async(Dispatchers.IO) { runCatching { fontStore.ensure(mushaf.id, page) }.getOrNull() }
            val soon = withTimeoutOrNull(FONT_WAIT_MS) { pending.await() }?.let(typefaces::load)
            if (soon != null) {
                emit(PageContent(layout, fonts(soon, plainBasmala, lineWidthEm, false)))
            } else {
                emit(PageContent(layout, fonts(null, plainBasmala, lineWidthEm, false)))
                pending.await()?.let(typefaces::load)?.let { emit(PageContent(layout, fonts(it, plainBasmala, lineWidthEm, false))) }
            }
            return@flow
        }
        // Tajweed colours: the same page in the colour font set (the same glyph codes, with the
        // rules painted in). Until that page's font is on the device the plain page is shown.
        val set = tajweedSet(mushaf.id)
        val width = runCatching { fontStore.catalog(set).lineWidthEm }.getOrDefault(lineWidthEm)
        val colourBasmala = fontStore.local(set, 1)?.let(typefaces::load)
        val colourLocal = fontStore.local(set, page)?.let(typefaces::load)
        if (colourLocal != null) {
            emit(PageContent(layout, fonts(colourLocal, colourBasmala ?: plainBasmala, width, true)))
            return@flow
        }
        val pendingColour = viewModelScope.async(Dispatchers.IO) { runCatching { fontStore.ensure(set, page) }.getOrNull() }
        val colourSoon = withTimeoutOrNull(FONT_WAIT_MS) { pendingColour.await() }?.let(typefaces::load)
        if (colourSoon != null) {
            emit(PageContent(layout, fonts(colourSoon, colourBasmala ?: plainBasmala, width, true)))
            return@flow
        }
        emit(PageContent(layout, fonts(local, plainBasmala, lineWidthEm, false)))
        val downloaded = pendingColour.await()?.let(typefaces::load)
        if (downloaded != null) {
            emit(PageContent(layout, fonts(downloaded, colourBasmala ?: plainBasmala, width, true)))
        } else if (local == null) {
            fontStore.ensure(mushaf.id, page)?.let(typefaces::load)?.let { emit(PageContent(layout, fonts(it, plainBasmala, lineWidthEm, false))) }
        }
    }.flowOn(Dispatchers.IO)

    /** The reader has closed: nothing of its pages is kept. */
    override fun onCleared() {
        typefaces.clear()
        mushafRepository.clearCache()
    }

    /** The colour (tajweed) fonts of a mushaf are catalogued as a font set of their own. */
    private fun tajweedSet(id: MushafId) = MushafId(id.value + "_tajweed")

    /** Fetches fonts for the pages around the one being read so swiping never waits. */
    fun prefetchAround(page: Int) {
        val mushaf = _state.value.mushaf
        viewModelScope.launch(Dispatchers.IO) {
            val tajweed = preferencesStore.preferences.first().tajweedColors
            // Nearest first, several at a time: quick turning should not outrun the downloads.
            val pages = listOf(1, 2, -1, 3, 4, -2, 5, 6, 7, 8).map { page + it }.filter { it in 1..mushaf.pageCount }
            val set = if (tajweed) tajweedSet(mushaf.id) else mushaf.id
            val gate = kotlinx.coroutines.sync.Semaphore(4)
            for (p in pages) launch { gate.acquire(); try { runCatching { fontStore.ensure(set, p) } } finally { gate.release() } }
        }
    }

    fun onPageSettled(page: Int) {
        val s = _state.value
        if (!s.ready) return
        // A connected TV turns its page with the phone.
        cast.onReaderPage(page)
        // A running plan (al-Kahf on Friday…) counts this page towards today's reading.
        viewModelScope.launch { plans.onPageShown(page) }
        prefetchAround(page)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            // Only pages the reader actually rests on count as "last read".
            delay(SAVE_DELAY_MS)
            val info = s.pages.getOrNull(page - 1) ?: return@launch
            val key = quran.keyOf(info.firstAyahId) ?: return@launch
            reading.savePosition(s.mushaf.id, page, key)
        }
    }

    fun onAyahSettled(key: AyahKey) {
        // Scrolling the ayah list is reading.
        readingActivity()
        val s = _state.value
        if (!s.ready) return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DELAY_MS)
            val id = quran.ayahId(key) ?: return@launch
            reading.savePosition(s.mushaf.id, mushafRepository.pageOfAyah(s.mushaf.id, id), key)
        }
    }

    fun clearTarget() = _state.update { it.copy(targetAyahId = null) }

    /** Marks an ayah on the page for a moment, e.g. the one whose tafsir is being read. */
    fun pointAt(key: AyahKey) {
        viewModelScope.launch { quran.ayahId(key)?.let { id -> _state.update { it.copy(targetAyahId = id) } } }
    }

    // ---- selection and ayah actions

    fun select(ayahId: Int, key: AyahKey, wordPosition: Int = 0) {
        viewModelScope.launch {
            val surah = quran.surah(key.surah)
            _state.update {
                it.copy(
                    selected = SelectedAyah(
                        ayahId = ayahId,
                        key = key,
                        wordPosition = wordPosition,
                        words = words.words(ayahId),
                        surahName = surah,
                        bookmarked = bookmarks.value.any { b -> !b.isPage && b.ayah == key },
                        highlight = highlights.value[key],
                        note = annotations.note(key),
                    ),
                )
            }
        }
    }

    fun clearSelection() = _state.update { it.copy(selected = null, editingNote = false) }

    fun toggleAyahBookmark() {
        val sel = _state.value.selected ?: return
        viewModelScope.launch {
            val added = annotations.toggleBookmark(sel.key, isPage = false)
            _state.update { it.copy(selected = it.selected?.copy(bookmarked = added)) }
        }
    }

    fun setHighlight(color: Int?) {
        val sel = _state.value.selected ?: return
        viewModelScope.launch {
            annotations.setHighlight(sel.key, color)
            _state.update { it.copy(selected = it.selected?.copy(highlight = color)) }
        }
    }

    fun editNote(editing: Boolean) = _state.update { it.copy(editingNote = editing) }

    fun saveNote(text: String) {
        val sel = _state.value.selected ?: return
        viewModelScope.launch {
            annotations.saveNote(sel.key, text)
            _state.update { it.copy(editingNote = false, selected = it.selected?.copy(note = text.trim().ifEmpty { null })) }
        }
    }

    fun togglePageBookmark(page: Int) {
        val info = _state.value.pages.getOrNull(page - 1) ?: return
        viewModelScope.launch {
            val key = quran.keyOf(info.firstAyahId) ?: return@launch
            annotations.toggleBookmark(key, isPage = true)
        }
    }

    // ---- recitation

    /** Recites one ayah and stops; the sheet it was asked from stays open. */
    fun playAyah(key: AyahKey) = engine.play(key, repeat = RepeatSettings(rangeStart = key, rangeEnd = key))

    fun playFrom(key: AyahKey) {
        engine.play(key, repeat = RepeatSettings())
        clearSelection()
    }

    /**
     * Recites from [start] to ayah [endAyah] of the same surah, each ayah [ayahRepeats] times and
     * the whole passage [rangeRepeats] times, optionally pausing after each ayah.
     */
    fun playRepeating(start: AyahKey, endAyah: Int, ayahRepeats: Int, rangeRepeats: Int, pause: Boolean) {
        engine.play(
            start,
            repeat = RepeatSettings(
                ayahRepeats = ayahRepeats,
                rangeStart = start,
                rangeEnd = AyahKey(start.surah, endAyah.coerceAtLeast(start.ayah)),
                rangeRepeats = rangeRepeats,
                pauseBetweenAyat = pause,
            ),
        )
        clearSelection()
    }

    /**
     * The words of a run of ayat exactly as the mushaf page draws them: the same glyph codes and
     * page fonts, ayah markers included. A page whose font cannot be obtained falls back to the
     * KFGQPC Unicode text for its words, as the page itself does.
     */
    suspend fun shareWords(fromAyahId: Int, toAyahId: Int): List<ShareWord> = withContext(Dispatchers.IO) {
        val mushaf = _state.value.mushaf
        val out = ArrayList<ShareWord>()
        var page = mushafRepository.pageOfAyah(mushaf.id, fromAyahId)
        val lastPage = mushafRepository.pageOfAyah(mushaf.id, toAyahId)
        while (page <= lastPage) {
            val layout = mushafRepository.page(mushaf.id, page) ?: break
            val font = fontStore.ensure(mushaf.id, page)?.let(typefaces::load)
            for (line in layout.lines) {
                for (word in line.words) {
                    if (word.ayahId !in fromAyahId..toAyahId) continue
                    out += if (font != null) {
                        ShareWord(word.glyph, font, glyphFont = true, isAyahEnd = word.isAyahEnd)
                    } else {
                        ShareWord(word.text, typefaces.unicodeHafs, glyphFont = false, isAyahEnd = word.isAyahEnd)
                    }
                }
            }
            page++
        }
        out
    }

    suspend fun shareTextRange(surah: Int, fromAyah: Int, toAyah: Int): String =
        (fromAyah..toAyah).mapNotNull { quran.shareText(AyahKey(surah, it)) }.joinToString(" ")

    suspend fun translationRange(surah: Int, fromAyah: Int, toAyah: Int): String? =
        (fromAyah..toAyah).mapNotNull { translation(AyahKey(surah, it)) }.joinToString(" ").ifBlank { null }

    /** Text handed to other apps: Tanzil's standard Unicode Uthmani text, unmodified. */
    suspend fun shareText(key: AyahKey): String? = quran.shareText(key)

    suspend fun displayText(key: AyahKey): String? = quran.ayah(key)?.text

    // ---- translation in the list view

    /** The default translation's text for an ayah; null when unavailable (not stored and offline). */
    suspend fun translation(key: AyahKey): String? {
        val result = library.text(preferences.value.translationId, key)
        return (result as? TextResult.Found)?.text
    }

    /**
     * Which word of an ayah a character offset of its displayed text falls in (1-based), or null
     * for the spaces and the ayah-number marker. Words are located by the word data, in order.
     */
    suspend fun wordPositionAt(ayahId: Int, text: String, offset: Int): Int? {
        var from = 0
        quran.words(ayahId).forEachIndexed { index, word ->
            val start = text.indexOf(word, from)
            if (start < 0) return null
            if (offset in start until start + word.length) return index + 1
            from = start + word.length
        }
        return null
    }

    // ---- tajweed colours (list view)

    suspend fun tajweedSpans(): Map<Int, List<TajweedSpan>> = tajweed.allSpans()
    fun setTajweedColors(on: Boolean) = viewModelScope.launch { preferencesStore.setTajweedColors(on) }

    fun setAutoScrollLevel(level: Int) = viewModelScope.launch { preferencesStore.setAutoScrollLevel(level) }
    fun setAutoScrollFollowsAudio(on: Boolean) = viewModelScope.launch { preferencesStore.setAutoScrollFollowsAudio(on) }

    // ---- memorisation mode

    private val _revealed = MutableStateFlow<Set<Int>>(emptySet())
    /** Ayat the reader has uncovered while the page text is hidden. */
    val revealed: StateFlow<Set<Int>> = _revealed.asStateFlow()

    fun toggleRevealed(ayahId: Int) = _revealed.update { if (ayahId in it) it - ayahId else it + ayahId }
    fun hideAllAgain() = _revealed.update { emptySet() }
    fun setHideText(on: Boolean) = viewModelScope.launch {
        _revealed.value = emptySet()
        preferencesStore.setHideText(on)
    }
    /**
     * The reader was left, for another screen or with the app put away: memorising (hidden
     * text) and the ayah list are for the sitting they were chosen in, so the next time the
     * mushaf is opened it is the plain page again. Runs to its end even if the reader is
     * being closed for good.
     */
    fun resetModesOnLeaving() {
        _revealed.value = emptySet()
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val prefs = preferencesStore.preferences.first()
            if (prefs.hideText) preferencesStore.setHideText(false)
            if (prefs.readerMode != ReaderMode.PAGE) preferencesStore.setReaderMode(ReaderMode.PAGE)
        }
    }

    fun setFirstWordHint(on: Boolean) = viewModelScope.launch { preferencesStore.setFirstWordHint(on) }

    fun setTranslationInList(on: Boolean) = viewModelScope.launch { preferencesStore.setTranslationInList(on) }
    fun setSecondaryFontScale(scale: Float) = viewModelScope.launch { preferencesStore.setSecondaryFontScale(scale) }

    // ---- preferences

    fun setReaderMode(mode: ReaderMode) = viewModelScope.launch { preferencesStore.setReaderMode(mode) }
    fun setPageBorder(on: Boolean) = viewModelScope.launch { preferencesStore.setPageBorder(on) }
    fun setPageBackground(bg: PageBackground) = viewModelScope.launch { preferencesStore.setPageBackground(bg) }
    fun setListFontScale(scale: Float) = viewModelScope.launch { preferencesStore.setListFontScale(scale) }

    // ---- list view

    suspend fun allAyat(): List<Ayah> = allAyat ?: withContext(Dispatchers.IO) {
        quran.ayahRange(1, 6236).also { allAyat = it }
    }

    val listTypeface get() = typefaces.unicodeHafs
    val surahNameTypeface get() = typefaces.surahNames

    companion object {
        private const val SAVE_DELAY_MS = 1200L
        /** How long a page waits, empty, for its own font before it is shown in the plain one. */
        private const val FONT_WAIT_MS = 2500L
    }
}
