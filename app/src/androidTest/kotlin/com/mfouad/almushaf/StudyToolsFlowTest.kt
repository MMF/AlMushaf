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
        // The text itself comes from the network on first use; record it when it arrives.
        runCatching { rule.awaitTag("tafsir_text") }
        Screenshots.check(rule, "tafsir_sheet", compare = false)
    }

    @Test fun aWordOfTheAyahOpensItsMeaningAndGrammar() {
        rule.openReader()
        // A long press on a word opens its sheet: the ayah word by word, the word's facts in tabs.
        rule.onNodeWithTag("mushaf_page_1").performTouchInputLongPress()
        rule.awaitTag("word_sheet")
        rule.onNodeWithTag("word_reference").assertIsDisplayed()
        // The tabs come straight after the ayah; the word is the one marked in it.
        rule.onNodeWithTag("word_tab_meaning").assertIsDisplayed()
        rule.awaitTag("word_speak")
        // The tafsir and the recitation of the ayah are always at the bottom.
        rule.onNodeWithTag("action_tafsir").assertIsDisplayed()
        rule.onNodeWithTag("action_play").assertIsDisplayed()
        // Another word of the ayah moves the highlight without leaving the sheet.
        rule.clickTag("sheet_word_1")
        rule.awaitTag("word_meaning")
        Screenshots.check(rule, "word_sheet", compare = false)
        // Each kind of fact has a tab of its own. The second word of the ayah has a root (the first is a pronoun).
        rule.clickTag("sheet_word_2")
        rule.clickTag("word_tab_morphology")
        rule.awaitTag("word_root")
        rule.clickTag("word_tab_form")
        rule.awaitTag("word_lemma")
        Screenshots.check(rule, "word_sheet_form", compare = false)
        rule.clickTag("word_tab_parts")
        rule.clickTag("word_tab_meaning")
        rule.awaitTag("word_meaning")
    }

    @Test fun rootSearchFindsDerivedWords() {
        rule.openSearch()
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
