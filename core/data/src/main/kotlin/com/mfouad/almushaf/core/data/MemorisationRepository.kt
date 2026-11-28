package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.user.MemoCardEntity
import com.mfouad.almushaf.core.database.user.MemoReviewEntity
import com.mfouad.almushaf.core.database.user.MemorisationDao
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.Recall
import com.mfouad.almushaf.core.model.ReviewState
import com.mfouad.almushaf.core.model.SpacedRepetition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** A passage in the memorisation plan: the ayat of one surah that fall on one page. */
data class MemoCard(
    val id: Long,
    val surah: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val page: Int,
    val state: ReviewState,
    val lastReviewDay: Long?,
) {
    val ayahCount: Int get() = toAyah - fromAyah + 1
    val isNew: Boolean get() = state.reps == 0 && state.intervalDays == 0
}

data class SurahProgress(val surah: Int, val totalAyat: Int, val plannedAyat: Int, val solidAyat: Int) {
    val fraction: Float get() = if (totalAyat == 0) 0f else solidAyat.toFloat() / totalAyat
}

data class MemorisationOverview(
    val cards: List<MemoCard>,
    val dueToday: List<MemoCard>,
    val weak: List<MemoCard>,
    val surahs: List<SurahProgress>,
    /** Fraction of each juz (index 0 = juz 1) that is solidly memorised. */
    val juzProgress: List<Float>,
)

/** One self-test question. All text shown comes from the Quran database, never typed here. */
sealed interface QuizQuestion {
    val key: AyahKey

    /** Shown the opening words of an ayah; recall the rest. */
    data class CompleteAyah(override val key: AyahKey, val shown: List<String>, val hidden: List<String>) : QuizQuestion

    /** Shown an ayah; recall the one after it. */
    data class WhatComesNext(override val key: AyahKey, val prompt: String, val answer: String, val answerKey: AyahKey) : QuizQuestion

    /** Consecutive ayat in shuffled order; [shuffled] holds indices into [ayat]. */
    data class OrderAyat(override val key: AyahKey, val ayat: List<String>, val shuffled: List<Int>) : QuizQuestion
}

@Singleton
class MemorisationRepository @Inject constructor(
    private val dao: MemorisationDao,
    private val quran: QuranRepository,
    private val mushaf: MushafRepository,
    private val time: TimeSource,
) {
    val overview: Flow<MemorisationOverview> = dao.observeCards().map { entities ->
        val today = time.today()
        val cards = entities.map { it.toModel() }
        val surahs = quran.surahs()
        val bySurah = cards.groupBy { it.surah }
        // Solid ayat per juz, from the ayah ids each card covers.
        val juzStarts = quran.quarterStarts().filterIndexed { i, _ -> i % 8 == 0 }.map { it.id }
        val solidPerJuz = IntArray(30)
        for (card in cards) {
            if (!card.state.isSolid) continue
            val first = surahs[card.surah - 1].firstAyahId + card.fromAyah - 1
            for (id in first until first + card.ayahCount) {
                val juz = juzStarts.indexOfLast { it <= id }.coerceAtLeast(0)
                solidPerJuz[juz]++
            }
        }
        val juzSizes = juzStarts.mapIndexed { i, start -> (juzStarts.getOrNull(i + 1) ?: 6237) - start }
        MemorisationOverview(
            cards = cards,
            dueToday = cards.filter { it.state.dueDay <= today },
            weak = cards.filter { it.state.isWeak },
            surahs = bySurah.map { (surah, list) ->
                SurahProgress(
                    surah = surah,
                    totalAyat = surahs[surah - 1].ayahCount,
                    plannedAyat = list.sumOf { it.ayahCount },
                    solidAyat = list.filter { it.state.isSolid }.sumOf { it.ayahCount },
                )
            }.sortedBy { it.surah },
            juzProgress = solidPerJuz.mapIndexed { i, n -> n.toFloat() / juzSizes[i] },
        )
    }

    /** Adds a surah to the plan, one passage per page of the mushaf. New passages are due at once. */
    suspend fun addSurah(surah: Int, mushafId: MushafId = MushafId.HAFS_MADINAH_1422) {
        val info = quran.surah(surah) ?: return
        val today = time.today()
        val first = info.firstAyahId
        val last = first + info.ayahCount - 1
        val cards = mushaf.pages(mushafId)
            .filter { it.lastAyahId >= first && it.firstAyahId <= last }
            .map { page ->
                val from = maxOf(page.firstAyahId, first) - first + 1
                val to = minOf(page.lastAyahId, last) - first + 1
                MemoCardEntity(
                    surah = surah, fromAyah = from, toAyah = to, page = page.page,
                    intervalDays = 0, ease = 2.5f, reps = 0, lapses = 0,
                    dueDay = today, lastReviewDay = null, createdDay = today,
                )
            }
        dao.insertCards(cards)
    }

    suspend fun removeSurah(surah: Int) {
        dao.deleteSurah(surah)
        dao.deleteOrphanReviews()
    }

    suspend fun due(): List<MemoCard> = dao.due(time.today()).map { it.toModel() }

    /** Records how well a passage was recalled and schedules its next review. */
    suspend fun review(cardId: Long, recall: Recall) {
        val card = dao.card(cardId) ?: return
        val today = time.today()
        val next = SpacedRepetition.review(card.toModel().state, recall, today)
        dao.update(
            card.copy(
                intervalDays = next.intervalDays, ease = next.ease, reps = next.reps, lapses = next.lapses,
                dueDay = next.dueDay, lastReviewDay = today,
            ),
        )
        dao.insertReview(MemoReviewEntity(cardId = cardId, day = today, grade = recall.ordinal))
    }

    suspend fun reviewsToday(): Int = dao.reviewsOn(time.today())

    /** The displayed text of a passage's ayat. */
    suspend fun ayat(card: MemoCard): List<com.mfouad.almushaf.core.model.Ayah> {
        val first = (quran.surah(card.surah) ?: return emptyList()).firstAyahId + card.fromAyah - 1
        return quran.ayahRange(first, first + card.ayahCount - 1)
    }

    /** Builds self-test questions from the passages in the plan. */
    suspend fun quiz(count: Int = 10, random: Random = Random.Default): List<QuizQuestion> {
        val cards = dao.cards().map { it.toModel() }
        if (cards.isEmpty()) return emptyList()
        val questions = ArrayList<QuizQuestion>()
        var attempts = 0
        while (questions.size < count && attempts < count * 6) {
            attempts++
            val card = cards[random.nextInt(cards.size)]
            val surah = quran.surah(card.surah) ?: continue
            val ayah = card.fromAyah + random.nextInt(card.ayahCount)
            val key = AyahKey(card.surah, ayah)
            val id = surah.firstAyahId + ayah - 1
            when (random.nextInt(3)) {
                0 -> {
                    val words = quran.words(id)
                    if (words.size < 4) continue
                    val shown = (words.size / 3).coerceIn(2, 4)
                    questions += QuizQuestion.CompleteAyah(key, words.take(shown), words.drop(shown))
                }
                1 -> {
                    if (ayah >= surah.ayahCount) continue
                    val pair = quran.ayahRange(id, id + 1)
                    if (pair.size < 2) continue
                    questions += QuizQuestion.WhatComesNext(key, pair[0].text, pair[1].text, pair[1].key)
                }
                else -> {
                    val size = minOf(4, card.toAyah - ayah + 1)
                    if (size < 3) continue
                    val texts = quran.ayahRange(id, id + size - 1).map { it.text }
                    var order = texts.indices.shuffled(random)
                    if (order == texts.indices.toList()) order = order.reversed()
                    questions += QuizQuestion.OrderAyat(key, texts, order)
                }
            }
        }
        return questions
    }

    private fun MemoCardEntity.toModel() = MemoCard(
        id, surah, fromAyah, toAyah, page, ReviewState(intervalDays, ease, reps, lapses, dueDay), lastReviewDay,
    )
}
