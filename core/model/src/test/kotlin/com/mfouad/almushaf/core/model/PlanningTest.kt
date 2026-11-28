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

class NightScheduleTest {
    private val evening = 20 * 60
    private val morning = 6 * 60

    @Test fun nightWrapsPastMidnight() {
        assertThat(NightSchedule.isNight(22 * 60, evening, morning)).isTrue()
        assertThat(NightSchedule.isNight(2 * 60, evening, morning)).isTrue()
        assertThat(NightSchedule.isNight(evening, evening, morning)).isTrue()
        assertThat(NightSchedule.isNight(morning, evening, morning)).isFalse()
        assertThat(NightSchedule.isNight(12 * 60, evening, morning)).isFalse()
    }

    @Test fun periodWithinOneDayAndEmptyPeriod() {
        assertThat(NightSchedule.isNight(3 * 60, 60, 5 * 60)).isTrue()
        assertThat(NightSchedule.isNight(6 * 60, 60, 5 * 60)).isFalse()
        assertThat(NightSchedule.isNight(100, 300, 300)).isFalse()
    }

    @Test fun knowsWhenTheThemeNextChanges() {
        assertThat(NightSchedule.minutesToNextChange(19 * 60 + 30, evening, morning)).isEqualTo(30)
        assertThat(NightSchedule.minutesToNextChange(23 * 60, evening, morning)).isEqualTo(7 * 60)
        assertThat(NightSchedule.minutesToNextChange(evening, evening, morning)).isEqualTo(10 * 60)
    }

    @Test fun scheduleOverridesTheThemeOnlyWhenOn() {
        val off = UserPreferences(themeMode = ThemeMode.SEPIA)
        assertThat(off.themeAt(23 * 60)).isEqualTo(ThemeMode.SEPIA)
        val on = off.copy(nightSchedule = true)
        assertThat(on.themeAt(23 * 60)).isEqualTo(ThemeMode.DARK)
        assertThat(on.themeAt(12 * 60)).isEqualTo(ThemeMode.SEPIA)
        assertThat(UserPreferences(themeMode = ThemeMode.SYSTEM, nightSchedule = true).themeAt(12 * 60)).isEqualTo(ThemeMode.LIGHT)
    }
}

class AutoScrollTest {
    @Test fun hasAtLeastTenEvenlySpacedLevels() {
        assertThat(AutoScrollSpeed.MAX_LEVEL - AutoScrollSpeed.MIN_LEVEL + 1).isAtLeast(10)
        val speeds = (AutoScrollSpeed.MIN_LEVEL..AutoScrollSpeed.MAX_LEVEL).map(AutoScrollSpeed::dpPerSecond)
        assertThat(speeds).isInStrictOrder()
        assertThat(speeds.first()).isWithin(0.01f).of(5f)
        assertThat(speeds.last()).isWithin(0.5f).of(90f)
        // Each step is the same proportion faster.
        val ratios = speeds.zipWithNext { a, b -> b / a }
        assertThat(ratios.max() - ratios.min()).isLessThan(0.001f)
        // Fine control where it matters: the slowest steps differ by little more than a dp per second.
        assertThat(speeds[1] - speeds[0]).isLessThan(1.5f)
    }

    @Test fun speedStaysWithinRange() {
        assertThat(AutoScrollSpeed.faster(AutoScrollSpeed.MAX_LEVEL)).isEqualTo(AutoScrollSpeed.MAX_LEVEL)
        assertThat(AutoScrollSpeed.slower(AutoScrollSpeed.MIN_LEVEL)).isEqualTo(AutoScrollSpeed.MIN_LEVEL)
        assertThat(AutoScrollSpeed.faster(4)).isEqualTo(5)
        assertThat(AutoScrollSpeed.dpPerSecond(99)).isEqualTo(AutoScrollSpeed.dpPerSecond(AutoScrollSpeed.MAX_LEVEL))
        assertThat(AutoScrollSpeed.DEFAULT_LEVEL).isIn(AutoScrollSpeed.MIN_LEVEL..AutoScrollSpeed.MAX_LEVEL)
    }

    @Test fun touchHoldsAndLiftingResumesAfterADelay() {
        var s = AutoScrollState().toggled()
        assertThat(s.isMoving(0)).isTrue()
        s = s.touchDown()
        assertThat(s.isMoving(500)).isFalse()
        s = s.touchUp(now = 1000)
        assertThat(s.isMoving(1000 + AutoScrollState.RESUME_DELAY_MS - 1)).isFalse()
        assertThat(s.isMoving(1000 + AutoScrollState.RESUME_DELAY_MS)).isTrue()
    }

    @Test fun stopsAtSurahEndUntilContinuedAndTogglesOffCleanly() {
        var s = AutoScrollState().toggled().reachedSurahEnd()
        assertThat(s.isMoving(0)).isFalse()
        s = s.continued()
        assertThat(s.isMoving(0)).isTrue()
        s = s.toggled()
        assertThat(s).isEqualTo(AutoScrollState())
        // Touches while off change nothing.
        assertThat(AutoScrollState().touchDown().touchUp(5)).isEqualTo(AutoScrollState())
    }

    @Test fun frameStepScalesWithSpeedDensityAndTime() {
        val slow = AutoScrollMath.step(1, density = 2f, frameMs = 16)
        assertThat(slow).isWithin(0.001f).of(5f * 2f * 0.016f)
        assertThat(AutoScrollMath.step(10, 2f, 16)).isGreaterThan(slow)
        // A long stall (e.g. app paused) must not make the text jump.
        assertThat(AutoScrollMath.step(1, 2f, 5000)).isEqualTo(AutoScrollMath.step(1, 2f, 100))
    }

    @Test fun followingARecitationTracksItsProgressThroughTheAyah() {
        assertThat(AutoScrollMath.followOffset(400, positionMs = 1000, fromMs = 1000, toMs = 5000)).isEqualTo(0f)
        assertThat(AutoScrollMath.followOffset(400, 3000, 1000, 5000)).isEqualTo(200f)
        assertThat(AutoScrollMath.followOffset(400, 9000, 1000, 5000)).isEqualTo(400f)
        assertThat(AutoScrollMath.followOffset(400, 3000, 5000, 5000)).isEqualTo(0f)
    }
}

class WatchRulesTest {
    @org.junit.Test fun watchedFromNinetyPercentAndNeverWithoutADuration() {
        org.junit.Assert.assertFalse(WatchRules.isWatched(899, 1000))
        org.junit.Assert.assertTrue(WatchRules.isWatched(900, 1000))
        org.junit.Assert.assertTrue(WatchRules.isWatched(1000, 1000))
        org.junit.Assert.assertFalse(WatchRules.isWatched(500, 0))
    }

    @org.junit.Test fun resumesWhereItStoppedOrFromTheStartWhenFinished() {
        org.junit.Assert.assertEquals(420L, WatchRules.resumeAt(420, 1000))
        org.junit.Assert.assertEquals(0L, WatchRules.resumeAt(950, 1000))
        org.junit.Assert.assertEquals(0L, WatchRules.resumeAt(-5, 1000))
    }

    @org.junit.Test fun positionIsSavedEveryFewSecondsAndAfterASeek() {
        org.junit.Assert.assertFalse(WatchRules.shouldSave(10_000, 14_999))
        org.junit.Assert.assertTrue(WatchRules.shouldSave(10_000, 15_000))
        // A seek backwards is a change worth saving too.
        org.junit.Assert.assertTrue(WatchRules.shouldSave(60_000, 5_000))
    }
}
