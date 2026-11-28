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
    /** The page background is dark, so black glyphs of a colour font must be turned light. */
    val dark: Boolean = false,
)

/**
 * For colour (tajweed) page fonts on a dark page. Their letters are drawn in fixed colours with
 * black as the base, which would vanish on a dark background. This inverts lightness and turns
 * the hue back by half a circle, so black becomes white while red stays red and green green.
 */
private val DarkColorGlyphs = android.graphics.ColorMatrixColorFilter(
    floatArrayOf(
        0.574f, -1.430f, -0.144f, 0f, 255f,
        -0.426f, -0.430f, -0.144f, 0f, 255f,
        -0.426f, -1.430f, 0.856f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    ),
)

/** Draws a [MeasuredPage] onto a canvas. Holds reusable paints; one instance per page view. */
class PageDrawer {
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = android.graphics.Path()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val source = android.graphics.Rect()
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
        textPaint.colorFilter = if (fonts.colorGlyphs && page.usesPageFont && colors.dark) DarkColorGlyphs else null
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

    /**
     * The surah banner: a green band with a rosette and leaves at each end and a pale cartouche
     * with pointed ends in the middle, holding the surah's name. Drawn here (original artwork in
     * the manner of the printed mushaf's banner, not a copy of it).
     */
    private fun drawSurahHeader(canvas: Canvas, page: MeasuredPage, line: MeasuredLine, fonts: PageFonts, colors: PageColors) {
        val savedFilter = textPaint.colorFilter
        textPaint.colorFilter = null
        val pitch = page.linePitch
        val height = minOf(pitch * 0.86f, page.fontSize * 1.8f)
        val centerY = (line.top + line.bottom) / 2f
        val left = page.contentLeft
        val right = page.contentRight
        val top = centerY - height / 2f
        val bottom = centerY + height / 2f
        val dark = colors.dark
        val picture = fonts.banner
        if (picture != null) {
            drawBannerPicture(canvas, picture, left, top, right, bottom, dark)
            // Private-use glyphs lay out left to right, so the name comes first to sit left of "surah".
            val name = MushafTypefaces.surahNameGlyph(line.line.surah) + MushafTypefaces.SURAH_WORD_GLYPH
            textPaint.typeface = fonts.surahNames
            textPaint.textSize = height * 0.64f
            textPaint.color = colors.ink
            val nameWidth = textPaint.measureText(name)
            val metrics = textPaint.fontMetrics
            canvas.drawText(name, (page.width - nameWidth) / 2f, centerY - (metrics.ascent + metrics.descent) / 2f, textPaint)
            textPaint.typeface = fonts.page ?: fonts.fallback
            textPaint.textSize = page.fontSize
            textPaint.colorFilter = savedFilter
            return
        }
        val green = if (dark) 0xFF2A6B45.toInt() else 0xFF46A862.toInt()
        val deep = if (dark) 0xFF123523.toInt() else 0xFF1F6B3B.toInt()
        val pale = if (dark) 0xFF1B241F.toInt() else 0xFFF3F8EC.toInt()
        val pink = if (dark) 0xFFB8718C.toInt() else 0xFFE690B2.toInt()
        val leaf = if (dark) 0xFF7FC79A.toInt() else 0xFFDFF2D8.toInt()
        val hair = maxOf(1f, page.fontSize * 0.025f)

        // The band and its double border.
        rect.set(left, top, right, bottom)
        fillPaint.color = green
        canvas.drawRect(rect, fillPaint)
        strokePaint.color = deep
        strokePaint.strokeWidth = hair * 2.2f
        canvas.drawRect(rect, strokePaint)
        rect.inset(height * 0.09f, height * 0.09f)
        strokePaint.color = leaf
        strokePaint.strokeWidth = hair
        canvas.drawRect(rect, strokePaint)

        // The cartouche: straight along the top and bottom, drawn out to a point at each end with a shoulder.
        val half = (right - left) * 0.30f
        val cx = (left + right) / 2f
        val cTop = top + height * 0.16f
        val cBottom = bottom - height * 0.16f
        val tip = height * 0.62f
        path.reset()
        path.moveTo(cx - half, cTop)
        path.lineTo(cx + half, cTop)
        path.quadTo(cx + half + tip * 0.35f, cTop, cx + half + tip * 0.45f, centerY - height * 0.10f)
        path.quadTo(cx + half + tip * 0.62f, centerY - height * 0.08f, cx + half + tip, centerY)
        path.quadTo(cx + half + tip * 0.62f, centerY + height * 0.08f, cx + half + tip * 0.45f, centerY + height * 0.10f)
        path.quadTo(cx + half + tip * 0.35f, cBottom, cx + half, cBottom)
        path.lineTo(cx - half, cBottom)
        path.quadTo(cx - half - tip * 0.35f, cBottom, cx - half - tip * 0.45f, centerY + height * 0.10f)
        path.quadTo(cx - half - tip * 0.62f, centerY + height * 0.08f, cx - half - tip, centerY)
        path.quadTo(cx - half - tip * 0.62f, centerY - height * 0.08f, cx - half - tip * 0.45f, centerY - height * 0.10f)
        path.quadTo(cx - half - tip * 0.35f, cTop, cx - half, cTop)
        path.close()
        fillPaint.color = pale
        canvas.drawPath(path, fillPaint)
        strokePaint.color = deep
        strokePaint.strokeWidth = hair * 1.4f
        canvas.drawPath(path, strokePaint)

        // At each end: a rosette of eight petals, with leaves curling towards the cartouche and the corner.
        val petal = height * 0.115f
        for (side in intArrayOf(-1, 1)) {
            val edge = if (side < 0) left else right
            val rx = edge - side * height * 0.95f
            for (i in 0 until 8) {
                val angle = Math.PI * i / 4.0
                val px = rx + (Math.cos(angle) * petal * 1.55f).toFloat()
                val py = centerY + (Math.sin(angle) * petal * 1.55f).toFloat()
                fillPaint.color = if (i % 2 == 0) pink else pale
                canvas.drawCircle(px, py, petal, fillPaint)
                strokePaint.color = deep
                strokePaint.strokeWidth = hair * 0.8f
                canvas.drawCircle(px, py, petal, strokePaint)
            }
            fillPaint.color = pale
            canvas.drawCircle(rx, centerY, petal * 1.05f, fillPaint)
            fillPaint.color = pink
            canvas.drawCircle(rx, centerY, petal * 0.5f, fillPaint)
            // Leaves: two towards the cartouche, two towards the outer edge.
            for (toward in intArrayOf(-1, 1)) {
                for (up in intArrayOf(-1, 1)) {
                    val startX = rx + side * toward * petal * 3.0f
                    val endX = startX + side * toward * height * 0.42f
                    val y = centerY + up * height * 0.17f
                    path.reset()
                    path.moveTo(startX, centerY + up * height * 0.04f)
                    path.quadTo((startX + endX) / 2f, y + up * height * 0.16f, endX, y)
                    path.quadTo((startX + endX) / 2f, y - up * height * 0.02f, startX, centerY + up * height * 0.04f)
                    path.close()
                    fillPaint.color = leaf
                    canvas.drawPath(path, fillPaint)
                    strokePaint.color = deep
                    strokePaint.strokeWidth = hair * 0.7f
                    canvas.drawPath(path, strokePaint)
                }
                // A small bud where the leaves meet.
                fillPaint.color = pink
                canvas.drawCircle(rx + side * toward * (petal * 3.0f + height * 0.46f), centerY, petal * 0.42f, fillPaint)
            }
        }

        // Private-use glyphs lay out left to right, so the name comes first to sit left of "surah".
        val text = MushafTypefaces.surahNameGlyph(line.line.surah) + MushafTypefaces.SURAH_WORD_GLYPH
        textPaint.typeface = fonts.surahNames
        textPaint.textSize = height * 0.56f
        textPaint.color = colors.ink
        val textWidth = textPaint.measureText(text)
        val fm = textPaint.fontMetrics
        canvas.drawText(text, (page.width - textWidth) / 2f, centerY - (fm.ascent + fm.descent) / 2f, textPaint)
        // Back to the page's own font for the lines that follow.
        textPaint.typeface = fonts.page ?: fonts.fallback
        textPaint.textSize = page.fontSize
        textPaint.colorFilter = savedFilter
    }

    /**
     * Draws the frame picture across the line. Its ornamented ends keep their proportions; only
     * the plain middle of the cartouche stretches, so the frame fits any page width undistorted.
     */
    private fun drawBannerPicture(canvas: Canvas, picture: android.graphics.Bitmap, left: Float, top: Float, right: Float, bottom: Float, dark: Boolean) {
        bitmapPaint.colorFilter = if (dark) DarkColorGlyphs else null
        val scale = (bottom - top) / picture.height
        val capSource = (picture.width * BANNER_CAP).toInt()
        val cap = capSource * scale
        val width = right - left
        if (cap * 2f >= width) {
            // Narrower than the two ends together: the whole picture, scaled to the width.
            val h = width * picture.height / picture.width
            val mid = (top + bottom) / 2f
            rect.set(left, mid - h / 2f, right, mid + h / 2f)
            canvas.drawBitmap(picture, null, rect, bitmapPaint)
            return
        }
        source.set(0, 0, capSource, picture.height)
        rect.set(left, top, left + cap, bottom)
        canvas.drawBitmap(picture, source, rect, bitmapPaint)
        source.set(picture.width - capSource, 0, picture.width, picture.height)
        rect.set(right - cap, top, right, bottom)
        canvas.drawBitmap(picture, source, rect, bitmapPaint)
        source.set(capSource, 0, picture.width - capSource, picture.height)
        // A hair of overlap hides the seams.
        rect.set(left + cap - 0.5f, top, right - cap + 0.5f, bottom)
        canvas.drawBitmap(picture, source, rect, bitmapPaint)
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

/** Share of the frame picture, from each end, that holds ornament and is never stretched. */
private const val BANNER_CAP = 0.45f
