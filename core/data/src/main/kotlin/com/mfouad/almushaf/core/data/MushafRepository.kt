package com.mfouad.almushaf.core.data

import android.util.LruCache
import com.mfouad.almushaf.core.database.MushafDatabaseProvider
import com.mfouad.almushaf.core.database.mushaf.MushafDao
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.MushafDescriptor
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.model.PageLine
import com.mfouad.almushaf.core.model.PageWord
import com.mfouad.almushaf.core.model.Riwayah
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Summary row of a page, used by the index and the reader chrome. */
data class PageInfo(
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val rub: Int,
    val surah: Int,
    val firstAyahId: Int,
    val lastAyahId: Int,
)

/**
 * The registry of masahif and access to their page layouts. A mushaf is a descriptor plus a
 * layout database; the reader only ever talks to this class, so adding an edition means adding
 * a descriptor (and its pack) here.
 */
@Singleton
class MushafRepository @Inject constructor(
    private val databases: MushafDatabaseProvider,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    val available: List<MushafDescriptor> = listOf(HAFS_MADINAH_1422)

    fun descriptor(id: MushafId): MushafDescriptor = available.firstOrNull { it.id == id } ?: HAFS_MADINAH_1422

    private val layoutCache = LruCache<String, PageLayout>(24)
    private val pageInfoCache = HashMap<MushafId, List<PageInfo>>()

    /** Lets go of the page layouts kept for quick turning; they are read again when needed. */
    fun clearCache() = layoutCache.evictAll()

    private fun dao(id: MushafId): MushafDao {
        val d = descriptor(id)
        return databases.get(d.id.value, d.bundledLayoutAsset).mushafDao()
    }

    suspend fun page(id: MushafId, page: Int): PageLayout? {
        val key = "${id.value}/$page"
        layoutCache.get(key)?.let { return it }
        return withContext(io) {
            val d = descriptor(id)
            val dao = dao(id)
            val info = dao.page(page) ?: return@withContext null
            val glyphs = dao.glyphs(page).groupBy { it.line }
            val lines = dao.lines(page).map { line ->
                PageLine(
                    number = line.line,
                    type = when (line.type) {
                        1 -> LineType.SURAH_HEADER
                        2 -> LineType.BASMALA
                        else -> LineType.AYAH
                    },
                    surah = line.surah,
                    centered = line.centered,
                    words = glyphs[line.line].orEmpty().map { g ->
                        PageWord(
                            ayahId = g.ayahId,
                            key = AyahKey(g.surah, g.ayah),
                            position = g.position,
                            glyph = g.glyph,
                            text = g.text,
                            isAyahEnd = g.isEnd,
                        )
                    },
                )
            }
            PageLayout(
                mushaf = d.id,
                page = page,
                linesPerPage = lines.maxOfOrNull { it.number }?.coerceAtLeast(if (page <= 2) 8 else d.linesPerPage)
                    ?: d.linesPerPage,
                lines = lines,
                juz = info.juz,
                hizb = info.hizb,
                rub = info.rub,
                surah = info.surah,
                firstAyahId = info.firstAyahId,
                lastAyahId = info.lastAyahId,
            ).also { layoutCache.put(key, it) }
        }
    }

    suspend fun pages(id: MushafId): List<PageInfo> = pageInfoCache[id] ?: withContext(io) {
        dao(id).pages().map {
            PageInfo(it.page, it.juz, it.hizb, it.rub, it.surah, it.firstAyahId, it.lastAyahId)
        }.also { synchronized(pageInfoCache) { pageInfoCache[id] = it } }
    }

    suspend fun pageOfAyah(id: MushafId, ayahId: Int): Int {
        val pages = pages(id)
        // Pages are ordered by ayah id: binary search for the page containing it.
        var lo = 0
        var hi = pages.lastIndex
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (pages[mid].lastAyahId < ayahId) lo = mid + 1 else hi = mid
        }
        return pages[lo].page
    }

    companion object {
        val HAFS_MADINAH_1422 = MushafDescriptor(
            id = MushafId.HAFS_MADINAH_1422,
            riwayah = Riwayah.HAFS,
            pageCount = 604,
            linesPerPage = 15,
            bundledLayoutAsset = "content/mushaf-hafs_madinah_1422.db",
            usesPageFonts = true,
        )
    }
}
