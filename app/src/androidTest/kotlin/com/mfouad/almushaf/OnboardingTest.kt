package com.mfouad.almushaf

import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
        rule.awaitTag("mushaf_page_1")
        assertThat(runBlocking { state.entryPoint.userDatabase().reminderDao().all() }).isEmpty()
        assertThat(runBlocking { state.entryPoint.preferences().preferences.first() }.onboardingDone).isTrue()
    }
}
