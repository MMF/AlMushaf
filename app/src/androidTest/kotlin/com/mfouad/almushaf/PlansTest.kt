package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.data.UmmAlQura
import com.mfouad.almushaf.core.model.CompletionSource
import com.mfouad.almushaf.core.model.RamadanPace
import com.mfouad.almushaf.core.model.RamadanPlanner
import com.mfouad.almushaf.core.model.ReminderType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

/** Ready-made plans against the real databases and the device's calendar data. */
@RunWith(AndroidJUnit4::class)
class PlansDataTest {
    @get:Rule val state = AppStateRule()
    private val plans get() = state.entryPoint.plans()
    private val manager get() = state.entryPoint.planManager()
    private suspend fun planReminders(id: String) = state.entryPoint.reminders().reminders.first().filter { it.type == ReminderType.PLAN && it.planId == id }

    @Test fun ummAlQuraGivesTheKnownStartOfRamadan() {
        // 1 Ramadan 1446 was 1 March 2025 and the month had 29 days; 1 Ramadan 1447 was 18 February 2026.
        assertThat(UmmAlQura.ramadan(1446)).isEqualTo(LocalDate.of(2025, 3, 1) to 29)
        val (first1447, length1447) = UmmAlQura.ramadan(1447)
        assertThat(first1447).isEqualTo(LocalDate.of(2026, 2, 18))
        assertThat(length1447).isIn(listOf(29, 30))
        assertThat(UmmAlQura.hijriYear(LocalDate.of(2026, 2, 18))).isEqualTo(1447)
        // Whatever today is, the period chosen has not ended and moves by a day with the adjustment.
        val today = LocalDate.now()
        val period = UmmAlQura.period(today, 0)
        assertThat(period.lastDay.isBefore(today)).isFalse()
        assertThat(UmmAlQura.period(today, 1).firstDay).isAnyOf(period.firstDay.plusDays(1), UmmAlQura.period(today.plusDays(400), 1).firstDay)
    }

    @Test fun catalogDefinesThePlansAndKeepsUnapprovedOnesHidden(): Unit = runBlocking {
        assertThat(plans.definitions().map { it.id }).containsExactly("ramadan_khatmah", "kahf_friday", "mulk_sleep", "kursi_muawwidhat", "ruqyah").inOrder()
        // The ruqyah list is the one the owner approved (Ibn Baz, Majmu' Fatawa 8/144), in its order.
        val ruqyah = plans.definition("ruqyah")!!
        assertThat(ruqyah.approved).isTrue()
        assertThat(ruqyah.segments.map { "${it.from.surah}:${it.from.ayah}-${it.to.ayah}x${it.repeat}" }).containsExactly(
            "1:1-7x1", "2:255-255x1", "7:106-122x1", "10:79-82x1", "20:65-69x1", "109:1-6x1", "112:1-4x3", "113:1-5x3", "114:1-6x3",
        ).inOrder()
        assertThat(ruqyah.loopOption).isTrue()
        val kahf = plans.definition("kahf_friday")!!
        assertThat(kahf.weekday).isEqualTo(DayOfWeek.FRIDAY)
        assertThat(kahf.segments.single().let { it.from.surah to it.to.ayah }).isEqualTo(18 to 110)
        val set = plans.definition("kursi_muawwidhat")!!
        assertThat(set.segments.map { "${it.from.surah}:${it.from.ayah}-${it.to.ayah}x${it.repeat}" })
            .containsExactly("2:255-255x1", "112:1-4x3", "113:1-5x3", "114:1-6x3").inOrder()
    }

    @Test fun enablingSetsRemindersAndPausingOrRemovingSilencesThemButKeepsHistory(): Unit = runBlocking {
        manager.enable("kahf_friday")
        var r = planReminders("kahf_friday")
        assertThat(r).hasSize(1)
        assertThat(r.single().days).containsExactly(DayOfWeek.FRIDAY)
        assertThat(r.single().hour to r.single().minute).isEqualTo(9 to 0)
        // Three times a day for the short set, every day.
        manager.enable("kursi_muawwidhat")
        r = planReminders("kursi_muawwidhat")
        assertThat(r.map { it.hour }).containsExactly(6, 17, 22)
        assertThat(r.all { it.days.size == 7 }).isTrue()
        // The user moves and removes times.
        val chosen = plans.state("kursi_muawwidhat")!!
        manager.update(chosen.copy(reminderTimes = listOf(5 * 60 + 30, 21 * 60)))
        assertThat(planReminders("kursi_muawwidhat").map { it.hour * 60 + it.minute }).containsExactly(330, 1260)

        plans.onListened("kahf_friday")
        manager.setPaused("kahf_friday", true)
        assertThat(planReminders("kahf_friday")).isEmpty()
        assertThat(plans.state("kahf_friday")!!.active).isFalse()
        manager.setPaused("kahf_friday", false)
        assertThat(planReminders("kahf_friday")).hasSize(1)
        manager.remove("kahf_friday")
        assertThat(planReminders("kahf_friday")).isEmpty()
        val overview = plans.overview.first().first { it.plan.id == "kahf_friday" }
        assertThat(overview.enabled).isFalse()
        // Removed, but what was done stays on record.
        assertThat(overview.history.single().source).isEqualTo(CompletionSource.LISTENED)
        // Plan reminders are not mixed into the user's own reminders list or lost with them.
        manager.enable("kahf_friday")
        assertThat(plans.overview.first().first { it.plan.id == "kahf_friday" }.history).hasSize(1)
    }

    @Test fun aPlanIsMarkedDoneWhenListenedToTheEndOrWhenEveryPageIsRead(): Unit = runBlocking {
        manager.enable("mulk_sleep")
        var o = plans.overview.first().first { it.plan.id == "mulk_sleep" }
        assertThat(o.doneToday).isFalse()
        assertThat(o.streak).isEqualTo(0)
        // Reading: al-Mulk runs over three pages; two of them are not enough.
        val first = plans.readingPage("mulk_sleep")!!
        assertThat(first).isEqualTo(562)
        assertThat(plans.onPageShown(first)).isEmpty()
        assertThat(plans.onPageShown(first + 1)).isEmpty()
        assertThat(plans.onPageShown(100)).isEmpty()
        assertThat(plans.onPageShown(first + 2)).containsExactly("mulk_sleep")
        // Showing the pages again the same day does not record it twice.
        assertThat(plans.onPageShown(first)).isEmpty()
        o = plans.overview.first().first { it.plan.id == "mulk_sleep" }
        assertThat(o.doneToday).isTrue()
        assertThat(o.streak).isEqualTo(1)
        assertThat(o.history.single().source).isEqualTo(CompletionSource.READ)
        // Listening as well is a second entry in the history, not a second day.
        plans.onListened("mulk_sleep")
        o = plans.overview.first().first { it.plan.id == "mulk_sleep" }
        assertThat(o.history.map { it.source }).containsExactly(CompletionSource.LISTENED, CompletionSource.READ)
        assertThat(o.streak).isEqualTo(1)
        // A plan that is not running records nothing from reading.
        assertThat(plans.onPageShown(293)).isEmpty()
    }

    @Test fun ramadanKhatmahStartsOnTheFirstOfRamadanWithTheChosenPace(): Unit = runBlocking {
        manager.enable("ramadan_khatmah")
        val today = LocalDate.now()
        var s = plans.state("ramadan_khatmah")!!
        var khatmah = state.entryPoint.plans().overview.first().first { it.plan.id == "ramadan_khatmah" }.khatmah!!.khatmah
        val period = UmmAlQura.period(today, 0)
        assertThat(khatmah.startDay).isEqualTo(RamadanPlanner.startDay(period, today).toEpochDay())
        assertThat(khatmah.goalDays).isEqualTo(RamadanPlanner.goalDays(period, today, RamadanPace.ONE_KHATMAH, 30))
        assertThat(khatmah.startPage to khatmah.endPage).isEqualTo(1 to 604)
        // Two khatmat, and the month a day later by local sighting.
        manager.update(s.copy(ramadanPace = RamadanPace.TWO_KHATMAT, moonAdjustment = 1))
        s = plans.state("ramadan_khatmah")!!
        khatmah = plans.overview.first().first { it.plan.id == "ramadan_khatmah" }.khatmah!!.khatmah
        val shifted = UmmAlQura.period(today, 1)
        assertThat(khatmah.startDay).isEqualTo(RamadanPlanner.startDay(shifted, today).toEpochDay())
        assertThat(khatmah.goalDays).isEqualTo(RamadanPlanner.goalDays(shifted, today, RamadanPace.TWO_KHATMAT, 30))
        assertThat(planReminders("ramadan_khatmah").single().hour).isEqualTo(21)
    }
}

@RunWith(AndroidJUnit4::class)
class PlansAndCarModeFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun aPlanStartsWithOneTapAndShowsItsDetails() {
        rule.scrollHomeTo("plan_kahf_friday")
        Screenshots.check(rule, "home_plans", compare = false)
        rule.clickTag("plan_enable_kahf_friday")
        rule.awaitTag("plan_read_kahf_friday")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.plans().state("kahf_friday") }?.active == true }
        rule.clickTag("plan_kahf_friday")
        rule.awaitTag("plan_screen")
        rule.onNodeWithTag("plan_status").assertIsDisplayed()
        rule.onNodeWithTag("plan_screen").performScrollToNode(hasTestTag("reminder_0"))
        Screenshots.check(rule, "plan_screen", compare = false)
        // Reading opens the mushaf on the first page of al-Kahf.
        rule.onNodeWithTag("plan_screen").performScrollToNode(hasTestTag("plan_read"))
        rule.clickTag("plan_read")
        rule.awaitTag("mushaf_page_293")
        rule.waitForIdle()
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("plan_screen")
    }

    @Test fun sleepPlanOpensTheLargePlayerAndTheChooserShowsTheLibrary() {
        rule.scrollHomeTo("plan_mulk_sleep")
        rule.clickTag("plan_enable_mulk_sleep")
        rule.awaitTag("plan_listen_mulk_sleep")
        rule.clickTag("plan_listen_mulk_sleep")
        rule.awaitTag("car_mode")
        // While the surah is being fetched and verified the big button shows progress instead.
        rule.onNodeWithTag("car_title", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("car_next", useUnmergedTree = true).assertExists()
        rule.waitUntil(TIMEOUT) { state.entryPoint.playlist().state.value.id == "plan/mulk_sleep" }
        Screenshots.check(rule, "car_mode", compare = false)
        rule.clickTag("car_choose")
        rule.awaitTag("car_chooser")
        rule.awaitTag("car_item_surahs")
        rule.clickTag("car_item_surahs")
        rule.awaitTag("car_item_surahs/1-20")
        Screenshots.check(rule, "car_chooser", compare = false)
        rule.clickTag("car_chooser_back")
        rule.awaitTag("car_item_surahs")
        rule.clickTag("car_chooser_back")
        rule.clickTag("car_exit")
        rule.awaitTag("home")
        rule.runOnUiThread { state.entryPoint.engine().stop() }
    }

    @Test fun carIsOfferedOnlyForTheChosenDevice() {
        assertThat(CarConnectionReceiver.shouldOffer("AA:BB:CC:DD:EE:FF", "aa:bb:cc:dd:ee:ff")).isTrue()
        assertThat(CarConnectionReceiver.shouldOffer("AA:BB:CC:DD:EE:FF", "11:22:33:44:55:66")).isFalse()
        assertThat(CarConnectionReceiver.shouldOffer("", "11:22:33:44:55:66")).isFalse()
        assertThat(CarConnectionReceiver.shouldOffer("AA:BB:CC:DD:EE:FF", null)).isFalse()
    }
}
