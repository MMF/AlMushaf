package com.mfouad.almushaf.core.mushaf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith

/** The bundled colour (tajweed) page fonts load on this device and really draw in colour. */
@RunWith(AndroidJUnit4::class)
class TajweedFontTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun colours(typeface: Typeface, text: String): Set<Int> {
        val bitmap = Bitmap.createBitmap(1200, 300, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textSize = 120f; color = Color.BLACK }
        canvas.drawText(text, 20f, 200f, paint)
        val out = HashSet<Int>()
        val pixels = IntArray(1200 * 300).also { bitmap.getPixels(it, 0, 1200, 0, 0, 1200, 300) }
        // Strongly coloured pixels only: anti-aliased greys do not count.
        for (p in pixels) {
            val r = Color.red(p); val g = Color.green(p); val b = Color.blue(p)
            if (maxOf(r, g, b) - minOf(r, g, b) > 90) out += Color.rgb(r / 64, g / 64, b / 64)
        }
        return out
    }

    @Test fun everyBundledColourFontLoadsAndDrawsItsOwnGlyphs() {
        for (page in 1..3) {
            val path = "mushaf/hafs_madinah_1422_tajweed/p$page.ttf"
            val typeface = Typeface.Builder(context.assets, path).build()
            assertWithMessage("page $page font must be accepted by the system").that(typeface).isNotNull()
            // A page glyph drawn with the page font differs from the same code drawn with the system font.
            val code = "ﱁﱂﱃ"
            val own = Paint().apply { this.typeface = typeface; textSize = 100f }.measureText(code)
            val system = Paint().apply { this.typeface = Typeface.DEFAULT; textSize = 100f }.measureText(code)
            assertWithMessage("page $page: the font's own glyphs are used").that(own).isNotEqualTo(system)
        }
    }

    @Test fun aPageOfTheColourFontShowsColourOnSupportedSystems() {
        if (android.os.Build.VERSION.SDK_INT < 29) return // colour layers are drawn from Android 10
        val typeface = Typeface.Builder(context.assets, "mushaf/hafs_madinah_1422_tajweed/p3.ttf").build()!!
        val text = (0xFC41..0xFC80).joinToString("") { it.toChar().toString() }
        assertThat(colours(typeface, text)).isNotEmpty()
        // The plain font of the same page draws no colour at all.
        val plain = Typeface.createFromAsset(context.assets, "mushaf/hafs_madinah_1422/p3.ttf")
        assertThat(colours(plain, text)).isEmpty()
    }
}
