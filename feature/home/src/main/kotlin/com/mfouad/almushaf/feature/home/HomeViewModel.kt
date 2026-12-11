package com.mfouad.almushaf.feature.home

import android.graphics.Typeface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.FontDownloadState
import com.mfouad.almushaf.core.data.KhatmahRepository
import com.mfouad.almushaf.core.data.KhatmahStatus
import com.mfouad.almushaf.core.data.MemorisationRepository
import com.mfouad.almushaf.core.data.MushafDownloader
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.PageFontStore
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.ReadingRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import com.mfouad.almushaf.core.model.QuranText
import com.mfouad.almushaf.core.model.DailyAyah
import com.mfouad.almushaf.core.model.AyahKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.mushaf.PageFonts
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReadingPlace(val page: Int, val juz: Int, val surah: Surah, val ayah: Int, val timestamp: Long)

data class HomeUiState(
    val loading: Boolean = true,
    val lastRead: ReadingPlace? = null,
    val recent: List<ReadingPlace> = emptyList(),
    val pageCount: Int = 604,
    val download: FontDownloadState = FontDownloadState(0, 0, 0, 0),
    val downloading: Boolean = false,
    /** The current khatmah and today's portion, when one is running. */
    val wird: KhatmahStatus? = null,
    /** Passages due for memorisation review today; null when there is no plan. */
    val reviewsDue: Int? = null,
)

/** What the continue card's miniature draws: the page itself, with whatever font is on the device. */
class PageMiniature(val page: Int, val layout: PageLayout, val fonts: PageFonts, val background: PageBackground)

/** Today's ayah: one of a fixed list of references, the same one the home-screen widget shows. */
data class DailyAyahUi(val key: AyahKey, val surah: Surah?, val text: String)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val quran: QuranRepository,
    private val mushafRepository: MushafRepository,
    private val reading: ReadingRepository,
    private val fonts: PageFontStore,
    private val downloader: MushafDownloader,
    private val preferences: UserPreferencesStore,
    khatmat: KhatmahRepository,
    memorisation: MemorisationRepository,
    private val typefaces: MushafTypefaces,
    readingStats: com.mfouad.almushaf.core.data.ReadingStatsRepository,
) : ViewModel() {

    /** Today's reading time, goal and days in a row, for the card that opens the statistics. */
    val readingToday: StateFlow<com.mfouad.almushaf.core.model.ReadingSummary?> =
        readingStats.summary.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val plans = combine(khatmat.all, memorisation.overview) { all, overview ->
        all.firstOrNull { !it.khatmah.finished } to overview.takeIf { it.cards.isNotEmpty() }?.dueToday?.size
    }

    val surahNameTypeface: Typeface = typefaces.surahNames
    val quranTypeface: Typeface = typefaces.unicodeHafs

    /** Today's ayah as other apps get it: the standard Uthmani text in ornate brackets, with its place. */
    suspend fun shareText(ayah: DailyAyahUi): String {
        val text = quran.shareText(ayah.key) ?: ayah.text
        return "﴿$text﴾ [${ayah.surah?.nameArabic.orEmpty()}: ${ayah.key.ayah}]"
    }

    /** The reference changes with the calendar day; the text always comes from the Quran database. */
    val dailyAyah: StateFlow<DailyAyahUi?> = flow {
        val key = DailyAyah.forDay(LocalDate.now().toEpochDay())
        val ayah = quran.ayah(key)
        emit(ayah?.let { DailyAyahUi(key, quran.surah(key.surah), QuranText.withoutMarker(it.text)) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val mushafId = preferences.preferences.map { it.mushaf }.distinctUntilChanged()

    val state: StateFlow<HomeUiState> = mushafId.flatMapLatest { id ->
        fonts.refreshState(id)
        combine(
            reading.observeLastRead(id),
            reading.observeHistory(8),
            fonts.state(id),
            downloader.active(id),
        ) { last, history, download, downloading ->
            val surahs = quran.surahs()
            val pages = mushafRepository.pages(id)
            fun place(page: Int, surah: Int, ayah: Int, time: Long): ReadingPlace? {
                val s = surahs.getOrNull(surah - 1) ?: return null
                val info = pages.getOrNull(page - 1) ?: return null
                return ReadingPlace(page, info.juz, s, ayah, time)
            }
            HomeUiState(
                loading = false,
                lastRead = last?.let { place(it.page, it.ayah.surah, it.ayah.ayah, it.timestamp) },
                // The newest history entry is the last-read place itself; show the ones before it.
                recent = history.filter { it.mushaf == id }.drop(1)
                    .mapNotNull { place(it.page, it.ayah.surah, it.ayah.ayah, it.timestamp) },
                pageCount = pages.size,
                download = download,
                downloading = downloading,
            )
        }
    }.combine(plans) { state, (wird, due) -> state.copy(wird = wird, reviewsDue = due) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    /**
     * The page the continue card opens, drawn small: the same layout and font the reader uses.
     * Follows the last-read place, so it is always the page the card will open.
     */
    val miniature: StateFlow<PageMiniature?> = state
        .filter { !it.loading }
        .map { it.lastRead?.page ?: 1 }
        .distinctUntilChanged()
        .combine(preferences.preferences.map { it.mushaf to it.pageBackground }.distinctUntilChanged()) { page, (id, background) ->
            val layout = mushafRepository.page(id, page) ?: return@combine null
            val basmala = mushafRepository.page(id, 1)?.lines
                ?.firstOrNull { it.type == LineType.AYAH }?.words
                ?.filter { it.key == AyahKey(1, 1) && !it.isAyahEnd }.orEmpty()
            PageMiniature(
                page = page,
                layout = layout,
                fonts = PageFonts(
                    page = fonts.local(id, page)?.let(typefaces::load),
                    fallback = typefaces.unicodeHafs,
                    surahNames = typefaces.surahNames,
                    basmalaFont = fonts.local(id, 1)?.let(typefaces::load),
                    basmala = basmala,
                    lineWidthEm = fonts.catalog(id).lineWidthEm,
                    banner = typefaces.surahBanner,
                ),
                background = background,
            )
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun startDownload() {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            downloader.start(prefs.mushaf, state.value.lastRead?.page ?: 1, prefs.downloadOverWifiOnly)
        }
    }

    fun cancelDownload() {
        viewModelScope.launch { downloader.cancel(preferences.preferences.first().mushaf) }
    }
}
