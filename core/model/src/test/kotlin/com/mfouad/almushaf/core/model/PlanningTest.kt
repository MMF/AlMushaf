package com.mfouad.almushaf.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class KhatmahPlannerTest {
    private fun khatmah(current: Int, goalDays: Int = 30, start: Long = 100) =
        Khatmah(1, "Ramadan", startDay = start, goalDays = goalDays, startPage = 1, endPage = 604, currentPage = current)

    @Test fun thirtyDayKhatmahAsksForAboutAJuzADay() {
        val p = KhatmahPlanner.portion(khatmah(current = 1), today = 100, pagesReadToday = 0)
        assertThat(p.fromPage).isEqualTo(1)
        assertThat(p.toPage).isEqualTo(21)
        assertThat(p.pagesToday).isEqualTo(21)
        assertThat(p.pagesBehind).isEqualTo(0)
        assertThat(p.daysLeft).isEqualTo(30)
        assertThat(p.doneToday).isFalse()
    }

    @Test fun partOfTodayReadLeavesTheRest() {
        val p = KhatmahPlanner.portion(khatmah(current = 11), today = 100, pagesReadToday = 10)
        assertThat(p.fromPage).isEqualTo(11)
        assertThat(p.toPage).isEqualTo(21)
        assertThat(p.pagesToday).isEqualTo(11)
    }

    @Test fun todayIsDoneOnceThePortionIsRead() {
        val p = KhatmahPlanner.portion(khatmah(current = 22), today = 100, pagesReadToday = 21)
        assertThat(p.doneToday).isTrue()
        assertThat(p.pagesToday).isEqualTo(0)
        assertThat(p.fromPage).isNull()
    }

    @Test fun fallingBehindSpreadsTheCatchUpOverTheRemainingDays() {
        // Day 11 (ten days gone), only 100 pages read instead of 210.
        val p = KhatmahPlanner.portion(khatmah(current = 101), today = 110, pagesReadToday = 0)
        assertThat(p.pagesBehind).isEqualTo(110)
        assertThat(p.daysLeft).isEqualTo(20)
        // 504 pages over 20 days = 26 a day, not 21, and not 131 in one go.
        assertThat(p.pagesToday).isEqualTo(26)
        assertThat(p.fromPage).isEqualTo(101)
        assertThat(p.toPage).isEqualTo(126)
    }

    @Test fun beingAheadKeepsTheOriginalPace() {
        val p = KhatmahPlanner.portion(khatmah(current = 301), today = 105, pagesReadToday = 0)
        assertThat(p.pagesBehind).isEqualTo(0)
        assertThat(p.pagesToday).isEqualTo(21)
    }

    @Test fun afterTheGoalDateEverythingLeftIsDue() {
        val p = KhatmahPlanner.portion(khatmah(current = 595), today = 140, pagesReadToday = 0)
        assertThat(p.daysLeft).isEqualTo(0)
        assertThat(p.fromPage).isEqualTo(595)
        assertThat(p.toPage).isEqualTo(604)
    }

    @Test fun lastDayNeverRunsPastTheEnd() {
        val p = KhatmahPlanner.portion(khatmah(current = 600), today = 129, pagesReadToday = 0)
        assertThat(p.toPage).isEqualTo(604)
        assertThat(p.pagesToday).isEqualTo(5)
    }

    @Test fun finishedKhatmahHasNothingDue() {
        val k = khatmah(current = 605)
        assertThat(k.finished).isTrue()
        assertThat(k.fraction).isEqualTo(1f)
        assertThat(KhatmahPlanner.portion(k, 120, 0).doneToday).isTrue()
    }

    @Test fun paceConversions() {
        assertThat(KhatmahPlanner.daysFor(604, 20)).isEqualTo(31)
        assertThat(KhatmahPlanner.daysFor(604, 604)).isEqualTo(1)
        assertThat(KhatmahPlanner.basePace(khatmah(1, goalDays = 7))).isEqualTo(87)
    }

    @Test fun streakCountsConsecutiveDays() {
        assertThat(KhatmahPlanner.streak(setOf(8, 9, 10), today = 10)).isEqualTo(3)
        // Nothing read yet today: yesterday's streak still stands.
        assertThat(KhatmahPlanner.streak(setOf(8, 9), today = 10)).isEqualTo(2)
        assertThat(KhatmahPlanner.streak(setOf(5, 6, 8), today = 10)).isEqualTo(0)
        assertThat(KhatmahPlanner.streak(emptySet(), today = 10)).isEqualTo(0)
    }
}

class SpacedRepetitionTest {
    @Test fun newPassageComesBackTomorrowThenAfterThreeDays() {
        val first = SpacedRepetition.review(ReviewState(), Recall.GOOD, today = 10)
        assertThat(first.intervalDays).isEqualTo(1)
        assertThat(first.dueDay).isEqualTo(11)
        val second = SpacedRepetition.review(first, Recall.GOOD, today = 11)
        assertThat(second.intervalDays).isEqualTo(3)
        val third = SpacedRepetition.review(second, Recall.GOOD, today = 14)
        assertThat(third.intervalDays).isEqualTo(8)
        assertThat(third.dueDay).isEqualTo(22)
    }

    @Test fun forgettingResetsTheIntervalAndCountsALapse() {
        var s = ReviewState()
        repeat(4) { s = SpacedRepetition.review(s, Recall.GOOD, today = 10) }
        val before = s
        s = SpacedRepetition.review(s, Recall.AGAIN, today = 40)
        assertThat(s.intervalDays).isEqualTo(1)
        assertThat(s.dueDay).isEqualTo(41)
        assertThat(s.lapses).isEqualTo(1)
        assertThat(s.reps).isEqualTo(0)
        assertThat(s.ease).isLessThan(before.ease)
    }

    @Test fun failingABrandNewPassageIsNotALapse() {
        val s = SpacedRepetition.review(ReviewState(), Recall.AGAIN, today = 5)
        assertThat(s.lapses).isEqualTo(0)
        assertThat(s.dueDay).isEqualTo(6)
    }

    @Test fun easyGrowsFasterThanGoodAndHardSlower() {
        var base = ReviewState()
        repeat(3) { base = SpacedRepetition.review(base, Recall.GOOD, today = 0) }
        val hard = SpacedRepetition.review(base, Recall.HARD, 0).intervalDays
        val good = SpacedRepetition.review(base, Recall.GOOD, 0).intervalDays
        val easy = SpacedRepetition.review(base, Recall.EASY, 0).intervalDays
        assertThat(hard).isLessThan(good)
        assertThat(good).isLessThan(easy)
        assertThat(hard).isGreaterThan(base.intervalDays)
    }

    @Test fun intervalsAreCappedAndEaseHasAFloor() {
        var s = ReviewState()
        repeat(30) { s = SpacedRepetition.review(s, Recall.EASY, today = 0) }
        assertThat(s.intervalDays).isEqualTo(120)
        assertThat(s.isSolid).isTrue()
        var weak = ReviewState()
        repeat(20) { weak = SpacedRepetition.review(SpacedRepetition.review(weak, Recall.GOOD, 0), Recall.AGAIN, 0) }
        assertThat(weak.ease).isAtLeast(1.3f)
        assertThat(weak.isWeak).isTrue()
    }
}

class ReminderScheduleTest {
    private fun reminder(hour: Int, minute: Int, days: Set<DayOfWeek> = ReminderSchedule.EVERY_DAY, enabled: Boolean = true) =
        Reminder(1, ReminderType.WIRD, hour, minute, days, enabled)

    // 2026-11-27 is a Friday.
    private val fridayNoon = LocalDateTime.of(2026, 11, 27, 12, 0)

    @Test fun dailyReminderRingsLaterTodayOrTomorrow() {
        assertThat(ReminderSchedule.next(reminder(20, 30), fridayNoon)).isEqualTo(LocalDateTime.of(2026, 11, 27, 20, 30))
        assertThat(ReminderSchedule.next(reminder(6, 0), fridayNoon)).isEqualTo(LocalDateTime.of(2026, 11, 28, 6, 0))
        // Exactly now is not "after now": it rings tomorrow.
        assertThat(ReminderSchedule.next(reminder(12, 0), fridayNoon)).isEqualTo(LocalDateTime.of(2026, 11, 28, 12, 0))
    }

    @Test fun fridayReminderWaitsForNextFridayOnceTodaysTimeHasPassed() {
        val kahf = reminder(9, 0, setOf(DayOfWeek.FRIDAY))
        assertThat(ReminderSchedule.next(kahf, fridayNoon)).isEqualTo(LocalDateTime.of(2026, 12, 4, 9, 0))
        assertThat(ReminderSchedule.next(kahf, LocalDateTime.of(2026, 11, 27, 8, 0))).isEqualTo(LocalDateTime.of(2026, 11, 27, 9, 0))
        assertThat(ReminderSchedule.next(kahf, LocalDateTime.of(2026, 11, 23, 8, 0))!!.dayOfWeek).isEqualTo(DayOfWeek.FRIDAY)
    }

    @Test fun disabledOrDaylessReminderNeverRings() {
        assertThat(ReminderSchedule.next(reminder(9, 0, enabled = false), fridayNoon)).isNull()
        assertThat(ReminderSchedule.next(reminder(9, 0, days = emptySet()), fridayNoon)).isNull()
    }

    @Test fun dayMaskRoundTrips() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)
        assertThat(ReminderSchedule.fromMask(ReminderSchedule.toMask(days))).isEqualTo(days)
        assertThat(ReminderSchedule.toMask(ReminderSchedule.EVERY_DAY)).isEqualTo(127)
        assertThat(ReminderSchedule.fromMask(0)).isEmpty()
    }
}
