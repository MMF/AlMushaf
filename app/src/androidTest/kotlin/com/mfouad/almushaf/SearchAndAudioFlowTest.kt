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
        rule.clickTag("nav_search")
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
        for (tab in listOf("nav_index", "nav_search", "nav_settings")) {
            rule.clickTag(tab)
            rule.awaitNoTag("home")
            rule.clickTag("nav_home")
            rule.awaitTag("home")
        }
        // After a search with text typed, and after visiting the reader from it.
        rule.clickTag("nav_search")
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
        rule.clickTag("nav_search")
        rule.awaitTag("search_field")
        rule.onNodeWithTag("search_field").performTextInput("2:255")
        rule.awaitTag("search_reference")
        rule.clickTag("search_reference")
        rule.awaitTag("mushaf_page_42")
    }

    @Test fun recitersAndTheirSurahsAreListed() {
        rule.clickTag("quick_recitations")
        rule.awaitTag("reciter_7")
        // Reciters with a licensed photograph show it; the others show a plain figure.
        assertThat(rule.onAllNodes(androidx.compose.ui.test.hasTestTag("reciter_photo"), useUnmergedTree = true).fetchSemanticsNodes()).isNotEmpty()
        assertThat(rule.onAllNodes(androidx.compose.ui.test.hasTestTag("reciter_no_photo"), useUnmergedTree = true).fetchSemanticsNodes()).isNotEmpty()
        Screenshots.check(rule, "reciters", compare = false)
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
    }
}
