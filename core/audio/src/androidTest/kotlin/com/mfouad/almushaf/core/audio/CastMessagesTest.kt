package com.mfouad.almushaf.core.audio

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.audio.cast.CastMessages
import com.mfouad.almushaf.core.audio.cast.TvMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith

/** The messages the TV receiver reads (cast-receiver/receiver.js): field names and shapes are a contract. */
@RunWith(AndroidJUnit4::class)
class CastMessagesTest {
    private fun roundTrip(o: kotlinx.serialization.json.JsonObject) = Json.parseToJsonElement(o.toString()).jsonObject

    @Test fun ayahMessageCarriesTheWordsUnchangedAndInOrder() {
        val words = listOf("aّ", "b", "c")
        val m = roundTrip(CastMessages.ayah("S", 2, 255, words, "M", 2, "R", 0.5f, true, null))
        assertThat(m["type"]!!.jsonPrimitive.content).isEqualTo("ayah")
        assertThat(m["words"]!!.jsonArray.map { it.jsonPrimitive.content }).isEqualTo(words)
        assertThat(m["marker"]!!.jsonPrimitive.content).isEqualTo("M")
        assertThat(m["surah"]!!.jsonPrimitive.content).isEqualTo("2")
        assertThat(m["ayah"]!!.jsonPrimitive.content).isEqualTo("255")
        assertThat(m["word"]!!.jsonPrimitive.content).isEqualTo("2")
        assertThat(m["playing"]!!.jsonPrimitive.content).isEqualTo("true")
        assertThat(m["translation"]).isEqualTo(JsonNull)
    }

    @Test fun progressIsClampedToARatio() {
        assertThat(roundTrip(CastMessages.ayah("S", 1, 1, emptyList(), "", 0, null, 7f, false, "t"))["progress"]!!.jsonPrimitive.content.toFloat()).isEqualTo(1f)
        assertThat(roundTrip(CastMessages.highlight(1, 1, -3f, true, null))["progress"]!!.jsonPrimitive.content.toFloat()).isEqualTo(0f)
    }

    @Test fun pageMessageCarriesGlyphsWithTheirAyahAndTheFontChecksum() {
        val m = roundTrip(
            CastMessages.page(
                page = 3, fontUrl = "https://h/p3.ttf", fontSha256 = "ab", surahName = "S", juz = 1, basmala = "B",
                lines = listOf(Triple(1, 2, emptyList()), Triple(2, 2, emptyList()), Triple(0, 2, listOf(Triple("ﱁ", 8, 1), Triple("ﱂ", 8, 2)))),
            ),
        )
        assertThat(m["type"]!!.jsonPrimitive.content).isEqualTo("page")
        assertThat(m["fontSha256"]!!.jsonPrimitive.content).isEqualTo("ab")
        assertThat(m["basmala"]!!.jsonPrimitive.content).isEqualTo("B")
        val lines = m["lines"]!!.jsonArray
        assertThat(lines.map { it.jsonObject["kind"]!!.jsonPrimitive.content }).containsExactly("1", "2", "0").inOrder()
        val word = lines[2].jsonObject["words"]!!.jsonArray[1].jsonArray
        assertThat(word[0].jsonPrimitive.content).isEqualTo("ﱂ")
        assertThat(word[1].jsonPrimitive.content).isEqualTo("8")
        assertThat(word[2].jsonPrimitive.content).isEqualTo("2")
    }

    @Test fun pinsAndModeMessages() {
        val p = roundTrip(CastMessages.pins(listOf(Triple("u", "h", 12L))))
        val f = p["files"]!!.jsonArray[0].jsonObject
        assertThat(f["url"]!!.jsonPrimitive.content).isEqualTo("u")
        assertThat(f["sha256"]!!.jsonPrimitive.content).isEqualTo("h")
        assertThat(f["size"]!!.jsonPrimitive.content).isEqualTo("12")
        assertThat(roundTrip(CastMessages.mode(TvMode.PAGE))["mode"]!!.jsonPrimitive.content).isEqualTo("page")
        assertThat(CastMessages.NAMESPACE).isEqualTo("urn:x-cast:com.almushaf.app")
    }
}
