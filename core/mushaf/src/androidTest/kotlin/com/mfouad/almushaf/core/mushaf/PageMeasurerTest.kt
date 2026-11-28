package com.mfouad.almushaf.core.mushaf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.database.MushafDatabaseProvider
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.FontSource
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.PageLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageMeasurerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val typefaces = MushafTypefaces(context)
    private val repo = MushafRepository(MushafDatabaseProvider(context), Dispatchers.IO)
    private val id = MushafId.HAFS_MADINAH_1422
    private val width = 1080f
    private val height = 2000f
    private val padding = 40f

    private fun layout(page: Int): PageLayout = runBlocking { repo.page(id, page)!! }

    private fun fonts(pageFont: Typeface?): PageFonts {
        val basmala = layout(1).lines.first { it.type == LineType.AYAH }.words.filter { it.key == AyahKey(1, 1) && !it.isAyahEnd }
        return PageFonts(
            page = pageFont,
            fallback = typefaces.unicodeHafs,
            surahNames = typefaces.surahNames,
            basmalaFont = typefaces.load(FontSource.Asset("mushaf/hafs_madinah_1422/p1.ttf")),
            basmala = basmala,
            lineWidthEm = 15.7456f,
        )
    }

    private fun pageFont(page: Int) = typefaces.load(FontSource.Asset("mushaf/hafs_madinah_1422/p$page.ttf"))!!

    @Test fun fullLinesAreFlushWithBothEdgesOfTheColumn() {
        val measured = PageMeasurer.measure(layout(3), width, height, padding, fonts(pageFont(3)))
        assertThat(measured.usesPageFont).isTrue()
        assertThat(measured.lines).hasSize(15)
        for (line in measured.lines) {
            assertThat(line.words.first().right).isWithin(1f).of(width - padding)
            assertThat(line.words.last().left).isWithin(1f).of(padding)
        }
    }

    @Test fun wordsRunRightToLeftWithoutOverlap() {
        val measured = PageMeasurer.measure(layout(3), width, height, padding, fonts(pageFont(3)))
        for (line in measured.lines) {
            for (i in 1 until line.words.size) {
                assertThat(line.words[i].right).isAtMost(line.words[i - 1].left + 0.5f)
                assertThat(line.words[i].left).isLessThan(line.words[i].right)
            }
        }
    }

    @Test fun shortLinesAreCentred() {
        val measured = PageMeasurer.measure(layout(1), width, height, padding, fonts(pageFont(1)))
        for (line in measured.lines.filter { it.line.type == LineType.AYAH }) {
            val left = line.words.last().left
            val right = line.words.first().right
            assertThat((left + right) / 2f).isWithin(1.5f).of(width / 2f)
            assertThat(right - left).isLessThan(width - 2 * padding)
        }
    }

    @Test fun linesFillTheHeightEvenlyAndNeverCollide() {
        val measured = PageMeasurer.measure(layout(3), width, height, padding, fonts(pageFont(3)))
        assertThat(measured.height).isEqualTo(height)
        for (i in 1 until measured.lines.size) {
            assertThat(measured.lines[i].top).isWithin(0.01f).of(measured.lines[i - 1].bottom)
        }
        // A short viewport (landscape) makes the page taller than the screen instead of squeezing lines.
        val landscape = PageMeasurer.measure(layout(3), width, 500f, padding, fonts(pageFont(3)))
        assertThat(landscape.height).isGreaterThan(500f)
        assertThat(landscape.linePitch).isAtLeast(landscape.fontSize * 1.7f)
    }

    @Test fun hitTestingFindsTheWordUnderAPoint() {
        val measured = PageMeasurer.measure(layout(3), width, height, padding, fonts(pageFont(3)))
        for (line in measured.lines) {
            for (box in line.words) {
                val hit = measured.wordAt((box.left + box.right) / 2f, (line.top + line.bottom) / 2f)
                assertThat(hit).isSameInstanceAs(box)
            }
        }
        // A tap in the margin resolves to the nearest word of that line.
        val firstLine = measured.lines.first()
        assertThat(measured.wordAt(width - 1f, firstLine.top + 1f)).isSameInstanceAs(firstLine.words.first())
    }

    @Test fun fallbackFontStillFitsTheColumn() {
        val measured = PageMeasurer.measure(layout(300), width, height, padding, fonts(null))
        assertThat(measured.usesPageFont).isFalse()
        for (line in measured.lines.filter { it.line.type == LineType.AYAH }) {
            assertThat(line.words.first().right).isAtMost(width - padding + 1f)
            assertThat(line.words.last().left).isAtLeast(padding - 1f)
        }
    }

    @Test fun drawsEveryKindOfLineWithoutError() {
        val drawer = PageDrawer()
        val colors = PageColors(ink = 0xFF000000.toInt(), accent = 0xFF8A6A2F.toInt(), selection = 0x330F4C3A)
        for ((page, font) in listOf(1 to pageFont(1), 2 to pageFont(2), 3 to pageFont(3), 604 to null)) {
            val f = fonts(font)
            val measured = PageMeasurer.measure(layout(page), width, height, padding, f)
            val bitmap = Bitmap.createBitmap(width.toInt(), measured.height.toInt(), Bitmap.Config.ARGB_8888)
            val firstAyah = measured.layout.firstAyahId
            drawer.draw(Canvas(bitmap), measured, f, colors, fills = mapOf(firstAyah to 0x33FF0000), wordFill = WordFill(firstAyah, 1, 0x3300FF00))
            // Something was actually painted.
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            assertThat(pixels.count { it != 0 }).isGreaterThan(1000)
            bitmap.recycle()
        }
    }

    @Test fun surahNameGlyphsFollowTheFontsNumbering() {
        assertThat(MushafTypefaces.surahNameGlyph(1)).isEqualTo("")
        assertThat(MushafTypefaces.surahNameGlyph(10)).isEqualTo("")
        assertThat(MushafTypefaces.surahNameGlyph(114)).isEqualTo("")
    }
}

@RunWith(AndroidJUnit4::class)
class WordHitTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val typefaces = MushafTypefaces(context)
    private val repo = MushafRepository(MushafDatabaseProvider(context), Dispatchers.IO)

    @Test fun marginsAndHeaderLinesAreNotWords() {
        val layout = runBlocking { repo.page(MushafId.HAFS_MADINAH_1422, 50)!! }
        val fonts = PageFonts(
            page = typefaces.load(FontSource.Asset("mushaf/hafs_madinah_1422/p3.ttf")), fallback = typefaces.unicodeHafs,
            surahNames = typefaces.surahNames, basmalaFont = null, basmala = emptyList(), lineWidthEm = 15.7456f,
        )
        val m = PageMeasurer.measure(layout, 1080f, 2000f, 40f, fonts)
        val textLine = m.lines.first { it.line.type == LineType.AYAH }
        val y = (textLine.top + textLine.bottom) / 2f
        val box = textLine.words[1]
        assertThat(m.wordExactlyAt((box.left + box.right) / 2f, y)).isSameInstanceAs(box)
        // Outside the text column: the margin, not a word.
        assertThat(m.wordExactlyAt(2f, y)).isNull()
        assertThat(m.wordExactlyAt(1078f, y)).isNull()
        // The surah banner and the basmala are not words.
        val header = m.lines.first { it.line.type == LineType.SURAH_HEADER }
        assertThat(m.wordExactlyAt(540f, (header.top + header.bottom) / 2f)).isNull()
    }
}
