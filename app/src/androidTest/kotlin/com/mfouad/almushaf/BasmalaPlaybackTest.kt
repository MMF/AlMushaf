package com.mfouad.almushaf

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.model.AyahKey
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What the player is given to play: the basmala before every surah recited from its beginning,
 * where the surah's file does not have it (decision 128). Nothing has to be heard for this, so
 * it needs no network: the queue is looked at as soon as it is set.
 */
@RunWith(AndroidJUnit4::class)
class BasmalaPlaybackTest {
    @get:Rule val state = AppStateRule()

    private val engine get() = state.entryPoint.engine()

    /** Media ids of the queue after asking for [from], and the item the player is on. */
    private fun queueFor(from: AyahKey, reciter: Int, repeat: RepeatSettings? = null): Pair<List<String>, Int> {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync { engine.play(from, reciter, repeat) }
        var result: Pair<List<String>, Int> = emptyList<String>() to -1
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            instrumentation.runOnMainSync {
                val p = engine.sessionPlayer
                result = (0 until p.mediaItemCount).map { p.getMediaItemAt(it).mediaId } to p.currentMediaItemIndex
            }
            if (result.first.isNotEmpty() && result.first.first().substringAfter('/').substringBefore('/') == from.surah.toString()) break
            Thread.sleep(100)
        }
        return result
    }

    @After fun stop() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { engine.stop() }
    }

    @Test fun aSurahFromItsBeginningOpensWithTheBasmalaAndSoDoThoseAfterIt() {
        // al-Afasy (Quran.com): no file has the basmala.
        val (items, index) = queueFor(AyahKey(112, 1), reciter = 7)
        assertThat(items).containsExactly("7/112/basmala", "7/112", "7/113/basmala", "7/113", "7/114/basmala", "7/114").inOrder()
        assertThat(index).isEqualTo(0)
        // The surah is shown from the start, on its first ayah.
        assertThat(engine.state.value.surah).isEqualTo(112)
        assertThat(engine.state.value.ayah).isEqualTo(1)
    }

    @Test fun fromTheMiddleOfASurahThereIsNoBasmalaBeforeItButThereIsBeforeTheNext() {
        val (items, _) = queueFor(AyahKey(2, 255), reciter = 7)
        assertThat(items).containsExactly("7/2", "7/3/basmala", "7/3", "7/4/basmala", "7/4").inOrder()
    }

    @Test fun atTawbahHasNoneAndAlFatihahIsNotGivenASecondOne() {
        val (tawbah, _) = queueFor(AyahKey(8, 1), reciter = 7)
        assertThat(tawbah).containsExactly("7/8/basmala", "7/8", "7/9", "7/10/basmala", "7/10").inOrder()
        val (fatihah, _) = queueFor(AyahKey(1, 1), reciter = 7)
        assertThat(fatihah).containsExactly("7/1", "7/2/basmala", "7/2", "7/3/basmala", "7/3").inOrder()
    }

    @Test fun recitersWhoseFilesHaveTheBasmalaAreNotGivenASecondOne() {
        // Saad al-Ghamdi (mp3quran.net): every file opens with it.
        val (ghamdi, _) = queueFor(AyahKey(112, 1), reciter = 1030)
        assertThat(ghamdi).containsExactly("1030/112", "1030/113", "1030/114").inOrder()
        // Ali Jaber (mp3quran.net): every file but that of Maryam opens with it.
        val (jaber, _) = queueFor(AyahKey(18, 1), reciter = 1076)
        assertThat(jaber).containsExactly("1076/18", "1076/19/basmala", "1076/19", "1076/20").inOrder()
        // Yasser ad-Dussary: in his files up to an-Naba, not after.
        val (dussary, _) = queueFor(AyahKey(77, 1), reciter = 97)
        assertThat(dussary).containsExactly("97/77", "97/78", "97/79/basmala", "97/79").inOrder()
    }

    @Test fun aRepeatedPassageThatBeginsASurahStartsWithTheBasmala() {
        // As the plans do: al-Ikhlas three times.
        val range = RepeatSettings(rangeStart = AyahKey(112, 1), rangeEnd = AyahKey(112, 4), rangeRepeats = 3)
        val (items, index) = queueFor(AyahKey(112, 1), reciter = 7, repeat = range)
        assertThat(items.take(2)).containsExactly("7/112/basmala", "7/112").inOrder()
        assertThat(index).isEqualTo(0)
    }
}
