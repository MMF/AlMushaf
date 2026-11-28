package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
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
