package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.model.DailyAyah
import com.mfouad.almushaf.widget.WidgetEntryPoint
import com.mfouad.almushaf.widget.updateAllWidgets
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Khatmah, memorisation, reminders and widgets. */
@RunWith(AndroidJUnit4::class)
class PlanningFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun aKhatmahGivesADailyPortionThatCanBeMarkedRead() {
        rule.awaitTag("home")
        rule.onNodeWithTag("home").performScrollToNode(androidx.compose.ui.test.hasTestTag("wird_card"))
        rule.clickTag("wird_card")
        rule.clickTag("khatmah_new")
        rule.awaitTag("khatmah_amount")
        rule.clickTag("khatmah_create")
        rule.awaitTag("khatmah_today")
        Screenshots.check(rule, "khatmah", compare = false)
        rule.clickTag("khatmah_mark_done")
        rule.awaitTag("khatmah_done_today")
        rule.onNodeWithTag("khatmah_streak").assertIsDisplayed()
        val khatmah = runBlocking { state.entryPoint.userDatabase().khatmahDao().latestActive() }!!
        // Thirty days: 21 pages on the first day.
        assertThat(khatmah.currentPage).isEqualTo(22)
    }

    @Test fun memorisationPlanReviewAndSelfTest() {
        rule.awaitTag("home")
        rule.onNodeWithTag("home").performScrollToNode(hasTestTag("memorize_card"))
        rule.clickTag("memorize_card")
        rule.clickTag("memo_add_first")
        rule.awaitTag("memo_surah_picker")
        // Al-Ikhlas is one passage.
        rule.onNodeWithTag("memo_surah_picker").performScrollToNode(hasTestTag("memo_pick_112"))
        rule.clickTag("memo_pick_112")
        rule.awaitTag("memo_due")
        rule.clickTag("memo_review")
        rule.awaitTag("review_reference")
        rule.clickTag("review_reveal")
        rule.awaitTag("review_text")
        Screenshots.check(rule, "memorise_review", compare = false)
        rule.clickTag("grade_GOOD")
        rule.awaitTag("session_finished")
        val card = runBlocking { state.entryPoint.userDatabase().memorisationDao().cards() }.single()
        assertThat(card.reps).isEqualTo(1)
        assertThat(card.intervalDays).isEqualTo(1)
    }

    @Test fun remindersCanBeAddedAndSwitchedOff() {
        rule.clickTag("nav_settings")
        rule.awaitTag("settings")
        rule.onNodeWithTag("settings").performScrollToNode(hasTestTag("settings_reminders"))
        rule.clickTag("settings_reminders")
        rule.clickTag("add_KAHF")
        rule.awaitTag("reminder_KAHF")
        rule.onNodeWithTag("reminder_KAHF").assertIsDisplayed()
        val saved = runBlocking { state.entryPoint.userDatabase().reminderDao().all() }.single()
        // Friday only: bit 4 of the day mask (Monday = bit 0).
        assertThat(saved.daysMask).isEqualTo(1 shl 4)
        assertThat(saved.enabled).isTrue()
        rule.clickTag("reminder_switch_KAHF")
        rule.waitUntil(TIMEOUT) { !runBlocking { state.entryPoint.userDatabase().reminderDao().all() }.single().enabled }
    }

    @Test fun memorisationModeHidesThePageText() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.clickTag("reader_appearance")
        rule.awaitTag("hide_text")
        rule.clickTag("hide_text")
        rule.awaitTag("first_word_hint")
        Screenshots.check(rule, "reader_memorise_sheet", compare = false)
    }

    @Test fun dailyAyahReferencesExistAndWidgetsUpdate() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val quran = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java).quran()
        runBlocking {
            for (key in DailyAyah.keys) assertThat(quran.ayah(key)).isNotNull()
            // No widget is placed during tests; updating must simply do nothing.
            updateAllWidgets(context)
        }
        assertThat(DailyAyah.keys).containsNoDuplicates()
        assertThat(DailyAyah.forDay(0)).isEqualTo(DailyAyah.keys.first())
        assertThat(DailyAyah.forDay(DailyAyah.keys.size.toLong())).isEqualTo(DailyAyah.keys.first())
    }
}
