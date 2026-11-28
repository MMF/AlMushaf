package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tafsir, word tools and morphology search. */
@RunWith(AndroidJUnit4::class)
class StudyToolsFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun tafsirOpensFromAnAyahAndMovesBetweenAyat() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").performTouchInputLongPress()
        rule.clickTag("action_tafsir")
        rule.awaitTag("tafsir_panel")
        rule.onNodeWithTag("tafsir_reference").assertIsDisplayed()
        rule.onNodeWithTag("tafsir_pick_primary").assertIsDisplayed()
        rule.clickTag("tafsir_next")
        rule.clickTag("tafsir_compare")
        rule.awaitTag("tafsir_pick_secondary")
        // The text itself comes from the network on first use; record it when it arrives.
        runCatching { rule.awaitTag("tafsir_text") }
        Screenshots.check(rule, "tafsir_sheet", compare = false)
    }

    @Test fun aWordOfTheAyahOpensItsMeaningAndGrammar() {
        rule.openReader()
        // A long press on a word opens one sheet: the ayah's actions, and the word in a second tab.
        rule.onNodeWithTag("mushaf_page_1").performTouchInputLongPress()
        rule.awaitTag("ayah_actions")
        rule.clickTag("sheet_tab_word")
        rule.awaitTag("word_sheet")
        rule.onNodeWithTag("word_text").assertIsDisplayed()
        rule.awaitTag("sheet_word_1")
        // Another word of the ayah moves the highlight without leaving the sheet.
        rule.clickTag("sheet_word_1")
        rule.onNodeWithTag("word_sheet").assertIsDisplayed()
        Screenshots.check(rule, "word_sheet", compare = false)
    }

    @Test fun rootSearchFindsDerivedWords() {
        rule.clickTag("nav_search")
        rule.clickTag("mode_ROOT")
        rule.onNodeWithTag("search_field").performTextInput("رحم")
        // The basmala: الرحمن and الرحيم both come from this root.
        rule.awaitTag("result_1_1")
        rule.onNodeWithTag("search_count").assertIsDisplayed()
        Screenshots.check(rule, "search_root", compare = false)
    }

    @Test fun libraryListsEveryTafsirAndTranslation() {
        rule.clickTag("nav_settings")
        rule.awaitTag("settings")
        rule.onNodeWithTag("settings").performScrollToNode(hasTestTag("settings_library"))
        rule.clickTag("settings_library")
        rule.awaitTag("library_tafsir-16")
        rule.onNodeWithTag("library").performScrollToNode(hasTestTag("library_translation-20"))
        rule.onNodeWithTag("library_translation-20").assertIsDisplayed()
    }
}
