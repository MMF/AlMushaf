package com.mfouad.almushaf.feature.index

import android.graphics.Typeface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.AnnotationRepository
import com.mfouad.almushaf.core.data.Bookmark
import com.mfouad.almushaf.core.data.BookmarkFolder
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.Note
import com.mfouad.almushaf.core.data.PageInfo
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.QuranText
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SurahRow(val surah: Surah, val page: Int)

data class JuzRow(val juz: Int, val surah: Surah, val ayah: Int, val page: Int, val preview: String)

data class QuarterRow(
    /** 1..240 */
    val index: Int,
    val surah: Surah,
    val ayah: Int,
    val page: Int,
    val preview: String,
) {
    val hizb: Int get() = (index - 1) / 4 + 1
    /** 0 = start of the hizb, then 1/4, 1/2, 3/4. */
    val part: Int get() = (index - 1) % 4
}

data class SajdaRow(val surah: Surah, val ayah: Int, val page: Int)

data class BookmarkRow(val bookmark: Bookmark, val surah: Surah, val page: Int)

data class NoteRow(val note: Note, val surah: Surah, val page: Int)

data class IndexData(
    val loading: Boolean = true,
    val pageCount: Int = 604,
    val surahs: List<SurahRow> = emptyList(),
    val juzs: List<JuzRow> = emptyList(),
    val quarters: List<QuarterRow> = emptyList(),
    val pages: List<PageInfo> = emptyList(),
    val sajdas: List<SajdaRow> = emptyList(),
)

data class BookmarksData(
    val bookmarks: List<BookmarkRow> = emptyList(),
    val folders: List<BookmarkFolder> = emptyList(),
    val notes: List<NoteRow> = emptyList(),
)

@HiltViewModel
class IndexViewModel @Inject constructor(
    private val quran: QuranRepository,
    private val mushaf: MushafRepository,
    private val annotations: AnnotationRepository,
    preferences: UserPreferencesStore,
    typefaces: MushafTypefaces,
) : ViewModel() {

    val surahNameTypeface: Typeface = typefaces.surahNames
    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _data = MutableStateFlow(IndexData())
    val data: StateFlow<IndexData> = _data.asStateFlow()

    private val ready = MutableStateFlow<Pair<List<Surah>, List<PageInfo>>?>(null)

    val bookmarks: StateFlow<BookmarksData> =
        combine(annotations.bookmarks, annotations.folders, annotations.notes, ready) { bookmarks, folders, notes, ready ->
            if (ready == null) return@combine BookmarksData()
            val (surahs, pages) = ready
            BookmarksData(
                bookmarks = bookmarks.mapNotNull { b ->
                    val surah = surahs.getOrNull(b.ayah.surah - 1) ?: return@mapNotNull null
                    BookmarkRow(b, surah, pageOf(pages, surah.firstAyahId + b.ayah.ayah - 1))
                },
                folders = folders,
                notes = notes.mapNotNull { n ->
                    val surah = surahs.getOrNull(n.ayah.surah - 1) ?: return@mapNotNull null
                    NoteRow(n, surah, pageOf(pages, surah.firstAyahId + n.ayah.ayah - 1))
                },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BookmarksData())

    init {
        viewModelScope.launch {
            val mushafId = preferences.preferences.first().mushaf
            val surahs = quran.surahs()
            val pages = mushaf.pages(mushafId)
            ready.value = surahs to pages
            val quarterStarts = quran.quarterStarts()
            val quarters = quarterStarts.mapIndexed { i, a ->
                QuarterRow(i + 1, surahs[a.key.surah - 1], a.key.ayah, pageOf(pages, a.id), preview(a.text))
            }
            _data.value = IndexData(
                loading = false,
                pageCount = pages.size,
                surahs = surahs.map { SurahRow(it, pageOf(pages, it.firstAyahId)) },
                juzs = quarters.filter { (it.index - 1) % 8 == 0 }.map {
                    JuzRow((it.index - 1) / 8 + 1, it.surah, it.ayah, it.page, it.preview)
                },
                quarters = quarters,
                pages = pages,
                sajdas = quran.sajdas().map { SajdaRow(surahs[it.key.surah - 1], it.key.ayah, pageOf(pages, it.id)) },
            )
        }
    }

    /** Checks a surah:ayah reference typed by the user. */
    fun resolve(surah: Int, ayah: Int): AyahKey? {
        val s = _data.value.surahs.getOrNull(surah - 1)?.surah ?: return null
        return if (ayah in 1..s.ayahCount) AyahKey(surah, ayah) else null
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch { annotations.deleteBookmark(id) }
    fun recolorBookmark(id: Long, color: Int) = viewModelScope.launch { annotations.recolorBookmark(id, color) }
    fun moveBookmark(id: Long, folderId: Long?) = viewModelScope.launch { annotations.moveBookmark(id, folderId) }
    fun createFolder(name: String) = viewModelScope.launch { if (name.isNotBlank()) annotations.createFolder(name) }
    fun deleteFolder(id: Long) = viewModelScope.launch { annotations.deleteFolder(id) }
    fun deleteNote(ayah: AyahKey) = viewModelScope.launch { annotations.saveNote(ayah, "") }

    private fun pageOf(pages: List<PageInfo>, ayahId: Int): Int {
        var lo = 0
        var hi = pages.lastIndex
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (pages[mid].lastAyahId < ayahId) lo = mid + 1 else hi = mid
        }
        return pages[lo].page
    }

    /** The opening words of an ayah, cut at a word boundary. Never alters a word. */
    private fun preview(text: String): String =
        QuranText.words(text).take(5).joinToString(" ") { it.removePrefix("\u06DE ") }
}
