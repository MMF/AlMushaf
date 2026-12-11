package com.mfouad.almushaf.feature.tafsir

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TafsirSpeakerTest {
    @Test fun `short text is one piece`() {
        assertThat(TafsirSpeaker.pieces("الحمد لله.", 100)).containsExactly("الحمد لله.")
    }

    @Test fun `long text is cut at sentence ends and nothing is lost`() {
        val sentence = "هذه جملة من التفسير فيها كلمات كثيرة. "
        val text = sentence.repeat(200).trim()
        val pieces = TafsirSpeaker.pieces(text, 500)
        assertThat(pieces.size).isGreaterThan(1)
        assertThat(pieces.all { it.length <= 500 }).isTrue()
        assertThat(pieces.dropLast(1).all { it.endsWith(".") }).isTrue()
        assertThat(pieces.joinToString(" ").replace(" ", "")).isEqualTo(text.replace(" ", ""))
    }

    @Test fun `text without punctuation is cut at spaces`() {
        val text = "كلمة ".repeat(400).trim()
        val pieces = TafsirSpeaker.pieces(text, 300)
        assertThat(pieces.all { it.length <= 300 && !it.startsWith(" ") }).isTrue()
        assertThat(pieces.joinToString(" ")).isEqualTo(text)
    }
}
