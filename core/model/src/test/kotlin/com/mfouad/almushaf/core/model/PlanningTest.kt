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

class PlansTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day)

    /** Umm al-Qura dates used as fixtures: 1 Ramadan 1446 = 1 March 2025 (29 days), 1447 = 18 February 2026 (30 days). */
    private val calendar: (Int) -> Pair<java.time.LocalDate, Int> = { year ->
        when (year) {
            1446 -> d(2025, 3, 1) to 29
            1447 -> d(2026, 2, 18) to 30
            1448 -> d(2027, 2, 8) to 30
            else -> d(2028, 1, 28).plusDays((year - 1449) * 354L) to 30
        }
    }
    private val yearOf: (java.time.LocalDate) -> Int = { date ->
        when {
            date.isBefore(d(2025, 6, 27)) -> 1446
            date.isBefore(d(2026, 6, 17)) -> 1447
            date.isBefore(d(2027, 6, 7)) -> 1448
            else -> 1449
        }
    }
    private fun period(today: java.time.LocalDate, adjust: Int = 0) = RamadanPlanner.period(today, adjust, yearOf, calendar)

    @org.junit.Test fun beforeRamadanTheNextOneIsChosenAndItStartsOnItsFirstDay() {
        val p = period(d(2026, 1, 10))
        org.junit.Assert.assertEquals(1447, p.hijriYear)
        org.junit.Assert.assertEquals(d(2026, 2, 18), p.firstDay)
        org.junit.Assert.assertEquals(d(2026, 3, 19), p.lastDay)
        org.junit.Assert.assertEquals(d(2026, 2, 18), RamadanPlanner.startDay(p, d(2026, 1, 10)))
        org.junit.Assert.assertEquals(30, RamadanPlanner.goalDays(p, d(2026, 1, 10), RamadanPace.ONE_KHATMAH, 0))
        org.junit.Assert.assertEquals(15, RamadanPlanner.goalDays(p, d(2026, 1, 10), RamadanPace.TWO_KHATMAT, 0))
        org.junit.Assert.assertEquals(10, RamadanPlanner.goalDays(p, d(2026, 1, 10), RamadanPace.CUSTOM, 10))
    }

    @org.junit.Test fun duringRamadanItStartsTodayAndTheRemainingDaysAreTheGoal() {
        val today = d(2026, 2, 27) // the 10th
        val p = period(today)
        org.junit.Assert.assertTrue(today in p)
        org.junit.Assert.assertEquals(10, p.dayNumber(today))
        org.junit.Assert.assertEquals(today, RamadanPlanner.startDay(p, today))
        // 21 days are left including today: one khatmah must fit in them.
        org.junit.Assert.assertEquals(21, RamadanPlanner.goalDays(p, today, RamadanPace.ONE_KHATMAH, 0))
        org.junit.Assert.assertEquals(11, RamadanPlanner.goalDays(p, today, RamadanPace.TWO_KHATMAT, 0))
        // The last day still gives one day.
        org.junit.Assert.assertEquals(1, RamadanPlanner.goalDays(p, p.lastDay, RamadanPace.ONE_KHATMAH, 0))
    }

    @org.junit.Test fun afterRamadanTheFollowingYearIsChosen() {
        org.junit.Assert.assertEquals(1448, period(d(2026, 3, 20)).hijriYear)
        org.junit.Assert.assertEquals(1447, period(d(2026, 3, 19)).hijriYear)
        // Shortly after the Hijri new year the coming Ramadan is that new year's.
        org.junit.Assert.assertEquals(1448, period(d(2026, 7, 1)).hijriYear)
    }

    @org.junit.Test fun moonSightingMovesTheMonthByOneDayEitherWay() {
        org.junit.Assert.assertEquals(d(2026, 2, 19), period(d(2026, 1, 1), +1).firstDay)
        org.junit.Assert.assertEquals(d(2026, 2, 17), period(d(2026, 1, 1), -1).firstDay)
        org.junit.Assert.assertEquals(d(2026, 2, 19), period(d(2026, 1, 1), +5).firstDay)
        // With the month a day later, 18 February is still before Ramadan.
        org.junit.Assert.assertFalse(d(2026, 2, 18) in period(d(2026, 2, 18), +1))
        // A 29-day month keeps its length when shifted.
        org.junit.Assert.assertEquals(29, period(d(2025, 2, 1), +1).lengthDays)
    }

    private fun plan(rhythm: PlanRhythm, weekday: java.time.DayOfWeek? = null) = PlanDefinition(
        "p", PlanKind.RECITATION, rhythm, "", "", "", "", listOf(PlanSegment(AyahKey(18, 1), AyahKey(18, 110))), weekday, listOf(540),
    )

    @org.junit.Test fun weeklyPlanIsDueOnItsDayAndRemindedOnlyThen() {
        val kahf = plan(PlanRhythm.WEEKLY, java.time.DayOfWeek.FRIDAY)
        org.junit.Assert.assertTrue(PlanSchedule.isDue(kahf, d(2026, 11, 27))) // a Friday
        org.junit.Assert.assertFalse(PlanSchedule.isDue(kahf, d(2026, 11, 28)))
        org.junit.Assert.assertEquals(setOf(java.time.DayOfWeek.FRIDAY), PlanSchedule.reminderDays(kahf))
        org.junit.Assert.assertEquals(d(2026, 11, 27), PlanSchedule.lastDueOnOrBefore(kahf, d(2026, 12, 3)))
        org.junit.Assert.assertEquals(d(2026, 11, 20), PlanSchedule.previousDue(kahf, d(2026, 11, 27)))
        // The reminder system rings it at the chosen time on the next Friday.
        val reminder = Reminder(1, ReminderType.PLAN, 9, 0, PlanSchedule.reminderDays(kahf), true, planId = "p")
        org.junit.Assert.assertEquals(
            java.time.LocalDateTime.of(2026, 12, 4, 9, 0),
            ReminderSchedule.next(reminder, java.time.LocalDateTime.of(2026, 11, 27, 9, 0)),
        )
    }

    @org.junit.Test fun nightlyPlanIsDueEveryDayAndRingsTonightOrTomorrow() {
        val mulk = plan(PlanRhythm.DAILY)
        org.junit.Assert.assertEquals(7, PlanSchedule.reminderDays(mulk).size)
        val reminder = Reminder(2, ReminderType.PLAN, 22, 0, PlanSchedule.reminderDays(mulk), true, planId = "p")
        org.junit.Assert.assertEquals(java.time.LocalDateTime.of(2026, 11, 28, 22, 0), ReminderSchedule.next(reminder, java.time.LocalDateTime.of(2026, 11, 28, 21, 59)))
        org.junit.Assert.assertEquals(java.time.LocalDateTime.of(2026, 11, 29, 22, 0), ReminderSchedule.next(reminder, java.time.LocalDateTime.of(2026, 11, 28, 22, 0)))
        // Paused or removed: it does not ring.
        org.junit.Assert.assertNull(ReminderSchedule.next(reminder.copy(enabled = false), java.time.LocalDateTime.of(2026, 11, 28, 21, 0)))
    }

    @org.junit.Test fun streakCountsConsecutiveDueDaysAndTodayStillHasTime() {
        val daily = plan(PlanRhythm.DAILY)
        val today = d(2026, 11, 28)
        fun days(vararg back: Long) = back.map { today.toEpochDay() - it }.toSet()
        org.junit.Assert.assertEquals(0, PlanProgress.streak(daily, emptySet(), today))
        org.junit.Assert.assertEquals(3, PlanProgress.streak(daily, days(0, 1, 2), today))
        // Not done yet today: yesterday's run still stands.
        org.junit.Assert.assertEquals(2, PlanProgress.streak(daily, days(1, 2), today))
        // A missed day ends it.
        org.junit.Assert.assertEquals(0, PlanProgress.streak(daily, days(2, 3), today))
        org.junit.Assert.assertEquals(1, PlanProgress.streak(daily, days(0, 2, 3), today))

        val kahf = plan(PlanRhythm.WEEKLY, java.time.DayOfWeek.FRIDAY)
        val saturday = d(2026, 11, 28)
        val fridays = listOf(d(2026, 11, 27), d(2026, 11, 20), d(2026, 11, 13)).map { it.toEpochDay() }.toSet()
        org.junit.Assert.assertEquals(3, PlanProgress.streak(kahf, fridays, saturday))
        // Missing last Friday breaks it, even on a Saturday.
        org.junit.Assert.assertEquals(0, PlanProgress.streak(kahf, fridays - d(2026, 11, 27).toEpochDay(), saturday))
        // On a Friday not yet done, the earlier Fridays still count.
        org.junit.Assert.assertEquals(2, PlanProgress.streak(kahf, fridays - d(2026, 11, 27).toEpochDay(), d(2026, 11, 27)))
    }

    @org.junit.Test fun completionRules() {
        org.junit.Assert.assertTrue(PlanProgress.readingComplete(setOf(293, 294, 295), setOf(292, 293, 294, 295, 296)))
        org.junit.Assert.assertFalse(PlanProgress.readingComplete(setOf(293, 294, 295), setOf(293, 295)))
        org.junit.Assert.assertFalse(PlanProgress.readingComplete(emptySet(), setOf(1)))
        org.junit.Assert.assertTrue(PlanProgress.listeningComplete(4, 4))
        org.junit.Assert.assertFalse(PlanProgress.listeningComplete(3, 4))
        org.junit.Assert.assertFalse(PlanProgress.listeningComplete(0, 0))
    }

    @org.junit.Test fun theUsersRepeatCountAppliesOnlyToSegmentsThatRepeat() {
        val set = plan(PlanRhythm.DAILY).copy(
            segments = listOf(PlanSegment(AyahKey(2, 255), AyahKey(2, 255), 1), PlanSegment(AyahKey(112, 1), AyahKey(112, 4), 3)),
        )
        val state = PlanState("p", true, false, 0, listOf(360), repeatOverride = 1)
        org.junit.Assert.assertEquals(listOf(1, 1), PlanProgress.playlist(set, state).map { it.repeat })
        org.junit.Assert.assertEquals(listOf(1, 3), PlanProgress.playlist(set, null).map { it.repeat })
        org.junit.Assert.assertEquals(listOf(1, 7), PlanProgress.playlist(set, state.copy(repeatOverride = 7)).map { it.repeat })
    }
}
