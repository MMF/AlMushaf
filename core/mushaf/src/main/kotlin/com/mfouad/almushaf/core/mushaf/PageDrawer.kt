package com.mfouad.almushaf.core.mushaf

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.mfouad.almushaf.core.model.LineType

/** Colours for one draw pass, as ARGB ints. */
class PageColors(
    val ink: Int,
    val accent: Int,
    val selection: Int,
)

/** Draws a [MeasuredPage] onto a canvas. Holds reusable paints; one instance per page view. */
class PageDrawer {
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rect = RectF()

    /**
     * @param fills background colour per ayah id (highlights, selection, the ayah being recited)
     * @param hidden ayah ids whose words are not drawn (memorisation mode)
     */
    fun draw(
        canvas: Canvas,
        page: MeasuredPage,
        fonts: PageFonts,
        colors: PageColors,
        fills: Map<Int, Int> = emptyMap(),
        wordFill: WordFill? = null,
        concealment: Concealment? = null,
    ) {
        if (fills.isNotEmpty()) drawFills(canvas, page, fills)
        if (wordFill != null) drawWordFill(canvas, page, wordFill)

        textPaint.typeface = fonts.page ?: fonts.fallback
        textPaint.textSize = page.fontSize
        for (line in page.lines) {
            when (line.line.type) {
                LineType.AYAH -> {
                    textPaint.textScaleX = line.scaleX
                    for (box in line.words) {
                        if (concealment != null && concealment.hides(box.word)) {
                            // Memorisation: a quiet bar stands where the word is, keeping the page's shape.
                            val h = page.linePitch * 0.16f
                            val mid = (line.top + line.bottom) / 2f
                            val pad = minOf((box.right - box.left) * 0.12f, page.fontSize * 0.18f)
                            rect.set(box.left + pad, mid - h, box.right - pad, mid + h)
                            fillPaint.color = withAlpha(colors.ink, 0.13f)
                            canvas.drawRoundRect(rect, h, h, fillPaint)
                            continue
                        }
                        textPaint.color = if (box.word.isAyahEnd) colors.accent else colors.ink
                        val text = if (page.usesPageFont) box.word.glyph else box.word.text
                        canvas.drawText(text, box.left, line.baseline, textPaint)
                    }
                    textPaint.textScaleX = 1f
                }
                LineType.SURAH_HEADER -> drawSurahHeader(canvas, page, line, fonts, colors)
                LineType.BASMALA -> drawBasmala(canvas, page, line, fonts, colors)
            }
        }
    }

    private fun drawFills(canvas: Canvas, page: MeasuredPage, fills: Map<Int, Int>) {
        val inset = page.linePitch * 0.06f
        val radius = page.linePitch * 0.18f
        for (line in page.lines) {
            if (line.line.type != LineType.AYAH) continue
            var i = 0
            val words = line.words
            while (i < words.size) {
                val ayahId = words[i].word.ayahId
                val color = fills[ayahId]
                var j = i
                while (j + 1 < words.size && words[j + 1].word.ayahId == ayahId) j++
                if (color != null) {
                    // Words run right to left, so the run spans from the last word's left edge.
                    rect.set(words[j].left - inset, line.top + inset, words[i].right + inset, line.bottom - inset)
                    fillPaint.color = color
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                }
                i = j + 1
            }
        }
    }

    private fun drawWordFill(canvas: Canvas, page: MeasuredPage, fill: WordFill) {
        val inset = page.linePitch * 0.1f
        val radius = page.linePitch * 0.16f
        for (line in page.lines) {
            for (box in line.words) {
                if (box.word.ayahId == fill.ayahId && box.word.position == fill.position) {
                    rect.set(box.left, line.top + inset, box.right, line.bottom - inset)
                    fillPaint.color = fill.color
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    return
                }
            }
        }
    }

    private fun drawSurahHeader(canvas: Canvas, page: MeasuredPage, line: MeasuredLine, fonts: PageFonts, colors: PageColors) {
        val pitch = page.linePitch
        val height = minOf(pitch * 0.82f, page.fontSize * 1.7f)
        val centerY = (line.top + line.bottom) / 2f
        val left = page.contentLeft
        val right = page.contentRight
        val radius = height * 0.22f

        // Frame: a tinted band with a double gold rule, echoing the printed surah banner.
        rect.set(left, centerY - height / 2f, right, centerY + height / 2f)
        fillPaint.color = withAlpha(colors.accent, 0.10f)
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        strokePaint.color = colors.accent
        strokePaint.strokeWidth = maxOf(1.5f, page.fontSize * 0.045f)
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
        val innerInset = height * 0.12f
        rect.inset(innerInset, innerInset)
        strokePaint.strokeWidth = maxOf(1f, page.fontSize * 0.02f)
        strokePaint.color = withAlpha(colors.accent, 0.6f)
        canvas.drawRoundRect(rect, radius * 0.6f, radius * 0.6f, strokePaint)
        // Diamonds at both ends.
        fillPaint.color = colors.accent
        val d = height * 0.12f
        for (cx in floatArrayOf(left + height * 0.55f, right - height * 0.55f)) {
            canvas.save()
            canvas.rotate(45f, cx, centerY)
            canvas.drawRect(cx - d, centerY - d, cx + d, centerY + d, fillPaint)
            canvas.restore()
        }

        // Private-use glyphs lay out left to right, so the name comes first to sit left of "surah".
        val text = MushafTypefaces.surahNameGlyph(line.line.surah) + MushafTypefaces.SURAH_WORD_GLYPH
        textPaint.typeface = fonts.surahNames
        textPaint.textSize = height * 0.62f
        textPaint.color = colors.ink
        val textWidth = textPaint.measureText(text)
        val fm = textPaint.fontMetrics
        canvas.drawText(text, (page.width - textWidth) / 2f, centerY - (fm.ascent + fm.descent) / 2f, textPaint)
        textPaint.typeface = fonts.page ?: fonts.fallback
        textPaint.textSize = page.fontSize
    }

    private fun drawBasmala(canvas: Canvas, page: MeasuredPage, line: MeasuredLine, fonts: PageFonts, colors: PageColors) {
        if (fonts.basmala.isEmpty()) return
        val usesGlyphs = fonts.basmalaFont != null
        textPaint.typeface = fonts.basmalaFont ?: fonts.fallback
        // Sized like body text of a page-font page, whatever this page itself is drawn with.
        textPaint.textSize = if (page.usesPageFont) page.fontSize else page.fontSize * 0.9f
        textPaint.color = colors.ink
        val texts = fonts.basmala.map { if (usesGlyphs) it.glyph else it.text }
        val space = if (usesGlyphs) 0f else textPaint.measureText(" ")
        val widths = texts.map { textPaint.measureText(it) }
        val total = widths.sum() + space * (texts.size - 1)
        var cursor = (page.width + total) / 2f
        for (i in texts.indices) {
            cursor -= widths[i]
            canvas.drawText(texts[i], cursor, line.baseline, textPaint)
            cursor -= space
        }
        textPaint.typeface = fonts.page ?: fonts.fallback
        textPaint.textSize = page.fontSize
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        val a = ((color ushr 24) * alpha).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }
}

/**
 * Memorisation mode: the text of every ayah is hidden except those in [revealed].
 * Ayah markers always show; with [firstWordHint] so does the first word of each ayah.
 */
class Concealment(val revealed: Set<Int>, val firstWordHint: Boolean) {
    fun hides(word: com.mfouad.almushaf.core.model.PageWord): Boolean = when {
        word.isAyahEnd -> false
        word.ayahId in revealed -> false
        firstWordHint && word.position == 1 -> false
        else -> true
    }
}

/** Background for a single word: word-by-word audio tracking. */
class WordFill(val ayahId: Int, val position: Int, val color: Int)
