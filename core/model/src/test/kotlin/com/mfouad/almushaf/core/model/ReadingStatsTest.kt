package com.mfouad.almushaf.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReadingStatsTest {
    private fun day(day: Long, minutes: Int, pages: Int = 0) = ReadingDay(day, minutes * 60, pages)

    @Test fun nothingOnRecordGivesAnEmptySummary() {
        val s = ReadingStats.summarise(emptyList(), today = 100, goalMinutes = 10)
        assertThat(s.hasAnyReading).isFalse()
        assertThat(s.streak).isEqualTo(0)
        assertThat(s.week).hasSize(7)
        assertThat(s.week.last().day).isEqualTo(100)
        assertThat(s.month).hasSize(30)
        assertThat(s.best).isNull()
        assertThat(s.goalFraction).isEqualTo(0f)
    }

    @Test fun streakCountsDaysInARowEndingToday() {
        val s = ReadingStats.summarise(listOf(day(98, 5), day(99, 5), day(100, 5)), today = 100, goalMinutes = 0)
        assertThat(s.streak).isEqualTo(3)
        assertThat(s.longestStreak).isEqualTo(3)
    }

    @Test fun todayNotReadYetDoesNotBreakTheStreak() {
        val s = ReadingStats.summarise(listOf(day(98, 5), day(99, 5)), today = 100, goalMinutes = 0)
        assertThat(s.streak).isEqualTo(2)
    }

    @Test fun aMissedDayEndsTheStreakButTheLongestIsKept() {
        val days = listOf(day(90, 5), day(91, 5), day(92, 5), day(93, 5), day(99, 5), day(100, 5))
        val s = ReadingStats.summarise(days, today = 100, goalMinutes = 0)
        assertThat(s.streak).isEqualTo(2)
        assertThat(s.longestStreak).isEqualTo(4)
        assertThat(s.totalDays).isEqualTo(6)
    }

    @Test fun aFewSecondsDoNotMakeADayCount() {
        val s = ReadingStats.summarise(listOf(ReadingDay(99, 30), ReadingDay(100, 59)), today = 100, goalMinutes = 0)
        assertThat(s.streak).isEqualTo(0)
        assertThat(s.activeDaysThisWeek).isEqualTo(0)
        assertThat(s.best).isNull()
        // The seconds themselves are still on record.
        assertThat(s.totalSeconds).isEqualTo(89)
    }

    @Test fun weekAndMonthAreFilledWithEmptyDaysAndSummed() {
        val days = listOf(day(60, 30), day(92, 20), day(94, 10, pages = 4), day(100, 12, pages = 6))
        val s = ReadingStats.summarise(days, today = 100, goalMinutes = 10)
        assertThat(s.week.map { it.day }).containsExactly(94L, 95L, 96L, 97L, 98L, 99L, 100L).inOrder()
        assertThat(s.weekSeconds).isEqualTo(22 * 60)
        assertThat(s.previousWeekSeconds).isEqualTo(20 * 60)
        assertThat(s.monthSeconds).isEqualTo(42 * 60)
        assertThat(s.weekPages).isEqualTo(10)
        assertThat(s.activeDaysThisWeek).isEqualTo(2)
        assertThat(s.weekAverageSeconds).isEqualTo(22 * 60 / 7)
        assertThat(s.best?.day).isEqualTo(60)
        assertThat(s.totalSeconds).isEqualTo(72L * 60)
    }

    @Test fun goalProgressStopsAtFull() {
        val half = ReadingStats.summarise(listOf(day(100, 5)), today = 100, goalMinutes = 10)
        assertThat(half.goalFraction).isEqualTo(0.5f)
        assertThat(half.goalMet).isFalse()
        val over = ReadingStats.summarise(listOf(day(100, 25)), today = 100, goalMinutes = 10)
        assertThat(over.goalFraction).isEqualTo(1f)
        assertThat(over.goalMet).isTrue()
    }

    @Test fun daysAfterTodayAreIgnored() {
        val s = ReadingStats.summarise(listOf(day(101, 50)), today = 100, goalMinutes = 0)
        assertThat(s.hasAnyReading).isFalse()
    }
}

class ReadingClockTest {
    @Test fun countsTimeBetweenTicksWhileSomeoneIsReading() {
        val clock = ReadingClock()
        clock.activity(1_000)
        assertThat(clock.tick(11_000)).isEqualTo(10)
        assertThat(clock.tick(21_000)).isEqualTo(10)
    }

    @Test fun nothingCountsBeforeTheReaderIsOpened() {
        assertThat(ReadingClock().tick(50_000)).isEqualTo(0)
    }

    @Test fun stopsCountingWhenLeftAloneAndStartsAgainOnATouch() {
        val clock = ReadingClock(idleLimitMs = 60_000)
        clock.activity(0)
        var counted = 0
        var now = 0L
        repeat(12) {
            now += 10_000
            counted += clock.tick(now)
        }
        // One minute counted, the second minute not.
        assertThat(counted).isEqualTo(60)
        clock.activity(now)
        assertThat(clock.tick(now + 10_000)).isEqualTo(10)
    }

    @Test fun timeAwayFromTheReaderIsNotCounted() {
        val clock = ReadingClock()
        clock.activity(0)
        assertThat(clock.tick(10_000)).isEqualTo(10)
        clock.pause()
        assertThat(clock.tick(20_000)).isEqualTo(0)
        // Back an hour later.
        clock.activity(3_600_000)
        assertThat(clock.tick(3_610_000)).isEqualTo(10)
    }

    @Test fun aGapLongerThanATickShouldBeIsNotCounted() {
        val clock = ReadingClock()
        clock.activity(0)
        // The device slept between two ticks.
        assertThat(clock.tick(200_000)).isEqualTo(0)
    }
}
