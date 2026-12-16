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
class FirstRunTest {
    // The device (the rule sets it) is in English: the app must still come up in Arabic.
    @get:Rule(order = 0) val state = AppStateRule(firstRun = true)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun aFreshInstallGoesThroughSetupInArabicAndThenOpensOnHome() {
        // The five setup steps, keeping what each offers; nothing downloaded at the end.
        rule.awaitTag("setup")
        repeat(4) { rule.clickTag("setup_next") }
        rule.clickTag("setup_download_pages")
        rule.clickTag("setup_start")
        // No language choice, no tour: Home, with its navigation bar.
        rule.awaitTag("nav_settings")
        rule.awaitTag("continue_reading")
        assertThat(rule.onAllNodes(androidx.compose.ui.test.hasTestTag("onboarding")).fetchSemanticsNodes()).isEmpty()
        assertThat(rule.onAllNodes(androidx.compose.ui.test.hasTestTag("journey")).fetchSemanticsNodes()).isEmpty()
        val prefs = runBlocking { state.entryPoint.preferences().preferences.first() }
        assertThat(prefs.onboardingDone).isTrue()
        assertThat(prefs.language).isEqualTo(com.mfouad.almushaf.core.model.AppLanguage.ARABIC)
        // Light, with a white page, as setup offers them.
        assertThat(prefs.themeMode).isEqualTo(com.mfouad.almushaf.core.model.ThemeMode.LIGHT)
        assertThat(prefs.pageBackground).isEqualTo(com.mfouad.almushaf.core.model.PageBackground.WHITE)
        // A fresh install starts with al-Minshawi (murattal) and the curl page turn, and no reminder.
        assertThat(prefs.reciterId).isEqualTo(com.mfouad.almushaf.core.model.Defaults.RECITER)
        assertThat(prefs.pageTurnStyle).isEqualTo(com.mfouad.almushaf.core.model.PageTurnStyle.CURL)
        assertThat(runBlocking { state.entryPoint.userDatabase().reminderDao().all() }).isEmpty()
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
