package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.quran.QuranDao
import com.mfouad.almushaf.core.model.Ayah
import com.mfouad.almushaf.core.model.TajweedRule
import com.mfouad.almushaf.core.model.TajweedSpan
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class TajweedExample(val ayah: Ayah, val spans: List<TajweedSpan>)

/** Tajweed rules as colour spans over the displayed ayah text. */
@Singleton
class TajweedRepository @Inject constructor(
    private val dao: QuranDao,
    private val quran: QuranRepository,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    @Volatile
    private var all: Map<Int, List<TajweedSpan>>? = null

    /** Spans of every ayah, keyed by ayah id. Loaded once: the list view scrolls through all of them. */
    suspend fun allSpans(): Map<Int, List<TajweedSpan>> = all ?: withContext(io) {
        dao.tajweed(1, 6236).associate { it.ayahId to TajweedSpan.parse(it.spans) }.also { all = it }
    }

    suspend fun spans(ayahId: Int): List<TajweedSpan> = withContext(io) {
        dao.tajweed(ayahId, ayahId).firstOrNull()?.let { TajweedSpan.parse(it.spans) }.orEmpty()
    }

    /** A few ayat in which [rule] occurs, shortest first so the examples are easy to read. */
    suspend fun examples(rule: TajweedRule, count: Int = 3): List<TajweedExample> = withContext(io) {
        val ids = dao.ayatWithRule("%:${rule.ordinal},%", 400)
        ids.mapNotNull { quran.ayahById(it) }
            .sortedBy { it.text.length }
            .take(count)
            .map { TajweedExample(it, spans(it.id)) }
    }
}
