package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IndexFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun surahListOpensTheSurahsPage() {
        rule.clickTag("nav_index")
        rule.awaitTag("surah_1")
        rule.onNodeWithTag("surah_list").performScrollToNode(hasTestTag("surah_114"))
        rule.onNodeWithTag("surah_114").assertIsDisplayed()
        rule.onNodeWithTag("surah_list").performScrollToNode(hasTestTag("surah_3"))
        rule.clickTag("surah_3")
        // Al Imran starts on page 50.
        rule.awaitTag("mushaf_page_50")
    }

    @Test fun everyTabShowsItsContent() {
        rule.clickTag("nav_index")
        rule.clickTag("index_tab_JUZ")
        rule.awaitTag("juz_1")
        rule.clickTag("index_tab_QUARTERS")
        rule.awaitTag("quarter_1")
        rule.clickTag("index_tab_PAGES")
        rule.awaitTag("page_1")
        rule.clickTag("index_tab_SAJDAS")
        rule.awaitTag("sajda_list")
        rule.clickTag("index_tab_BOOKMARKS")
    }

    @Test fun jumpToAPageNumber() {
        rule.clickTag("quick_jump")
        rule.awaitTag("jump_page")
        rule.onNodeWithTag("jump_page").performTextInput("2")
        rule.clickTag("jump_go")
        rule.awaitTag("mushaf_page_2")
    }

    @Test fun jumpToSurahAndAyah() {
        rule.clickTag("quick_jump")
        rule.clickTag("jump_mode_ayah")
        rule.awaitTag("jump_surah")
        rule.onNodeWithTag("jump_surah").performTextInput("2")
        rule.onNodeWithTag("jump_ayah").performTextInput("7")
        rule.clickTag("jump_go")
        // 2:7 is on page 3.
        rule.awaitTag("mushaf_page_3")
    }
}

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class NavBarTest {
    @get:org.junit.Rule(order = 0) val state = AppStateRule()
    @get:org.junit.Rule(order = 1) val rule = androidx.compose.ui.test.junit4.createAndroidComposeRule<MainActivity>()

    /** Wide screens show a side rail on these screens; the bar itself appears there only in the reader. */
    @org.junit.Before fun onlyWhereTheBarIsShown() {
        rule.awaitTag("home")
        org.junit.Assume.assumeFalse(rule.exists("nav_rail"))
    }

    private fun longPressMushaf() {
        rule.awaitTag("nav_mushaf")
        rule.onNodeWithTag("nav_mushaf").performTouchInputLongPress()
        rule.awaitTag("nav_mushaf_last_read")
    }

    @org.junit.Test fun theCentreButtonSaysWhatItIsAndHowFarTodaysWirdHasGot() {
        rule.awaitTag("nav_mushaf")
        val node = rule.onNodeWithTag("nav_mushaf").fetchSemanticsNode()
        val description = node.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].joinToString()
        com.google.common.truth.Truth.assertThat(description).isEqualTo("AlMushaf, continue reading")
        // No khatmah yet: nothing is said about a wird.
        com.google.common.truth.Truth.assertThat(node.config.contains(androidx.compose.ui.semantics.SemanticsProperties.StateDescription)).isFalse()
        // With a khatmah whose portion for today is read, it says so.
        kotlinx.coroutines.runBlocking {
            val khatmat = state.entryPoint.khatmat()
            val id = khatmat.create("Test", goalDays = 30)
            khatmat.markPortionDone(id)
        }
        rule.waitUntil(TIMEOUT) {
            rule.onNodeWithTag("nav_mushaf").fetchSemanticsNode().config
                .getOrNull(androidx.compose.ui.semantics.SemanticsProperties.StateDescription) == "Today’s wird 100%"
        }
    }

    @org.junit.Test fun aTapOpensTheLastPlaceReadAndALongPressOffersTheOtherWaysIn() {
        longPressMushaf()
        Screenshots.check(rule, "nav_menu", compare = false)
        rule.clickTag("nav_mushaf_go_to")
        rule.awaitTag("jump_mode_page")
        androidx.test.espresso.Espresso.pressBack()
        longPressMushaf()
        rule.clickTag("nav_mushaf_bookmarks")
        rule.awaitTag("index_tab_BOOKMARKS")
        rule.onNodeWithTag("index_tab_BOOKMARKS").assertIsSelected()
        longPressMushaf()
        rule.clickTag("nav_mushaf_last_read")
        rule.awaitTag("mushaf_page_1")
    }
}

