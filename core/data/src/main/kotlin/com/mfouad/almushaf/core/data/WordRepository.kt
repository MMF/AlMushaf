package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.quran.QuranDao
import com.mfouad.almushaf.core.model.AyahKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** One part of a word (prefix, stem or suffix) with its grammatical tags. */
data class MorphSegment(
    val form: String,
    /** N, V or P. */
    val tag: String,
    /** Feature tokens such as "ROOT:رحم", "GEN", "3MS", "MOOD:JUS". */
    val features: List<String>,
) {
    val isPrefix: Boolean get() = "PREF" in features
    val isSuffix: Boolean get() = "SUFF" in features
    fun value(key: String): String? = features.firstOrNull { it.startsWith("$key:") }?.substringAfter(':')
}

data class WordInfo(
    val wordId: Int,
    val key: AyahKey,
    val position: Int,
    val text: String,
    val meaningEn: String,
    val transliteration: String,
    val root: String?,
    val lemma: String?,
    val segments: List<MorphSegment>,
    /** How many words of the Quran share this root. */
    val rootOccurrences: Int,
)

data class RootOccurrence(val key: AyahKey, val ayahId: Int, val position: Int, val text: String)

/** Per-word data: meaning, morphology, and the other words built on the same root. */
@Singleton
class WordRepository @Inject constructor(
    private val dao: QuranDao,
    private val quran: QuranRepository,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend fun word(ayahId: Int, position: Int): WordInfo? = withContext(io) {
        val word = dao.word(ayahId, position) ?: return@withContext null
        val key = quran.keyOf(ayahId) ?: return@withContext null
        val morph = dao.morph(word.id)
        WordInfo(
            wordId = word.id,
            key = key,
            position = position,
            text = word.textQpc,
            meaningEn = word.meaningEn,
            transliteration = word.translit,
            root = morph?.root,
            lemma = morph?.lemma,
            segments = morph?.segments.orEmpty().lines().filter { it.isNotBlank() }.mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < 3) null else MorphSegment(parts[0], parts[1], parts[2].split('|').filter { it.isNotEmpty() })
            },
            rootOccurrences = morph?.root?.let { dao.rootCount(it) } ?: 0,
        )
    }

    suspend fun occurrences(root: String, limit: Int = 200): List<RootOccurrence> = withContext(io) {
        dao.occurrencesOfRoot(root, limit).mapNotNull { o ->
            val key = quran.keyOf(o.ayahId) ?: return@mapNotNull null
            RootOccurrence(key, o.ayahId, o.position, o.text)
        }
    }
}
