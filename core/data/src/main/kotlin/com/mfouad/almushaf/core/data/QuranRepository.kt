package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.quran.AyahEntity
import com.mfouad.almushaf.core.database.quran.QuranDao
import com.mfouad.almushaf.core.model.Ayah
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.RevelationPlace
import com.mfouad.almushaf.core.model.Surah
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Read-only access to the verified Quran text. */
@Singleton
class QuranRepository @Inject constructor(
    private val dao: QuranDao,
) {
    private val mutex = Mutex()
    private var surahCache: List<Surah>? = null

    suspend fun surahs(): List<Surah> = surahCache ?: mutex.withLock {
        surahCache ?: dao.surahs().map {
            Surah(
                number = it.id,
                nameArabic = it.nameArabic,
                nameLatin = it.nameLatin,
                nameEnglish = it.nameEnglish,
                revelationPlace = if (it.place == 0) RevelationPlace.MAKKAH else RevelationPlace.MADINAH,
                revelationOrder = it.revelationOrder,
                ayahCount = it.ayahCount,
                hasBasmala = it.hasBasmala,
                firstAyahId = it.firstAyahId,
            )
        }.also { surahCache = it }
    }

    suspend fun surah(number: Int): Surah? = surahs().getOrNull(number - 1)

    suspend fun ayah(key: AyahKey): Ayah? = dao.ayah(key.surah, key.ayah)?.toModel()

    suspend fun ayahById(id: Int): Ayah? = dao.ayahById(id)?.toModel()

    suspend fun ayahRange(fromId: Int, toId: Int): List<Ayah> = dao.ayahRange(fromId, toId).map { it.toModel() }

    suspend fun ayahsOfSurah(surah: Int): List<Ayah> = dao.ayahsOfSurah(surah).map { it.toModel() }

    /** Sequential id (1..6236) of an ayah, or null when the key does not exist. */
    suspend fun ayahId(key: AyahKey): Int? {
        val surah = surah(key.surah) ?: return null
        if (key.ayah !in 1..surah.ayahCount) return null
        return surah.firstAyahId + key.ayah - 1
    }

    suspend fun keyOf(ayahId: Int): AyahKey? {
        val surah = surahs().lastOrNull { it.firstAyahId <= ayahId } ?: return null
        val ayah = ayahId - surah.firstAyahId + 1
        return if (ayah in 1..surah.ayahCount) AyahKey(surah.number, ayah) else null
    }

    /** Standard Unicode Uthmani text (Tanzil), for copying and sharing. */
    suspend fun shareText(key: AyahKey): String? = dao.ayah(key.surah, key.ayah)?.textUthmani

    /**
     * The words of an ayah as displayed, in the units of the word data (index 0 = position 1).
     * Always use this, not a split of the ayah text, to address words: in a few ayat a unit
     * of the word data spans two written words or half of one.
     */
    suspend fun words(ayahId: Int): List<String> = dao.words(ayahId).map { it.textQpc }

    /** Arabic explanations of the difficult words and phrases of an ayah (as-Siraj), in order. */
    suspend fun glosses(ayahId: Int): List<WordGloss> = dao.glosses(ayahId).map { WordGloss(it.position, it.span, it.phrase, it.meaning) }

    /** The word-by-word meaning of each word of an ayah (English, from the word dataset), in order. */
    suspend fun wordMeanings(ayahId: Int): List<String> = dao.words(ayahId).map { it.meaningEn }

    suspend fun quarterStarts(): List<Ayah> = dao.quarterStarts().map { it.toModel() }

    suspend fun sajdas(): List<Ayah> = dao.sajdas().map { it.toModel() }

    private fun AyahEntity.toModel() = Ayah(
        id = id,
        key = AyahKey(surah, ayah),
        text = textQpc,
        juz = juz,
        hizb = hizb,
        rub = rub,
        sajda = sajda,
    )
}

/** An Arabic explanation covering [span] words of an ayah from [position]; the text is the source's own. */
data class WordGloss(val position: Int, val span: Int, val phrase: String, val meaning: String) {
    operator fun contains(wordPosition: Int): Boolean = wordPosition in position until position + span
}
