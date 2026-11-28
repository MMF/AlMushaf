package com.mfouad.almushaf.core.mushaf

import android.graphics.Paint
import android.graphics.Typeface
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.model.PageLine
import com.mfouad.almushaf.core.model.PageWord

/** Typefaces and glyph data needed to draw one page. */
class PageFonts(
    /** The page's own glyph font, or null while it is not on the device. */
    val page: Typeface?,
    /** Unicode font used when [page] is null. */
    val fallback: Typeface,
    val surahNames: Typeface,
    /** Font and glyphs of the basmala (the first ayah of al-Fatihah without its end marker). */
    val basmalaFont: Typeface?,
    val basmala: List<PageWord>,
    /** Width of a full line in ems of the page font. */
    val lineWidthEm: Float,
    /** The page font carries its own colours (tajweed): ink is not applied, and dark pages invert it. */
    val colorGlyphs: Boolean = false,
    /** The picture of the surah-name frame; without it a simpler frame is drawn. */
    val banner: android.graphics.Bitmap? = null,
)

class WordBox(val word: PageWord, val left: Float, val right: Float)

class MeasuredLine(
    val line: PageLine,
    val top: Float,
    val bottom: Float,
    val baseline: Float,
    val words: List<WordBox>,
    /** Horizontal condensing applied to the glyphs of this line; 1 for almost every line. */
    val scaleX: Float,
)

class MeasuredPage(
    val layout: PageLayout,
    val width: Float,
    /** Left and right edges of the text column. */
    val contentLeft: Float,
    val contentRight: Float,
    /** Height the page needs; taller than the viewport means it scrolls. */
    val height: Float,
    val fontSize: Float,
    val linePitch: Float,
    val lines: List<MeasuredLine>,
    val usesPageFont: Boolean,
) {
    /** The word whose box contains the point, or null for margins, gaps between lines and non-text lines. */
    fun wordExactlyAt(x: Float, y: Float): WordBox? {
        val line = lines.firstOrNull { it.line.type == LineType.AYAH && y >= it.top && y < it.bottom } ?: return null
        // Half the gap between words belongs to each neighbour, so there are no dead spots inside a line.
        val first = line.words.firstOrNull() ?: return null
        val last = line.words.last()
        if (x > first.right || x < last.left) return null
        return line.words.minByOrNull { box ->
            when {
                x < box.left -> box.left - x
                x > box.right -> x - box.right
                else -> 0f
            }
        }
    }

    /** The word under a point, or the nearest word on that line. */
    fun wordAt(x: Float, y: Float): WordBox? {
        val line = lines.firstOrNull { it.line.type == LineType.AYAH && y >= it.top && y < it.bottom } ?: return null
        return line.words.minByOrNull { box ->
            when {
                x < box.left -> box.left - x
                x > box.right -> x - box.right
                else -> 0f
            }
        }
    }
}

/**
 * Lays a page out exactly as printed: every line on its own row, full lines flush to both
 * edges of the text column, short lines centred, and one box per word for hit-testing.
 */
object PageMeasurer {

    /** Smallest and largest distance between baselines, in ems. */
    private const val MIN_PITCH_EM = 1.78f
    private const val MAX_PITCH_EM = 2.45f
    private const val FALLBACK_MIN_PITCH_EM = 1.95f

    fun measure(
        layout: PageLayout,
        width: Float,
        availableHeight: Float,
        horizontalPadding: Float,
        fonts: PageFonts,
    ): MeasuredPage {
        val contentWidth = (width - 2 * horizontalPadding).coerceAtLeast(1f)
        val usesPageFont = fonts.page != null
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        paint.typeface = fonts.page ?: fonts.fallback

        val ayahLines = layout.lines.filter { it.type == LineType.AYAH }
        val fontSize: Float
        val spaceWidth: Float
        if (usesPageFont) {
            fontSize = contentWidth / fonts.lineWidthEm
            spaceWidth = 0f
        } else {
            // Size the Unicode font so the longest line of this page fills the column.
            paint.textSize = 100f
            val space = paint.measureText(" ")
            val full = ayahLines.filter { !it.centered }.ifEmpty { ayahLines }
            val widest = full.maxOfOrNull { line ->
                line.words.sumOf { paint.measureText(it.text).toDouble() }.toFloat() + space * (line.words.size - 1)
            } ?: 1f
            fontSize = minOf(100f * contentWidth / widest, contentWidth / 12f)
            spaceWidth = space * fontSize / 100f
        }
        paint.textSize = fontSize

        val lineCount = layout.linesPerPage
        val minPitch = fontSize * if (usesPageFont) MIN_PITCH_EM else FALLBACK_MIN_PITCH_EM
        val pitch = (availableHeight / lineCount).coerceIn(minPitch, maxOf(minPitch, fontSize * MAX_PITCH_EM))
        val contentHeight = pitch * lineCount
        val height = maxOf(contentHeight, availableHeight)
        val topOffset = (height - contentHeight) / 2f
        val metrics = paint.fontMetrics
        val baselineShift = (pitch - (metrics.descent + metrics.ascent)) / 2f

        val measured = layout.lines.map { line ->
            val top = topOffset + (line.number - 1) * pitch
            val boxes = if (line.type == LineType.AYAH) {
                placeWords(line, paint, usesPageFont, spaceWidth, horizontalPadding, contentWidth)
            } else {
                Placement(emptyList(), 1f)
            }
            MeasuredLine(line, top, top + pitch, top + baselineShift, boxes.words, boxes.scaleX)
        }
        return MeasuredPage(layout, width, horizontalPadding, horizontalPadding + contentWidth, height, fontSize, pitch, measured, usesPageFont)
    }

    private class Placement(val words: List<WordBox>, val scaleX: Float)

    private fun placeWords(
        line: PageLine,
        paint: Paint,
        usesPageFont: Boolean,
        spaceWidth: Float,
        left: Float,
        contentWidth: Float,
    ): Placement {
        val words = line.words
        if (words.isEmpty()) return Placement(emptyList(), 1f)
        val widths = FloatArray(words.size) { paint.measureText(if (usesPageFont) words[it].glyph else words[it].text) }
        var natural = widths.sum()
        val gaps = words.size - 1
        var scaleX = 1f
        var gap = spaceWidth
        val right: Float
        val minTotal = natural + gaps * spaceWidth
        when {
            minTotal > contentWidth -> {
                // Wider than the column: condense. Applies to a handful of lines, by a few percent.
                scaleX = contentWidth / minTotal
                for (i in widths.indices) widths[i] *= scaleX
                natural *= scaleX
                gap = spaceWidth * scaleX
                right = left + contentWidth
            }
            line.centered || gaps == 0 -> {
                right = left + (contentWidth + minTotal) / 2f
            }
            else -> {
                gap = (contentWidth - natural) / gaps
                right = left + contentWidth
            }
        }
        // Arabic runs right to left: the first word sits at the right edge.
        var cursor = right
        val boxes = ArrayList<WordBox>(words.size)
        for (i in words.indices) {
            val wordLeft = cursor - widths[i]
            boxes += WordBox(words[i], wordLeft, cursor)
            cursor = wordLeft - gap
        }
        return Placement(boxes, scaleX)
    }
}
