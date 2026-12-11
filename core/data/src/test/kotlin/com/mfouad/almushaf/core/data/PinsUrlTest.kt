package com.mfouad.almushaf.core.data

import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.After
import org.junit.Test

/** File names use plain digits whatever the phone's language: an Arabic phone once asked for "٠٢٣.json.gz". */
class PinsUrlTest {
    private val saved = Locale.getDefault()

    @After fun restore() = Locale.setDefault(saved)

    @Test fun `surah file name uses plain digits on an Arabic phone`() {
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        val pins = LibraryPins(version = "1", baseUrl = "https://h/lib", works = emptyMap())
        assertThat(pins.url("ibn-kathir", 23)).isEqualTo("https://h/lib/ibn-kathir/023.json.gz")
    }
}
