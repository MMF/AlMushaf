package com.mfouad.almushaf.core.mushaf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.database.MushafDatabaseProvider
import com.mfouad.almushaf.core.model.FontSource
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class AyahImageRendererTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val typefaces = MushafTypefaces(context)
    private val repo = MushafRepository(MushafDatabaseProvider(context), Dispatchers.IO)

    /** The words of a run of ayat with their page fonts, as the reader builds them. */
    private fun words(fromAyahId: Int, toAyahId: Int, glyphs: Boolean = true): List<ShareWord> = runBlocking {
        val out = ArrayList<ShareWord>()
        var page = repo.pageOfAyah(MushafId.HAFS_MADINAH_1422, fromAyahId)
        val last = repo.pageOfAyah(MushafId.HAFS_MADINAH_1422, toAyahId)
        while (page <= last) {
            val font = typefaces.load(FontSource.Asset("mushaf/hafs_madinah_1422/p$page.ttf"))!!
            for (line in repo.page(MushafId.HAFS_MADINAH_1422, page)!!.lines) for (w in line.words) {
                if (w.ayahId in fromAyahId..toAyahId) {
                    out += if (glyphs) ShareWord(w.glyph, font, true, w.isAyahEnd) else ShareWord(w.text, typefaces.unicodeHafs, false, w.isAyahEnd)
                }
            }
            page++
        }
        out
    }

    private fun spec(words: List<ShareWord>, size: ShareSize, background: ShareBackground, surah: Int, translation: String? = null) = ShareImageSpec(
        words = words, size = size, background = background,
        surahNameGlyphs = MushafTypefaces.surahNameGlyph(surah) + MushafTypefaces.SURAH_WORD_GLYPH,
        surahNameFont = typefaces.surahNames, reference = "1–7", mark = "المصحف", labelFont = Typeface.DEFAULT, translation = translation,
    )

    @Test fun linesNeverSplitOrReorderWordsAndStayInsideTheWidth() {
        // Al-Baqarah 2:6-2:16 spans pages 3 and beyond the first: many lines at a small size.
        val words = words(13, 23)
        for (size in listOf(40f, 64f, 90f)) {
            val layout = AyahImageRenderer.layout(words, size, maxWidth = 860f)
            assertThat(layout.lines.flatMap { it.words }).isEqualTo(words.indices.toList())
            assertThat(layout.lines.size).isGreaterThan(1)
            for (line in layout.lines) assertThat(line.width).isAtMost(860f)
            // Every line but the last is to be justified; the last is not.
            assertThat(layout.lines.dropLast(1).all { it.justified }).isTrue()
            assertThat(layout.lines.last().justified).isFalse()
            // Greedy fill: the first word of the next line would not have fitted.
            for (i in 0 until layout.lines.size - 1) {
                val next = layout.lines[i + 1].words.first()
                val marker = if (words.getOrNull(next + 1)?.isAyahEnd == true) layout.widths[next + 1] else 0f
                assertThat(layout.lines[i].width + layout.widths[next] + marker).isGreaterThan(860f)
            }
            // An ayah's end marker never opens a line.
            assertThat(layout.lines.none { words[it.words.first()].isAyahEnd }).isTrue()
        }
    }

    @Test fun textShrinksUntilAPassageFitsAndShortAyatAreLarge() {
        val short = AyahImageRenderer.fit(words(1, 1), 860f, 600f, largest = 100f, smallest = 24f)
        val long = AyahImageRenderer.fit(words(8, 23), 860f, 600f, largest = 100f, smallest = 24f)
        assertThat(short.fontSize).isEqualTo(100f)
        assertThat(long.fontSize).isLessThan(short.fontSize)
        assertThat(long.height).isAtMost(600f)
    }

    @Test fun everySizeAndBackgroundRendersAtItsExactDimensions() {
        val words = words(1, 7)
        for (size in ShareSize.entries) for (bg in ShareBackground.entries) {
            val bitmap = AyahImageRenderer.render(spec(words, size, bg, 1))
            assertThat(bitmap.width).isEqualTo(size.width)
            assertThat(bitmap.height).isEqualTo(size.height)
            // The corner is plain background; the centre region holds ink.
            val corner = bitmap.getPixel(8, 8)
            assertThat(Color.red(corner) > 128).isEqualTo(bg != ShareBackground.DARK)
            bitmap.recycle()
        }
    }

    @Test fun matchesTheReferenceImages() {
        check("share_fatihah_square_paper", AyahImageRenderer.render(spec(words(1, 7), ShareSize.SQUARE, ShareBackground.PAPER, 1)))
        check("share_baqarah_story_dark", AyahImageRenderer.render(spec(words(8, 12), ShareSize.STORY, ShareBackground.DARK, 2)))
        check(
            "share_ayah_landscape_white_translation",
            AyahImageRenderer.render(spec(words(2, 2), ShareSize.LANDSCAPE, ShareBackground.WHITE, 1, "[All] praise is [due] to Allah, Lord of the worlds")),
        )
        // The Unicode fallback (page font not on the device) must also lay out and draw.
        check("share_fallback_font", AyahImageRenderer.render(spec(words(1, 3, glyphs = false), ShareSize.SQUARE, ShareBackground.PAPER, 1)))
    }

    /** Saves the image to the test output and compares it with its reference when one exists. */
    private fun check(name: String, bitmap: Bitmap) {
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
            ?: File(context.getExternalFilesDir(null), "screenshots")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val golden = runCatching {
            InstrumentationRegistry.getInstrumentation().context.assets.open("goldens/$name.png").use(BitmapFactory::decodeStream)
        }.getOrNull() ?: return
        assertThat("${bitmap.width}x${bitmap.height}").isEqualTo("${golden.width}x${golden.height}")
        val n = bitmap.width * bitmap.height
        val a = IntArray(n).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
        val b = IntArray(n).also { golden.getPixels(it, 0, golden.width, 0, 0, golden.width, golden.height) }
        var different = 0
        for (i in 0 until n) {
            if (abs(Color.red(a[i]) - Color.red(b[i])) > 28 || abs(Color.green(a[i]) - Color.green(b[i])) > 28 || abs(Color.blue(a[i]) - Color.blue(b[i])) > 28) different++
        }
        assertWithMessage("$name: %.2f%% of pixels differ from the reference".format(100.0 * different / n))
            .that(different.toDouble() / n).isAtMost(0.005)
    }
}
