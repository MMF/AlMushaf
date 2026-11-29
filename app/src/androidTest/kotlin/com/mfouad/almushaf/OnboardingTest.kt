package com.mfouad.almushaf

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingTest {
    @get:Rule(order = 0) val state = AppStateRule(onboardingDone = false)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun threeStepsLeadStraightToTheFirstPage() {
        rule.awaitTag("onboarding")
        rule.clickTag("onboarding_next")
        rule.awaitTag("onboarding_mushaf_hafs")
        rule.clickTag("onboarding_next")
        // The reminder step is optional: its default is "no reminder".
        rule.awaitTag("onboarding_reminder_0")
        rule.clickTag("onboarding_next")
        // The welcome journey follows; skipping it goes straight to the first page.
        rule.awaitTag("journey")
        rule.clickTag("journey_skip")
        rule.awaitTag("mushaf_page_1")
        assertThat(runBlocking { state.entryPoint.userDatabase().reminderDao().all() }).isEmpty()
        val prefs = runBlocking { state.entryPoint.preferences().preferences.first() }
        assertThat(prefs.onboardingDone).isTrue()
        // A fresh install starts with al-Minshawi (murattal) and the curl page turn.
        assertThat(prefs.reciterId).isEqualTo(com.mfouad.almushaf.core.model.Defaults.RECITER)
        assertThat(prefs.pageTurnStyle).isEqualTo(com.mfouad.almushaf.core.model.PageTurnStyle.CURL)
    }

    @Test fun theWelcomeJourneyCanBeWalkedToItsEnd() {
        rule.awaitTag("onboarding")
        repeat(3) { rule.clickTag("onboarding_next") }
        rule.awaitTag("journey_page_0")
        Screenshots.check(rule, "journey_welcome", compare = false)
        // Five pages: four steps forward, then the last page's button starts the app.
        for (page in 1..4) {
            rule.clickTag("journey_next")
            rule.awaitTag("journey_page_$page")
        }
        Screenshots.check(rule, "journey_last", compare = false)
        // Back returns to the page before rather than leaving.
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("journey_page_3")
        rule.clickTag("journey_next")
        rule.awaitTag("journey_page_4")
        rule.clickTag("journey_next")
        rule.awaitTag("mushaf_page_1")
    }
}

@RunWith(AndroidJUnit4::class)
class JourneyReplayTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun settingsShowsTheJourneyAgainAndSkippingReturnsToSettings() {
        rule.clickTag("nav_settings")
        rule.awaitTag("settings")
        rule.onNodeWithTag("settings_tour").performScrollTo()
        rule.clickTag("settings_tour")
        rule.awaitTag("journey_page_0")
        rule.clickTag("journey_skip")
        rule.awaitTag("settings")
        // Again, this time to the end.
        rule.onNodeWithTag("settings_tour").performScrollTo()
        rule.clickTag("settings_tour")
        rule.awaitTag("journey_page_0")
        repeat(5) { rule.clickTag("journey_next") }
        rule.awaitTag("settings")
    }
}

@RunWith(AndroidJUnit4::class)
class SplashTest {
    @get:Rule(order = 0) val state = AppStateRule(splash = true)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun theSplashShowsFromAColdStartAndThenGivesWayToTheApp() {
        rule.awaitTag("splash")
        Screenshots.check(rule, "splash", compare = false)
        // Its time up, it gives way to the app.
        rule.awaitNoTag("splash")
        rule.awaitTag("continue_reading")
    }
}
