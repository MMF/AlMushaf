package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchAndAudioFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun searchingOpensTheAyahInTheReader() {
        rule.openSearch()
        rule.awaitTag("search_field")
        rule.onNodeWithTag("search_field").performTextInput("الله الصمد")
        rule.awaitTag("result_112_2")
        rule.onNodeWithTag("search_count").assertIsDisplayed()
        rule.clickTag("result_112_2")
        // Al-Ikhlas is on the last page.
        rule.awaitTag("mushaf_page_604")
    }

    @Test fun homeShowsTheAyahOfTheDayAndOpensItInTheMushaf() {
        rule.awaitTag("home")
        rule.onNodeWithTag("home").performScrollToNode(androidx.compose.ui.test.hasTestTag("daily_ayah"))
        rule.awaitTag("daily_ayah")
        Screenshots.check(rule, "home_daily_ayah", compare = false)
        rule.clickTag("daily_ayah")
        // The reader opens on the page that holds today's ayah.
        rule.awaitNoTag("home")
        rule.awaitTag("mushaf_pager")
    }

    @Test fun homeButtonReturnsHomeFromEverySection() {
        for (tab in listOf("nav_index", "nav_tools", "nav_settings")) {
            rule.clickTag(tab)
            rule.awaitNoTag("home")
            rule.clickTag("nav_home")
            rule.awaitTag("home")
        }
        // After a search with text typed, and after visiting the reader from it.
        rule.openSearch()
        rule.onNodeWithTag("search_field").performTextInput("2:255")
        rule.clickTag("search_reference")
        rule.awaitTag("mushaf_page_42")
        androidx.test.espresso.Espresso.pressBack()
        rule.clickTag("nav_home")
        rule.awaitTag("home")
        rule.clickTag("quick_recitations")
        rule.awaitNoTag("home")
        rule.clickTag("nav_home")
        rule.awaitTag("home")
        // Pressing it again while at home changes nothing.
        rule.clickTag("nav_home")
        rule.awaitTag("home")
    }

    @Test fun aTypedReferenceOffersToGoThere() {
        rule.openSearch()
        rule.awaitTag("search_field")
        rule.onNodeWithTag("search_field").performTextInput("2:255")
        rule.awaitTag("search_reference")
        rule.clickTag("search_reference")
        rule.awaitTag("mushaf_page_42")
    }

    @Test fun recitersAndTheirSurahsAreListed() {
        rule.clickTag("quick_recitations")
        // The list is in the order of the names, and longer than the screen.
        rule.awaitTag("reciter_list")
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("reciter_photo"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        // Reciters have portraits.
        assertThat(rule.onAllNodes(androidx.compose.ui.test.hasTestTag("reciter_photo"), useUnmergedTree = true).fetchSemanticsNodes()).isNotEmpty()
        Screenshots.check(rule, "reciters", compare = false)
        rule.onNodeWithTag("reciter_list").performScrollToNode(hasTestTag("reciter_7"))
        rule.clickTag("reciter_7")
        rule.awaitTag("audio_surah_1")
        rule.onNodeWithTag("reciter_surahs").performScrollToNode(hasTestTag("audio_surah_114"))
        rule.onNodeWithTag("audio_surah_114").assertIsDisplayed()
    }

    @Test fun ayahActionsOfferPlayAndNoRepeat() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").performTouchInputLongPress()
        rule.awaitTag("action_play")
        // Repeat-for-memorising was taken out until the memorisation feature is redone.
        org.junit.Assert.assertFalse(rule.exists("action_repeat"))
        // Listening closes the sheet: the mushaf and the player are what is wanted then.
        rule.clickTag("action_play")
        rule.awaitNoTag("word_sheet")
        // Nothing is left playing for the tests that follow.
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync { state.entryPoint.engine().stop() }
    }

    @Test fun toolsIsAGridThatOpensEachTool() {
        rule.clickTag("nav_tools")
        rule.awaitTag("tools")
        for (tile in listOf("tool_search", "tool_memorize", "tool_page_test", "tool_recitations", "tool_listen", "tool_khatmat", "tool_stats", "tool_tajweed", "tool_reminders", "tool_share_app")) rule.awaitTag(tile)
        Screenshots.check(rule, "tools", compare = false)
        // Search and Recitations keep the bar; Back returns to the grid.
        rule.clickTag("tool_search")
        rule.awaitTag("search_field")
        rule.awaitTag("nav_tools")
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("tools")
        rule.clickTag("tool_recitations")
        rule.awaitTag("reciter_list")
        androidx.test.espresso.Espresso.pressBack()
        // The others are screens of their own.
        for ((tile, screen) in listOf(
            "tool_memorize" to "memorize", "tool_page_test" to "page_test", "tool_listen" to "listen",
            "tool_khatmat" to "khatmah_new", "tool_stats" to "stats",
        )) {
            rule.clickTag(tile)
            rule.awaitTag(screen)
            androidx.test.espresso.Espresso.pressBack()
            rule.awaitTag("tools")
        }
    }

    @Test fun aSectionOpensOnItsFirstScreenAfterVisitingAnother() {
        rule.clickTag("nav_tools")
        rule.clickTag("tool_recitations")
        rule.awaitNoTag("tool_recitations")
        // Away to another section and back: the tools, not the recitations left open.
        rule.clickTag("nav_settings")
        rule.awaitNoTag("tools")
        rule.clickTag("nav_tools")
        rule.awaitTag("tool_recitations")
    }
}
