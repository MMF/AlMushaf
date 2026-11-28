package com.mfouad.almushaf.core.mushaf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils

/** One word (or ayah-end marker) to draw, with the font that holds its glyph. */
class ShareWord(
    /** The glyph code in [typeface] when [glyphFont] is true, otherwise Unicode text for the Hafs font. */
    val text: String,
    val typeface: Typeface,
    val glyphFont: Boolean,
    val isAyahEnd: Boolean,
)

enum class ShareBackground { PAPER, WHITE, DARK }

enum class ShareSize(val width: Int, val height: Int) {
    SQUARE(1080, 1080),
    STORY(1080, 1920),
    LANDSCAPE(1920, 1080),
}

class ShareImageSpec(
    val words: List<ShareWord>,
    val size: ShareSize,
    val background: ShareBackground,
    /** Surah name as a glyph of [surahNameFont]. */
    val surahNameGlyphs: String,
    val surahNameFont: Typeface,
    /** e.g. "Ayah 255" or "Ayat 1–5", already localised. */
    val reference: String,
    /** The app's mark, always "المصحف". */
    val mark: String,
    val labelFont: Typeface,
    /** Optional translation shown under the ayah. */
    val translation: String? = null,
)

/**
 * Draws ayat as an image that looks like the mushaf: the same page-font glyphs and ayah
 * markers as the page, justified lines that never split a word, on the page's paper inside an
 * ornamental frame, with the surah and ayah reference beneath.
 */
object AyahImageRenderer {

    class Line(val words: List<Int>, val width: Float, val justified: Boolean)

    class TextLayout(val fontSize: Float, val lines: List<Line>, val widths: FloatArray, val lineHeight: Float) {
        val height: Float get() = lines.size * lineHeight
    }

    private class Colors(val background: Int, val ink: Int, val accent: Int, val muted: Int)

    private fun colors(bg: ShareBackground) = when (bg) {
        ShareBackground.PAPER -> Colors(0xFFFBF6EA.toInt(), 0xFF1B1A16.toInt(), 0xFF8A6A2F.toInt(), 0xFF746E5F.toInt())
        ShareBackground.WHITE -> Colors(0xFFFFFFFF.toInt(), 0xFF111111.toInt(), 0xFF8A6A2F.toInt(), 0xFF6F6B60.toInt())
        ShareBackground.DARK -> Colors(0xFF1A1E1B.toInt(), 0xFFE6E3DA.toInt(), 0xFFD9BC7F.toInt(), 0xFF9AA39C.toInt())
    }

    private const val LINE_HEIGHT_EM = 1.9f
    private const val UNICODE_SPACE_EM = 0.28f

    /**
     * Breaks the words into lines no wider than [maxWidth] at [fontSize]. Words are never split
     * and never reordered. Every line but the last is marked for justification.
     */
    fun layout(words: List<ShareWord>, fontSize: Float, maxWidth: Float): TextLayout {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        paint.textSize = fontSize
        val widths = FloatArray(words.size) { i ->
            paint.typeface = words[i].typeface
            paint.measureText(words[i].text)
        }
        // Glyph fonts carry their own spacing; the Unicode font needs a space between words.
        fun gapBefore(i: Int) = if (words[i].glyphFont) 0f else fontSize * UNICODE_SPACE_EM
        val lines = ArrayList<Line>()
        var current = ArrayList<Int>()
        var width = 0f
        for (i in words.indices) {
            val extra = if (current.isEmpty()) widths[i] else gapBefore(i) + widths[i]
            // An ayah's end marker stays with its last word: it never opens a line.
            val marker = if (i + 1 < words.size && words[i + 1].isAyahEnd) gapBefore(i + 1) + widths[i + 1] else 0f
            if (current.isNotEmpty() && !words[i].isAyahEnd && width + extra + marker > maxWidth) {
                lines += Line(current, width, justified = true)
                current = ArrayList()
                width = 0f
            }
            width += if (current.isEmpty()) widths[i] else gapBefore(i) + widths[i]
            current += i
        }
        if (current.isNotEmpty()) lines += Line(current, width, justified = false)
        return TextLayout(fontSize, lines, widths, fontSize * LINE_HEIGHT_EM)
    }

    /** The largest text size at which the words fit a box, so short ayat are large and long passages still fit. */
    fun fit(words: List<ShareWord>, maxWidth: Float, maxHeight: Float, largest: Float, smallest: Float): TextLayout {
        var size = largest
        while (size > smallest) {
            val l = layout(words, size, maxWidth)
            // A single word wider than the box would overflow: keep shrinking.
            if (l.height <= maxHeight && l.lines.all { it.width <= maxWidth }) return l
            size *= 0.94f
        }
        return layout(words, smallest, maxWidth)
    }

    fun render(spec: ShareImageSpec): Bitmap {
        val w = spec.size.width
        val h = spec.size.height
        val c = colors(spec.background)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(c.background)
        drawFrame(canvas, w, h, c)

        val margin = w * 0.105f
        val textWidth = w - 2 * margin
        val footerHeight = h * 0.15f

        // Optional translation, laid out first so the ayah knows how much room is left.
        val translationLayout = spec.translation?.takeIf { it.isNotBlank() }?.let { text ->
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = spec.labelFont
                textSize = w * 0.027f
                color = c.muted
            }
            StaticLayout.Builder.obtain(text, 0, text.length, paint, textWidth.toInt())
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.25f)
                .setMaxLines(4)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
        }
        val translationHeight = translationLayout?.let { it.height + h * 0.03f } ?: 0f

        val top = margin * 1.15f
        val available = h - top - footerHeight - margin * 0.6f - translationHeight
        val layout = fit(spec.words, textWidth, available, largest = textWidth / 8.5f, smallest = textWidth / 34f)
        val blockTop = top + (available - layout.height).coerceAtLeast(0f) / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        paint.textSize = layout.fontSize
        layout.lines.forEachIndexed { index, line ->
            val metricsFont = spec.words[line.words.first()].typeface
            paint.typeface = metricsFont
            val fm = paint.fontMetrics
            val baseline = blockTop + index * layout.lineHeight + (layout.lineHeight - (fm.descent + fm.ascent)) / 2f
            val count = line.words.size
            val natural = line.words.sumOf { layout.widths[it].toDouble() }.toFloat()
            val baseGap = if (count > 1) (line.width - natural) / (count - 1) else 0f
            // Full lines are flush with both edges, like the page; a gap that would look torn is not stretched.
            val stretch = if (line.justified && count > 1) (textWidth - line.width) / (count - 1) else 0f
            val justify = stretch <= layout.fontSize * 0.9f
            val gap = baseGap + if (justify) stretch else 0f
            val total = natural + gap * (count - 1)
            // Arabic runs right to left: the first word sits at the right edge.
            var cursor = (w + total) / 2f
            for (i in line.words) {
                val word = spec.words[i]
                cursor -= layout.widths[i]
                paint.typeface = word.typeface
                paint.color = if (word.isAyahEnd) c.accent else c.ink
                canvas.drawText(word.text, cursor, baseline, paint)
                cursor -= gap
            }
        }

        var y = blockTop + layout.height + h * 0.03f
        if (translationLayout != null) {
            canvas.save()
            canvas.translate(margin, y)
            translationLayout.draw(canvas)
            canvas.restore()
            y += translationLayout.height
        }

        // Beneath: the surah name in calligraphy, the ayah reference, and the app's mark.
        val footerTop = h - margin * 0.75f - footerHeight
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = c.accent
            strokeWidth = w * 0.0015f
            alpha = 150
        }
        canvas.drawLine(w * 0.36f, footerTop, w * 0.64f, footerTop, rule)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = spec.surahNameFont
            textSize = footerHeight * 0.42f
            color = c.ink
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(spec.surahNameGlyphs, w / 2f, footerTop + footerHeight * 0.50f, namePaint)
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = spec.labelFont
            textSize = footerHeight * 0.19f
            color = c.accent
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(spec.reference, w / 2f, footerTop + footerHeight * 0.76f, refPaint)
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = spec.labelFont
            textSize = footerHeight * 0.15f
            color = c.muted
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(spec.mark, w / 2f, footerTop + footerHeight * 0.98f, markPaint)
        return bitmap
    }

    /** A double rule with diamonds at the corners, echoing the surah banner of the page. */
    private fun drawFrame(canvas: Canvas, w: Int, h: Int, c: Colors) {
        val unit = minOf(w, h) / 1080f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = c.accent
        }
        val outer = 40f * unit
        val inner = 56f * unit
        stroke.strokeWidth = 4f * unit
        canvas.drawRoundRect(RectF(outer, outer, w - outer, h - outer), 26f * unit, 26f * unit, stroke)
        stroke.strokeWidth = 1.5f * unit
        stroke.alpha = 170
        canvas.drawRoundRect(RectF(inner, inner, w - inner, h - inner), 16f * unit, 16f * unit, stroke)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = c.accent
        }
        val d = 9f * unit
        val o = 48f * unit
        for ((cx, cy) in listOf(w / 2f to o, w / 2f to h - o, o to h / 2f, w - o to h / 2f)) {
            // Cover the rules behind the diamond so it reads as an ornament set into the frame.
            val gapPaint = Paint().apply { color = c.background }
            canvas.drawRect(cx - d * 2.4f, cy - d * 2.4f, cx + d * 2.4f, cy + d * 2.4f, gapPaint)
            canvas.save()
            canvas.rotate(45f, cx, cy)
            canvas.drawRect(cx - d, cy - d, cx + d, cy + d, fill)
            canvas.restore()
        }
    }
}
