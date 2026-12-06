package com.mfouad.almushaf.feature.reader

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.PagePalette
import kotlin.math.roundToInt

/** Room the border takes on each side of the page, the gap to the text included. */
private val BORDER_SPACE = 15.dp
private val BORDER_INSET = 4.dp
private val BAND = 8.dp

/** The border's colours: those of the frame a surah's name sits in (`surah_banner.webp`). */
private class BorderColors(val band: Color, val line: Color, val leaf: Color, val light: Color)

private fun borderColors(palette: PagePalette) = if (palette.isDark) {
    BorderColors(band = Color(0xFF6B5846), line = Color(0xFFD9C8B4), leaf = Color(0xFF4B4743), light = palette.background)
} else {
    BorderColors(band = Color(0xFFBD9B7C), line = Color(0xFF251914), leaf = Color(0xFFD0CCC9), light = Color(0xFFF4EAE2))
}

/**
 * A printed mushaf's frame around the text: an ochre band between dark rules, set with grey
 * lozenges and light beads, a knot in each corner and a hairline inside. The text is moved in
 * to make room for it.
 */
internal fun Modifier.pageBorder(palette: PagePalette): Modifier {
    val colors = borderColors(palette)
    return drawBehind { drawPageBorder(colors) }.padding(BORDER_SPACE)
}

private fun DrawScope.drawPageBorder(c: BorderColors) {
    val inset = BORDER_INSET.toPx()
    val band = BAND.toPx()
    val hair = 1.dp.toPx()
    val w = size.width - inset * 2
    val h = size.height - inset * 2
    if (w <= band * 4 || h <= band * 4) return
    val origin = Offset(inset, inset)

    // The band, as a frame: its middle is left to the page.
    drawRect(c.band, origin + Offset(band / 2, band / 2), Size(w - band, h - band), style = Stroke(band))
    // A light thread along the middle of the band.
    drawRect(c.light, origin + Offset(band / 2, band / 2), Size(w - band, h - band), style = Stroke(hair * 0.8f))
    // Dark rules on both edges of the band, and a hairline inside it.
    drawRect(c.line, origin, Size(w, h), style = Stroke(hair))
    drawRect(c.line, origin + Offset(band, band), Size(w - band * 2, h - band * 2), style = Stroke(hair))
    val gap = band + hair * 2.5f
    drawRect(c.band, origin + Offset(gap, gap), Size(w - gap * 2, h - gap * 2), style = Stroke(hair * 0.8f))

    fun lozenge(center: Offset, along: Float, across: Float, horizontal: Boolean, fill: Color) {
        val dx = if (horizontal) along else across
        val dy = if (horizontal) across else along
        val path = Path().apply {
            moveTo(center.x - dx, center.y); lineTo(center.x, center.y - dy)
            lineTo(center.x + dx, center.y); lineTo(center.x, center.y + dy); close()
        }
        drawPath(path, fill)
        drawPath(path, c.line, style = Stroke(hair * 0.7f))
    }

    fun side(from: Offset, length: Float, horizontal: Boolean) {
        val count = (length / (band * 2.6f)).roundToInt().coerceAtLeast(1)
        val step = length / count
        for (i in 0 until count) {
            val at = step * (i + 0.5f)
            val center = if (horizontal) from + Offset(at, 0f) else from + Offset(0f, at)
            lozenge(center, step * 0.30f, band * 0.30f, horizontal, c.leaf)
            if (i > 0) {
                val bead = if (horizontal) from + Offset(step * i, 0f) else from + Offset(0f, step * i)
                drawCircle(c.light, band * 0.13f, bead)
                drawCircle(c.line, band * 0.13f, bead, style = Stroke(hair * 0.6f))
            }
        }
    }
    val run = band     // the corners keep their own ornament
    side(origin + Offset(run, band / 2), w - run * 2, horizontal = true)
    side(origin + Offset(run, h - band / 2), w - run * 2, horizontal = true)
    side(origin + Offset(band / 2, run), h - run * 2, horizontal = false)
    side(origin + Offset(w - band / 2, run), h - run * 2, horizontal = false)

    for (corner in listOf(Offset(0f, 0f), Offset(w - band, 0f), Offset(0f, h - band), Offset(w - band, h - band))) {
        val at = origin + corner
        drawRect(c.leaf, at, Size(band, band))
        drawRect(c.line, at, Size(band, band), style = Stroke(hair))
        lozenge(at + Offset(band / 2, band / 2), band * 0.32f, band * 0.32f, true, c.light)
    }
}
