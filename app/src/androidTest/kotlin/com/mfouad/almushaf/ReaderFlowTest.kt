package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReaderFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun opensOnTheFirstPageAndPagesRightToLeft() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").assertIsDisplayed()
        // The next page of a mushaf lies to the left: the finger drags the page to the right.
        rule.onNodeWithTag("mushaf_pager").performTouchInput { swipeRight() }
        rule.awaitTag("mushaf_page_2")
        rule.onNodeWithTag("mushaf_page_2").assertIsDisplayed()
        rule.onNodeWithTag("mushaf_pager").performTouchInput { swipeLeft() }
        rule.waitUntil(TIMEOUT) { rule.exists("mushaf_page_1") }
        rule.onNodeWithTag("mushaf_page_1").assertIsDisplayed()
    }

    @Test fun tappingThePageTogglesTheChrome() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.onNodeWithTag("reader_bottom_bar").assertIsDisplayed()
        rule.onNodeWithTag("mushaf_page_1").performTouchInput { down(center); up() }
        rule.awaitNoTag("reader_top_bar")
        rule.showReaderChrome(1)
    }

    @Test fun longPressOnAnAyahOffersActionsAndBookmarksIt() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").performTouchInput { longClick(center) }
        rule.awaitTag("ayah_actions")
        rule.clickTag("action_bookmark")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.annotations().bookmarks.first() }.isNotEmpty() }
        val bookmark = runBlocking { state.entryPoint.annotations().bookmarks.first() }.single()
        assertThat(bookmark.isPage).isFalse()
        assertThat(bookmark.ayah.surah).isEqualTo(1)
        // Highlight the same ayah.
        rule.clickTag("highlight_1")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.annotations().highlights.first() }.isNotEmpty() }
        assertThat(runBlocking { state.entryPoint.annotations().highlights.first() }[bookmark.ayah]).isEqualTo(1)
    }

    @Test fun aNoteCanBeWrittenOnAnAyah() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").performTouchInput { longClick(center) }
        rule.clickTag("action_note")
        rule.awaitTag("note_field")
        rule.onNodeWithTag("note_field").performTextInput("Reflect on this")
        rule.clickTag("note_save")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.annotations().notes.first() }.isNotEmpty() }
        assertThat(runBlocking { state.entryPoint.annotations().notes.first() }.single().text).isEqualTo("Reflect on this")
    }

    @Test fun pageBookmarkAndListModeFromTheChrome() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.clickTag("reader_bookmark_page")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.annotations().bookmarks.first() }.any { it.isPage } }
        assertThat(runBlocking { state.entryPoint.annotations().bookmarks.first() }.single().ayah).isEqualTo(AyahKey(1, 1))

        rule.showReaderChrome(1)
        rule.clickTag("reader_toggle_mode")
        rule.awaitTag("reader_list")
        rule.awaitTag("list_ayah_1")
        rule.onNodeWithTag("list_ayah_1").assertIsDisplayed()
    }

    @Test fun readingPositionIsRememberedForContinueReading() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_pager").performTouchInput { swipeRight() }
        rule.awaitTag("mushaf_page_2")
        rule.waitUntil(TIMEOUT) {
            runBlocking { state.entryPoint.reading().lastRead(MushafId.HAFS_MADINAH_1422) }?.page == 2
        }
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.awaitTag("continue_reading")
        rule.openReader(page = 2)
        rule.onNodeWithTag("mushaf_page_2").assertIsDisplayed()
    }
}
