package com.mfouad.almushaf

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaBrowser
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.audio.ListeningLibrary
import com.mfouad.almushaf.core.audio.PlaybackService
import com.mfouad.almushaf.core.audio.RepeatSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * The library as a car sees it. A media browser connects to the playback service exactly as
 * Android Auto does, walks the tree, searches, and asks for things to be played.
 */
@RunWith(AndroidJUnit4::class)
class CarLibraryTest {
    @get:Rule val state = AppStateRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var browser: MediaBrowser

    private fun <T> onMain(block: () -> T): T {
        var result: Result<T>? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync { result = runCatching(block) }
        return result!!.getOrThrow()
    }

    @Before fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = onMain { MediaBrowser.Builder(context, token).buildAsync() }
        browser = future.get(30, TimeUnit.SECONDS)
    }

    @After fun disconnect() {
        onMain {
            state.entryPoint.engine().stop()
            browser.release()
        }
    }

    private fun children(id: String): List<MediaItem> =
        onMain { browser.getChildren(id, 0, 100, null) }.get(30, TimeUnit.SECONDS).value!!.toList()

    private fun ids(parent: String) = children(parent).map { it.mediaId }

    @Test fun rootOffersTheSectionsInOrderAndTellsTheCarThatSearchWorks() {
        val root = onMain { browser.getLibraryRoot(null) }.get(30, TimeUnit.SECONDS)
        assertThat(root.value!!.mediaId).isEqualTo(ListeningLibrary.ROOT)
        assertThat(root.params!!.extras.getBoolean("android.media.browse.SEARCH_SUPPORTED")).isTrue()
        val sections = ids(ListeningLibrary.ROOT).filterNot { it.startsWith("notice/") }
        // Nothing has been listened to yet, so there is nothing to continue.
        assertThat(sections).containsExactly("plans", "surahs", "juz", "reciters", "downloads").inOrder()
        assertThat(children(ListeningLibrary.ROOT).filter { it.mediaId in sections }.all { it.mediaMetadata.isBrowsable == true }).isTrue()
    }

    @Test fun surahsComeInGroupsOfTwentyWithNumberAndName() {
        val groups = ids("surahs")
        assertThat(groups).containsExactly("surahs/1-20", "surahs/21-40", "surahs/41-60", "surahs/61-80", "surahs/81-100", "surahs/101-114").inOrder()
        val all = groups.flatMap { g ->
            val items = children(g)
            assertThat(items.size).isAtMost(20)
            assertThat(items.all { it.mediaMetadata.isPlayable == true && it.mediaMetadata.artworkData != null }).isTrue()
            items
        }
        assertThat(all.map { it.mediaId }).isEqualTo((1..114).map { "surah/$it" })
        val surahs = runBlocking { state.entryPoint.library().children("surahs/1-20") }
        assertThat(surahs.first().title).startsWith("1. ")
        assertThat(all[17].mediaMetadata.title.toString()).startsWith("18. ")
    }

    @Test fun juzRecitersPlansAndDownloadsAreShortLists() {
        assertThat(ids("juz")).containsExactly("juzs/1-10", "juzs/11-20", "juzs/21-30").inOrder()
        assertThat(ids("juzs/21-30")).isEqualTo((21..30).map { "juz/$it" })
        val reciters = ids("reciters")
        assertThat(reciters).hasSize(17)
        assertThat(reciters).contains("reciter/9")
        assertThat(reciters).contains("reciter/1030")
        assertThat(ids("reciter/9")).hasSize(6)
        assertThat(ids("reciter/9/1-20")).isEqualTo((1..20).map { "rs/9/$it" })
        // Every approved plan is here.
        assertThat(ids("plans")).containsExactly("plan/ramadan_khatmah", "plan/kahf_friday", "plan/mulk_sleep", "plan/kursi_muawwidhat", "plan/ruqyah").inOrder()
        // Nothing is downloaded on a clean install: the folder says so instead of being empty.
        assertThat(ids("downloads").single()).startsWith("notice/")
    }

    @Test fun voiceAndTypedRequestsFindSurahsReciterJuzAndPlansInBothLanguages() = runBlocking {
        val library = state.entryPoint.library()
        suspend fun best(q: String?) = library.resolveVoiceRequest(q)
        assertThat(best("سورة الكهف")).isEqualTo("surah/18")
        assertThat(best("شغّل سورة الكهف")).isEqualTo("surah/18")
        assertThat(best("Surah al-Kahf")).isEqualTo("surah/18")
        assertThat(best("play surah al kahf")).isEqualTo("surah/18")
        assertThat(best("surah kahaf")).isEqualTo("surah/18")
        assertThat(best("Surah Yaseen")).isEqualTo("surah/36")
        assertThat(best("سورة يس")).isEqualTo("surah/36")
        assertThat(best("al mulk")).isEqualTo("surah/67")
        assertThat(best("سورة الملك")).isEqualTo("surah/67")
        assertThat(best("surah 55")).isEqualTo("surah/55")
        // By reciter, in either script.
        assertThat(best("سورة الكهف بصوت السديس")).isEqualTo("rs/3/18")
        assertThat(best("Surah Al-Kahf by Sudais")).isEqualTo("rs/3/18")
        assertThat(best("سورة مريم المنشاوي")).isIn(listOf("rs/9/19", "rs/168/19"))
        assertThat(best("Juz 30")).isEqualTo("juz/30")
        assertThat(best("الجزء 30")).isEqualTo("juz/30")
        // A reciter alone starts from the beginning with him.
        assertThat(best("Sudais")).isEqualTo("rs/3/1")
        // Nothing recognisable: no guess is made.
        assertThat(best("some pop song")).isNull()
        // Nothing named and nothing listened to yet: start at the beginning.
        assertThat(best(null)).isEqualTo("surah/1")
    }

    @Test fun searchThroughTheBrowserReturnsResults() {
        val count = onMain { browser.search("سورة الكهف", null) }.get(30, TimeUnit.SECONDS)
        assertThat(count.resultCode).isEqualTo(androidx.media3.session.LibraryResult.RESULT_SUCCESS)
        val results = onMain { browser.getSearchResult("سورة الكهف", 0, 10, null) }.get(30, TimeUnit.SECONDS).value!!
        assertThat(results.map { it.mediaId }).contains("surah/18")
    }

    @Test fun choosingASurahOrSpeakingARequestStartsItInTheAppsPlayer() {
        val engine = state.entryPoint.engine()
        onMain {
            browser.setMediaItem(MediaItem.Builder().setMediaId("surah/112").build())
            browser.prepare()
            browser.play()
        }
        waitFor { engine.state.value.let { it.active && it.surah == 112 } }
        // "Play Surah an-Nas by as-Sudais", as the assistant delivers it.
        onMain {
            browser.setMediaItem(
                MediaItem.Builder().setRequestMetadata(MediaItem.RequestMetadata.Builder().setSearchQuery("سورة الناس السديس").build()).build(),
            )
            browser.prepare()
            browser.play()
        }
        waitFor { engine.state.value.let { it.active && it.surah == 114 && it.reciter?.id == 3 } }
    }

    @Test fun aPlanPlaysItsPassagesAndCustomActionsWork() {
        val engine = state.entryPoint.engine()
        onMain { browser.setMediaItem(MediaItem.Builder().setMediaId("plan/kursi_muawwidhat").build()) }
        waitFor { engine.state.value.let { it.active && it.surah == 2 && it.repeat.rangeEnd?.ayah == 255 } }
        val playlist = state.entryPoint.playlist().state.value
        assertThat(playlist.id).isEqualTo("plan/kursi_muawwidhat")
        assertThat(playlist.segments.map { it.from.surah }).containsExactly(2, 112, 113, 114).inOrder()
        assertThat(playlist.segments.map { it.repeat }).containsExactly(1, 3, 3, 3).inOrder()
        // "Next surah" moves to the next passage of the plan.
        onMain { browser.sendCustomCommand(SessionCommand("com.almushaf.app.NEXT_SURAH", Bundle.EMPTY), Bundle.EMPTY) }.get(30, TimeUnit.SECONDS)
        waitFor { engine.state.value.surah == 112 && engine.state.value.repeat.rangeRepeats == 3 }
        // Repeat turns on for the surah being played, and off again.
        onMain { browser.sendCustomCommand(SessionCommand("com.almushaf.app.REPEAT", Bundle.EMPTY), Bundle.EMPTY) }.get(30, TimeUnit.SECONDS)
        waitFor { engine.state.value.repeat.rangeRepeats == RepeatSettings.FOREVER }
        onMain { browser.sendCustomCommand(SessionCommand("com.almushaf.app.REPEAT", Bundle.EMPTY), Bundle.EMPTY) }.get(30, TimeUnit.SECONDS)
        waitFor { engine.state.value.repeat.isDefault }
        // Another reciter, same place.
        val before = engine.state.value.reciter!!.id
        onMain { browser.sendCustomCommand(SessionCommand("com.almushaf.app.RECITER", Bundle.EMPTY), Bundle.EMPTY) }.get(30, TimeUnit.SECONDS)
        waitFor { engine.state.value.reciter?.id != before && engine.state.value.surah == 112 }
        onMain { browser.sendCustomCommand(SessionCommand("com.almushaf.app.STOP", Bundle.EMPTY), Bundle.EMPTY) }.get(30, TimeUnit.SECONDS)
        waitFor { !engine.state.value.active }
    }

    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < end) {
            if (onMain(condition)) return
            Thread.sleep(200)
        }
        throw AssertionError("condition not met within 30 s; engine state = ${state.entryPoint.engine().state.value.let { "active=${it.active} surah=${it.surah} reciter=${it.reciter?.id} repeat=${it.repeat}" }}")
    }
}
