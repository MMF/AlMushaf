package com.mfouad.almushaf.feature.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal object ShareUtils {

    /** Wraps the unmodified ayah text in ornate brackets with its reference. */
    fun format(ayahText: String, surahNameArabic: String, ayah: Int): String =
        "﴿$ayahText﴾ [$surahNameArabic: $ayah]"

    fun copy(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ayah", text))
    }

    fun shareText(context: Context, text: String, chooserTitle: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    suspend fun shareImage(
        context: Context,
        ayahText: String,
        reference: String,
        credit: String,
        typeface: Typeface,
        chooserTitle: String,
    ) {
        val file = withContext(Dispatchers.IO) {
            val bitmap = renderCard(ayahText, reference, credit, typeface)
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            File(dir, "ayah.png").also { f ->
                f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    /** A paper-toned card with the ayah in the KFGQPC Hafs font and its reference beneath. */
    fun renderCard(ayahText: String, reference: String, credit: String, typeface: Typeface): Bitmap {
        val width = 1080
        val margin = 96f
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 62f
            color = 0xFF1B1A16.toInt()
        }
        val layout = StaticLayout.Builder
            .obtain(ayahText, 0, ayahText.length, textPaint, (width - 2 * margin).toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, 1.25f)
            .build()
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 38f
            color = 0xFF8A6A2F.toInt()
            textAlign = Paint.Align.CENTER
        }
        val creditPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 28f
            color = 0xFF746E5F.toInt()
            textAlign = Paint.Align.CENTER
        }
        val height = (margin * 2 + layout.height + 190f).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFFBF6EA.toInt())
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = 0xFFB8935A.toInt()
        }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 28f, 28f, frame)
        frame.strokeWidth = 1.5f
        canvas.drawRoundRect(RectF(50f, 50f, width - 50f, height - 50f), 20f, 20f, frame)
        canvas.save()
        canvas.translate(margin, margin)
        layout.draw(canvas)
        canvas.restore()
        val refY = margin + layout.height + 84f
        canvas.drawText(reference, width / 2f, refY, refPaint)
        canvas.drawText(credit, width / 2f, refY + 60f, creditPaint)
        return bitmap
    }
}
