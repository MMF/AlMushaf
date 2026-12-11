package com.mfouad.almushaf.core.audio

import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.After
import org.junit.Test

/** Timing file names use plain digits whatever the phone's language. */
class AudioPinsUrlTest {
    private val saved = Locale.getDefault()

    @After fun restore() = Locale.setDefault(saved)

    @Test fun `timing file name uses plain digits on an Arabic phone`() {
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        val pins = AudioPins(version = "1", timingsBaseUrl = "https://h/t", timings = emptyMap(), audio = emptyMap())
        assertThat(pins.timingUrl(7, 23)).isEqualTo("https://h/t/7/023.json.gz")
    }
}
