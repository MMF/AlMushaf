package com.mfouad.almushaf.core.audio

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimingTest {
    // Shape of the Quran.com audio API response, with integer and decimal timestamps mixed as it serves them.
    private val json = """
        {"audio_files":[{"id":911,"chapter_id":1,"audio_url":"https://example.org/1.mp3","duration":46000,
        "verse_timings":[
          {"verse_key":"1:1","timestamp_from":0,"timestamp_to":6090,"duration":6090,
           "segments":[[1,0,580],[2,580,1409],[3,1409.0,2502.0],[4,2502,5840]]},
          {"verse_key":"1:2","timestamp_from":6090,"timestamp_to":11680,"duration":5590,
           "segments":[[1,6025,7025],[2,7025,7885],[3,7885,8515],[4,8515,11550],[5]]},
          {"verse_key":"1:3","timestamp_from":11680,"timestamp_to":16000,"duration":4320,"segments":[]}
        ]}]}
    """.trimIndent()

    private val timing = SurahTiming.parse(1, json)!!

    @Test fun parsesAyatInOrder() {
        assertThat(timing.ayat.map { it.ayah }).containsExactly(1, 2, 3).inOrder()
        assertThat(timing.ayah(2)!!.fromMs).isEqualTo(6090)
        assertThat(timing.ayah(9)).isNull()
    }

    @Test fun findsTheAyahAtAPosition() {
        assertThat(timing.ayahAt(0)!!.ayah).isEqualTo(1)
        assertThat(timing.ayahAt(6089)!!.ayah).isEqualTo(1)
        assertThat(timing.ayahAt(6090)!!.ayah).isEqualTo(2)
        assertThat(timing.ayahAt(15_000)!!.ayah).isEqualTo(3)
        // Past the last ayah (trailing silence) still belongs to the last ayah.
        assertThat(timing.ayahAt(99_000)!!.ayah).isEqualTo(3)
    }

    @Test fun findsTheWordAtAPosition() {
        val first = timing.ayah(1)!!
        assertThat(first.wordAt(0)).isEqualTo(1)
        assertThat(first.wordAt(600)).isEqualTo(2)
        assertThat(first.wordAt(2000)).isEqualTo(3)
        assertThat(first.wordAt(5000)).isEqualTo(4)
        // In the pause after the last word, it stays on the last word.
        assertThat(first.wordAt(6000)).isEqualTo(4)
        assertThat(first.hasWords).isTrue()
        // Malformed segments are skipped; an ayah without segments reports no word.
        assertThat(timing.ayah(2)!!.wordAt(9000)).isEqualTo(4)
        assertThat(timing.ayah(3)!!.hasWords).isFalse()
        assertThat(timing.ayah(3)!!.wordAt(12_000)).isEqualTo(0)
    }

    @Test fun rejectsUnusableResponses() {
        assertThat(SurahTiming.parse(1, "not json")).isNull()
        assertThat(SurahTiming.parse(1, """{"audio_files":[]}""")).isNull()
        assertThat(SurahTiming.parse(1, """{"audio_files":[{"verse_timings":[]}]}""")).isNull()
    }
}
