package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.UserDatabase
import com.mfouad.almushaf.core.model.Recall
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

internal class FakeTime(var date: LocalDate = LocalDate.of(2026, 3, 1)) : TimeSource {
    override fun now(): LocalDateTime = date.atTime(9, 0)
    fun advance(days: Long) {
        date = date.plusDays(days)
    }
}

@RunWith(AndroidJUnit4::class)
class KhatmahRepositoryTest {
    private lateinit var db: UserDatabase
    private lateinit var repo: KhatmahRepository
    private val time = FakeTime()

    @Before fun setUp() {
        db = TestDatabases.inMemoryUserDb()
        repo = KhatmahRepository(db.khatmahDao(), time)
    }

    @After fun tearDown() = db.close()

    @Test fun readingTodaysPortionAdvancesTheKhatmahAndBuildsAStreak() = runTest {
        val id = repo.create("Monthly", goalDays = 30)
        var s = repo.status(id)!!
        assertThat(s.portion.fromPage).isEqualTo(1)
        assertThat(s.portion.toPage).isEqualTo(21)

        repo.markPortionDone(id)
        s = repo.status(id)!!
        assertThat(s.khatmah.currentPage).isEqualTo(22)
        assertThat(s.portion.doneToday).isTrue()
        assertThat(s.pagesReadToday).isEqualTo(21)
        assertThat(s.streak).isEqualTo(1)

        time.advance(1)
        s = repo.status(id)!!
        assertThat(s.portion.fromPage).isEqualTo(22)
        assertThat(s.streak).isEqualTo(1)
        repo.markPortionDone(id)
        assertThat(repo.status(id)!!.streak).isEqualTo(2)
    }

    @Test fun missedDaysBreakTheStreakAndRaiseTheDailyAmount() = runTest {
        val id = repo.create("Monthly", goalDays = 30)
        repo.markPortionDone(id)
        time.advance(5)
        val s = repo.status(id)!!
        assertThat(s.streak).isEqualTo(0)
        assertThat(s.portion.pagesBehind).isEqualTo(84)
        assertThat(s.portion.pagesToday).isGreaterThan(21)
    }

    @Test fun partialReadingAndUndo() = runTest {
        val id = repo.create("Monthly", goalDays = 30)
        repo.markReadTo(id, 5)
        assertThat(repo.status(id)!!.portion.fromPage).isEqualTo(6)
        assertThat(repo.status(id)!!.portion.pagesToday).isEqualTo(16)
        repo.undoLast(id)
        assertThat(repo.status(id)!!.khatmah.currentPage).isEqualTo(1)
        assertThat(repo.status(id)!!.pagesReadToday).isEqualTo(0)
        // Going backwards is ignored.
        repo.markReadTo(id, 10)
        repo.markReadTo(id, 3)
        assertThat(repo.status(id)!!.khatmah.currentPage).isEqualTo(11)
    }

    @Test fun finishingMovesTheKhatmahToHistory() = runTest {
        val id = repo.create("One sitting", goalDays = 1)
        repo.markReadTo(id, 604)
        val s = repo.status(id)!!
        assertThat(s.khatmah.finished).isTrue()
        assertThat(s.khatmah.completedDay).isEqualTo(time.today())
        assertThat(repo.current()).isNull()
        val second = repo.create("Next", goalDays = 60)
        val all = repo.all.first()
        assertThat(all.map { it.khatmah.id }).containsExactly(second, id).inOrder()
        repo.delete(id)
        assertThat(repo.all.first()).hasSize(1)
    }
}

@RunWith(AndroidJUnit4::class)
class MemorisationRepositoryTest {
    private lateinit var db: UserDatabase
    private lateinit var repo: MemorisationRepository
    private val time = FakeTime()

    @Before fun setUp() {
        db = TestDatabases.inMemoryUserDb()
        repo = MemorisationRepository(db.memorisationDao(), TestDatabases.quranRepository, TestDatabases.mushafRepository, time)
    }

    @After fun tearDown() = db.close()

    @Test fun addingASurahCreatesOnePassagePerPage() = runTest {
        // Al-Mulk: 30 ayat over pages 562-564.
        repo.addSurah(67)
        val cards = repo.overview.first().cards
        assertThat(cards.map { it.page }).containsExactly(562, 563, 564).inOrder()
        assertThat(cards.first().fromAyah).isEqualTo(1)
        assertThat(cards.last().toAyah).isEqualTo(30)
        assertThat(cards.sumOf { it.ayahCount }).isEqualTo(30)
        // Adding again changes nothing.
        repo.addSurah(67)
        assertThat(repo.overview.first().cards).hasSize(3)
        assertThat(repo.due()).hasSize(3)
    }

    @Test fun reviewingSchedulesTheNextReviewAndTracksProgress() = runTest {
        repo.addSurah(112)
        val card = repo.due().single()
        repo.review(card.id, Recall.GOOD)
        assertThat(repo.due()).isEmpty()
        assertThat(repo.reviewsToday()).isEqualTo(1)
        time.advance(1)
        assertThat(repo.due()).hasSize(1)

        // Review it well until it counts as solid.
        repeat(8) {
            val due = repo.due()
            if (due.isNotEmpty()) repo.review(due.single().id, Recall.EASY)
            time.advance(60)
        }
        val overview = repo.overview.first()
        val progress = overview.surahs.single()
        assertThat(progress.surah).isEqualTo(112)
        assertThat(progress.solidAyat).isEqualTo(4)
        assertThat(progress.fraction).isEqualTo(1f)
        assertThat(overview.juzProgress[29]).isGreaterThan(0f)
        assertThat(overview.juzProgress[0]).isEqualTo(0f)
    }

    @Test fun forgottenPassagesBecomeWeak() = runTest {
        repo.addSurah(112)
        val id = repo.due().single().id
        repeat(3) {
            repo.review(id, Recall.GOOD)
            repo.review(id, Recall.AGAIN)
        }
        assertThat(repo.overview.first().weak.map { it.id }).containsExactly(id)
        repo.removeSurah(112)
        assertThat(repo.overview.first().cards).isEmpty()
    }

    @Test fun quizQuestionsAreBuiltFromPlannedPassagesWithRealText() = runTest {
        assertThat(repo.quiz()).isEmpty()
        repo.addSurah(67)
        val questions = repo.quiz(count = 12, random = Random(7))
        assertThat(questions).isNotEmpty()
        assertThat(questions.all { it.key.surah == 67 }).isTrue()
        for (q in questions) {
            when (q) {
                is QuizQuestion.CompleteAyah -> {
                    val id = TestDatabases.quranRepository.ayahId(q.key)!!
                    assertThat(q.shown + q.hidden).isEqualTo(TestDatabases.quranRepository.words(id))
                    assertThat(q.hidden).isNotEmpty()
                }
                is QuizQuestion.WhatComesNext -> {
                    assertThat(q.answerKey.ayah).isEqualTo(q.key.ayah + 1)
                    assertThat(q.answer).isEqualTo(TestDatabases.quranRepository.ayah(q.answerKey)!!.text)
                }
                is QuizQuestion.OrderAyat -> {
                    assertThat(q.shuffled.sorted()).isEqualTo(q.ayat.indices.toList())
                    assertThat(q.shuffled).isNotEqualTo(q.ayat.indices.toList())
                }
            }
        }
    }
}
