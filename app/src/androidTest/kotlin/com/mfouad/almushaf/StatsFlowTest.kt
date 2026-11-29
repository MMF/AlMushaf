package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.ReadingPageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class StatsFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private val today = LocalDate.now().toEpochDay()

    /** Four days in a row ending today (12 minutes today), and a longer day last week. */
    private fun seed() = runBlocking {
        val dao = state.entryPoint.readingStatsDao()
        dao.addSeconds(today, 12 * 60)
        dao.addSeconds(today - 1, 8 * 60)
        dao.addSeconds(today - 2, 20 * 60)
        dao.addSeconds(today - 3, 5 * 60)
        dao.addSeconds(today - 9, 45 * 60)
        for (page in 1..4) dao.addPage(ReadingPageEntity(today, page))
    }

    @Test fun homeCardOpensTheStatisticsWithTodayTheStreakAndTheChart() {
        seed()
        rule.scrollHomeTo("stats_card")
        // Twelve of the default ten minutes: the goal is met.
        rule.onNodeWithTag("stats_card").assertTextContains("12 of 10 min", substring = true)
        rule.onNodeWithTag("stats_card").assertTextContains("4 days in a row", substring = true)
        rule.clickTag("stats_card")
        rule.awaitTag("stats")
        rule.onNodeWithTag("stats_today_status", useUnmergedTree = true).assertTextContains("Today’s goal reached")
        rule.onNodeWithTag("stats_streak").assertTextContains("4 days")
        rule.onNodeWithTag("stats_goal_10").assertIsSelected()
        rule.onNodeWithTag("stats_chart").performScrollTo().assertIsDisplayed()
        // The chart opens on today's figure.
        rule.onNodeWithTag("stats_chart_readout").assertTextContains("12 min", substring = true)
        Screenshots.check(rule, "stats", compare = false)
        rule.onNodeWithTag("stats_totals").performScrollTo()
        Screenshots.check(rule, "stats_lower", compare = false)
    }

    @Test fun changingTheGoalChangesWhatIsLeftToday() {
        seed()
        rule.scrollHomeTo("stats_card")
        rule.clickTag("stats_card")
        rule.awaitTag("stats")
        rule.onNodeWithTag("stats_goal_20").performScrollTo()
        rule.clickTag("stats_goal_20")
        rule.onNodeWithTag("stats_goal_20").assertIsSelected()
        rule.onNodeWithTag("stats_today_status", useUnmergedTree = true).assertTextContains("8 min to today’s goal")
        assertThat(runBlocking { state.entryPoint.preferences().preferences.first().readingGoalMinutes }).isEqualTo(20)
    }

    @Test fun nothingRecordedShowsTheEmptyStateAndClearingReturnsToIt() {
        rule.scrollHomeTo("stats_card")
        rule.clickTag("stats_card")
        rule.awaitTag("stats_empty")
        assertThat(rule.exists("stats_chart")).isFalse()
        seed()
        rule.awaitTag("stats_chart")
        rule.onNodeWithTag("stats_clear").performScrollTo()
        rule.clickTag("stats_clear")
        rule.clickTag("stats_clear_confirm")
        rule.awaitTag("stats_empty")
        assertThat(runBlocking { state.entryPoint.readingStats().days.first() }).isEmpty()
    }

    @Test fun timeWithTheMushafOpenIsRecorded() {
        rule.openReader()
        // The reader counts in ten-second ticks of real time.
        rule.waitUntil(40_000) { runBlocking { state.entryPoint.readingStats().days.first() }.sumOf { it.seconds } >= 10 }
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("home")
        val before = runBlocking { state.entryPoint.readingStats().days.first() }.sumOf { it.seconds }
        // Away from the reader nothing more is added.
        Thread.sleep(13_000)
        val after = runBlocking { state.entryPoint.readingStats().days.first() }.sumOf { it.seconds }
        assertThat(after).isEqualTo(before)
        assertThat(runBlocking { state.entryPoint.readingStats().days.first() }.single().day).isEqualTo(today)
    }
}
