package com.mfouad.almushaf.core.data

import androidx.sqlite.db.SimpleSQLiteQuery
import com.mfouad.almushaf.core.database.quran.AyahEntity
import com.mfouad.almushaf.core.database.quran.QuranDao
import com.mfouad.almushaf.core.database.user.SearchHistoryDao
import com.mfouad.almushaf.core.database.user.SearchHistoryEntity
import com.mfouad.almushaf.core.model.ArabicNormalizer
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.QuranText
import com.mfouad.almushaf.core.model.SearchQuery
import com.mfouad.almushaf.core.model.Surah
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class SearchFilter(val surah: Int = 0, val juz: Int = 0, val exactPhrase: Boolean = false)

data class SearchHit(
    val ayahId: Int,
    val key: AyahKey,
    /** The ayah as displayed (KFGQPC encoding), split into words; the last is the ayah marker. */
    val words: List<String>,
    /** Indices into [words] to highlight. */
    val matched: Set<Int>,
)

data class SearchResults(
    val query: String,
    /** Number of ayat that match; may exceed [hits].size, which is capped. */
    val total: Int,
    val hits: List<SearchHit>,
    /** Surahs whose name matches the query. */
    val surahs: List<Surah> = emptyList(),
    /** A surah:ayah or page reference typed as the query. */
    val reference: AyahKey? = null,
)

/** Which words a search looks at. */
enum class SearchMode { TEXT, ROOT, LEMMA }

/** Offline search over the Quran, insensitive to diacritics and to alif/hamza/ta marbuta forms. */
@Singleton
class SearchRepository @Inject constructor(
    private val dao: QuranDao,
    private val history: SearchHistoryDao,
    private val quran: QuranRepository,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    /**
     * Ayat containing a word built on the root (or with the lemma) typed by the user, e.g. the
     * root "رحم" finds الرحمن، رحمة، يرحم... The query may be typed with or without diacritics.
     */
    suspend fun searchMorphology(query: String, mode: SearchMode, filter: SearchFilter = SearchFilter(), limit: Int = LIMIT): SearchResults =
        withContext(io) {
            val typed = query.trim()
            val key = ArabicNormalizer.normalize(typed).replace(" ", "")
            if (key.isEmpty()) return@withContext SearchResults(typed, 0, emptyList())
            // Roots are stored with their hamza; a root typed without it should still be found.
            val root = when (mode) {
                SearchMode.ROOT -> rootCandidates(typed, key).firstOrNull { dao.rootCount(it) > 0 }
                else -> dao.rootOfLemma(key)
            }
            val ids = when (mode) {
                SearchMode.ROOT -> root?.let { dao.ayahIdsForRoot(it) }.orEmpty()
                else -> dao.ayahIdsForLemma(key)
            }
            val rows = ids.chunked(500).flatMap { dao.ayatByIds(it) }
                .filter { (filter.surah == 0 || it.surah == filter.surah) && (filter.juz == 0 || it.juz == filter.juz) }
            // Highlight exactly the words that carry the root or lemma.
            val marked: Map<Int, Set<Int>> = if (root != null && mode == SearchMode.ROOT) {
                dao.occurrencesOfRoot(root, 100_000).groupBy({ it.ayahId }, { it.position - 1 }).mapValues { it.value.toSet() }
            } else {
                emptyMap()
            }
            SearchResults(
                query = typed,
                total = rows.size,
                hits = hits(rows.take(limit)) { words -> SearchQuery.matchingWords(words, listOf(key)) }
                    .map { hit -> marked[hit.ayahId]?.let { hit.copy(matched = it) } ?: hit },
            )
        }

    private fun rootCandidates(typed: String, normalized: String): List<String> {
        val bare = typed.filter { it in '\u0621'..'\u064A' }
        val withHamza = normalized.mapIndexed { i, c -> if (c == 'ا') (if (i == 0) "أ" else "أ") else c.toString() }.joinToString("")
        return listOf(bare, normalized, withHamza, normalized.replace('ي', 'ى')).distinct()
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter(), limit: Int = LIMIT): SearchResults =
        withContext(io) {
            val trimmed = query.trim()
            val surahs = quran.surahs()
            val reference = AyahKey.parse(toWesternDigits(trimmed))?.takeIf { key ->
                surahs.getOrNull(key.surah - 1)?.let { key.ayah in 1..it.ayahCount } == true
            }
            val terms = SearchQuery.terms(trimmed)
            if (terms.isEmpty()) return@withContext SearchResults(trimmed, 0, emptyList(), reference = reference)
            val rows: List<AyahEntity>
            val total: Int
            if (filter.exactPhrase) {
                // Whole words, side by side, through the full-text index.
                val match = SearchQuery.match(trimmed, exactPhrase = true)!!
                rows = dao.search(match, limit, filter.surah, filter.juz)
                total = if (rows.size < limit) rows.size else dao.searchCount(match, filter.surah, filter.juz)
            } else {
                // Every term must occur somewhere in the ayah, also inside a word: Arabic attaches
                // particles to words (بالرحمن، والصلاة), which a whole-word index would miss.
                val where = StringBuilder(terms.joinToString(" AND ") { "text_search LIKE ?" })
                val args = ArrayList<Any>(terms.map { "%$it%" })
                if (filter.surah > 0) {
                    where.append(" AND surah = ?")
                    args += filter.surah
                }
                if (filter.juz > 0) {
                    where.append(" AND juz = ?")
                    args += filter.juz
                }
                rows = dao.rawAyat(SimpleSQLiteQuery("SELECT * FROM ayah WHERE $where ORDER BY id LIMIT $limit", args.toTypedArray()))
                total = if (rows.size < limit) rows.size else dao.rawCount(SimpleSQLiteQuery("SELECT COUNT(*) FROM ayah WHERE $where", args.toTypedArray()))
            }
            val normalizedQuery = ArabicNormalizer.normalize(trimmed)
            SearchResults(
                query = trimmed,
                total = total,
                hits = hits(rows) { words -> SearchQuery.matchingWords(words, terms) },
                surahs = if (normalizedQuery.length < 2) {
                    emptyList()
                } else {
                    surahs.filter {
                        ArabicNormalizer.normalize(it.nameArabic).contains(normalizedQuery) ||
                            it.nameLatin.lowercase().replace("-", " ").contains(normalizedQuery.replace("-", " "))
                    }.take(5)
                },
                reference = reference,
            )
        }

    /** Builds hits whose words are the units of the word data, so positions can be highlighted exactly. */
    private suspend fun hits(rows: List<AyahEntity>, match: (List<String>) -> Set<Int>): List<SearchHit> {
        val words = rows.map { it.id }.chunked(500).flatMap { dao.wordsOfAyat(it) }.groupBy({ it.ayahId }, { it.textQpc })
        return rows.map { row ->
            val w = words[row.id].orEmpty()
            // The ayah-number marker is the last token of the displayed text.
            val marker = QuranText.displayWords(row.textQpc).lastOrNull().orEmpty()
            SearchHit(row.id, AyahKey(row.surah, row.ayah), w + marker, match(w))
        }
    }

    val recentQueries: Flow<List<String>> = history.observe(HISTORY).map { list -> list.map { it.query } }

    suspend fun remember(query: String) {
        val q = query.trim()
        if (q.length < 2) return
        history.insert(SearchHistoryEntity(query = q, searchedAt = System.currentTimeMillis()))
        history.trim(HISTORY)
    }

    suspend fun forget(query: String) = history.delete(query)
    suspend fun clearHistory() = history.clear()

    private fun toWesternDigits(text: String): String = buildString {
        for (c in text) append(if (c in '٠'..'٩') ('0' + (c - '٠')) else c)
    }

    companion object {
        const val LIMIT = 300
        private const val HISTORY = 20
    }
}
