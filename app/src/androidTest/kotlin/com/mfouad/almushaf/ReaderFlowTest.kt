package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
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
        // A wide screen shows two pages at once, so a turn moves on by two.
        val next = rule.pageAfterTheFirstTurn()
        // The next page of a mushaf lies to the left: the finger drags the page to the right.
        rule.onNodeWithTag("mushaf_pager").performTouchInput { swipeRight() }
        rule.awaitTag("mushaf_page_$next")
        rule.onNodeWithTag("mushaf_page_$next").assertIsDisplayed()
        rule.onNodeWithTag("mushaf_pager").performTouchInput { swipeLeft() }
        rule.waitUntil(TIMEOUT) { rule.exists("mushaf_page_1") }
        rule.onNodeWithTag("mushaf_page_1").assertIsDisplayed()
    }

    @Test fun theMushafButtonOpensTheLastPlaceRead() {
        rule.openSearch()
        rule.awaitTag("search_field")
        rule.onNodeWithTag("search_field").performTextInput("2:255")
        rule.clickTag("search_reference")
        rule.awaitTag("mushaf_page_42")
        // The place is saved a moment after a page settles.
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.reading().lastRead(com.mfouad.almushaf.core.model.MushafId.HAFS_MADINAH_1422) }?.page == 42 }
        // Leave the reader, then return with the centre button: same page.
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("nav_mushaf")
        rule.clickTag("nav_mushaf")
        rule.awaitTag("mushaf_page_42")
    }

    @Test fun barsLeftAloneHideThemselvesAfterTenSeconds() {
        rule.openReader()
        // The bars shown on entry go away by themselves first; then the reader brings them up.
        rule.awaitNoTag("reader_top_bar")
        rule.tapPageMargin(1)
        rule.awaitTag("reader_top_bar")
        val shownAt = System.currentTimeMillis()
        rule.onNodeWithTag("reader_bottom_bar").assertIsDisplayed()
        // Still there after a few seconds, gone soon after ten.
        Thread.sleep(5000)
        rule.onNodeWithTag("reader_top_bar").assertIsDisplayed()
        rule.awaitNoTag("reader_top_bar")
        val waited = System.currentTimeMillis() - shownAt
        // The check at five seconds shows they do not leave early; on a slow emulator the moment
        // they appeared is noticed late, so only the upper bound is asserted on the total.
        assertThat(waited).isLessThan(25_000L)
    }

    @Test fun autoScrollControlSitsAboveTheBarInTheAyahViewAndLeavesWithIt() {
        rule.openReader()
        rule.showReaderChrome(1)
        // The mushaf page does not scroll, so the control is not offered there.
        org.junit.Assert.assertFalse(rule.exists("auto_scroll_toggle"))
        rule.clickTag("reader_toggle_mode")
        rule.awaitTag("reader_list")
        rule.showListChrome()
        rule.awaitTag("auto_scroll_toggle")
        // The speed can be set here, before or while scrolling, and the choice is kept.
        rule.awaitTag("auto_scroll_level")
        val before = runBlocking { state.entryPoint.preferences().preferences.first() }.autoScrollLevel
        rule.clickTag("auto_scroll_faster")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.preferences().preferences.first() }.autoScrollLevel == before + 1 }
        Screenshots.check(rule, "auto_scroll", compare = false)
        // Hiding the bars hides the control with them.
        rule.tapBesideAyah(1)
        rule.awaitNoTag("reader_top_bar")
        org.junit.Assert.assertFalse(rule.exists("auto_scroll_toggle"))
    }

    @Test fun pinchingWithTwoFingersChangesTheTextSizeOfTheAyahView() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.clickTag("reader_toggle_mode")
        rule.awaitTag("reader_list")
        val before = runBlocking { state.entryPoint.preferences().preferences.first() }.listFontScale
        rule.onNodeWithTag("reader_list").performTouchInput {
            pinch(center - androidx.compose.ui.geometry.Offset(60f, 0f), center - androidx.compose.ui.geometry.Offset(260f, 0f), center + androidx.compose.ui.geometry.Offset(60f, 0f), center + androidx.compose.ui.geometry.Offset(260f, 0f))
        }
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.preferences().preferences.first() }.listFontScale > before + 0.2f }
        val larger = runBlocking { state.entryPoint.preferences().preferences.first() }.listFontScale
        assertThat(larger).isAtMost(2f)
        // Pinching in makes it smaller again.
        rule.onNodeWithTag("reader_list").performTouchInput {
            pinch(center - androidx.compose.ui.geometry.Offset(260f, 0f), center - androidx.compose.ui.geometry.Offset(60f, 0f), center + androidx.compose.ui.geometry.Offset(260f, 0f), center + androidx.compose.ui.geometry.Offset(60f, 0f))
        }
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.preferences().preferences.first() }.listFontScale < larger - 0.2f }
    }

    @Test fun tappingThePageTogglesTheChrome() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.onNodeWithTag("reader_bottom_bar").assertIsDisplayed()
        rule.tapPageMargin(1)
        rule.awaitNoTag("reader_top_bar")
        rule.showReaderChrome(1)
    }

    @Test fun longPressOnAnAyahOffersActionsAndBookmarksIt() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").performTouchInput { longClick(center) }
        // The press is on a word: its sheet carries the ayah's main actions in its header.
        rule.awaitTag("word_sheet")
        rule.clickTag("action_bookmark")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.annotations().bookmarks.first() }.isNotEmpty() }
        val bookmark = runBlocking { state.entryPoint.annotations().bookmarks.first() }.single()
        assertThat(bookmark.isPage).isFalse()
        assertThat(bookmark.ayah.surah).isEqualTo(1)
        // Highlighting is among the ayah's own actions: a long press off its words, here beside
        // the ayah in the list.
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitNoTag("word_sheet")
        rule.showReaderChrome(1)
        rule.clickTag("reader_toggle_mode")
        rule.awaitTag("list_ayah_1")
        rule.onNodeWithTag("list_ayah_1").performTouchInput { longClick(percentOffset(0.02f, 0.5f)) }
        rule.awaitTag("ayah_actions")
        rule.clickTag("highlight_1")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.annotations().highlights.first() }.isNotEmpty() }
        assertThat(runBlocking { state.entryPoint.annotations().highlights.first() }[AyahKey(1, 1)]).isEqualTo(1)
    }

    @Test fun sharingAnAyahOpensTheImagePreviewWithItsChoices() {
        rule.openReader()
        rule.onNodeWithTag("mushaf_page_1").performTouchInput { longClick(center) }
        rule.clickTag("action_share")
        rule.awaitTag("share_image")
        // The image is the default; text is offered beside it.
        rule.awaitTag("share_preview")
        rule.onNodeWithTag("share_as_text").assertIsDisplayed()
        rule.clickTag("share_more")
        rule.clickTag("share_bg_DARK")
        rule.clickTag("share_size_STORY")
        rule.awaitTag("share_preview")
        rule.onNodeWithTag("share_save").assertIsDisplayed()
        rule.onNodeWithTag("share_send").assertIsDisplayed()
        Screenshots.check(rule, "share_preview", compare = false)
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

    @Test fun thePageBorderIsTurnedOnFromTheBackgroundSheet() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.clickTag("reader_appearance")
        rule.awaitTag("page_border")
        rule.clickTag("page_border")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.preferences().preferences.first() }.pageBorder }
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitNoTag("appearance_sheet")
        rule.onNodeWithTag("mushaf_page_1").assertIsDisplayed()
        Screenshots.check(rule, "page_border", compare = false)
    }

    @Test fun theAyahListLastsOnlyUntilTheMushafIsLeft() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.clickTag("reader_toggle_mode")
        rule.awaitTag("reader_list")
        // Out of the mushaf and back in: the plain page again.
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("nav_mushaf")
        rule.waitUntil(TIMEOUT) { runBlocking { state.entryPoint.preferences().preferences.first() }.readerMode == com.mfouad.almushaf.core.model.ReaderMode.PAGE }
        rule.clickTag("nav_mushaf")
        rule.awaitTag("mushaf_pager")
        org.junit.Assert.assertFalse(rule.exists("reader_list"))
    }

    @Test fun readingPositionIsRememberedForContinueReading() {
        rule.openReader()
        val next = rule.pageAfterTheFirstTurn()
        rule.onNodeWithTag("mushaf_pager").performTouchInput { swipeRight() }
        rule.awaitTag("mushaf_page_$next")
        // With two pages showing, either of them may be the one recorded.
        rule.waitUntil(TIMEOUT) {
            runBlocking { state.entryPoint.reading().lastRead(MushafId.HAFS_MADINAH_1422) }?.page in next..next + 1
        }
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.awaitTag("continue_reading")
        rule.clickTag("continue_reading")
        rule.awaitTag("mushaf_page_$next")
        rule.onNodeWithTag("mushaf_page_$next").assertIsDisplayed()
    }
}
