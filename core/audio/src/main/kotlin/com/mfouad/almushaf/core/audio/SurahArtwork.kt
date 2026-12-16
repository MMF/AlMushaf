package com.mfouad.almushaf.core.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The square pictures shown for what is playing: on the lock screen, in the car and on a TV.
 * A queue can hold all 114 surahs and the player keeps a copy of each one's picture, so they
 * are stored small (JPEG: they have no transparency) and the cache of them has a fixed limit.
 */
@Singleton
class SurahArtwork @Inject constructor(@ApplicationContext private val context: Context) {

    private val cache = object : LruCache<String, ByteArray>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ByteArray) = value.size
    }

    /** The reciter's photograph for an entry without a surah, else the surah's name and number. Null when it cannot be made. */
    fun get(surah: Int?, reciterImage: String?, name: String?): ByteArray? {
        val key = "${reciterImage ?: ""}/${surah ?: 0}/${name ?: ""}"
        cache.get(key)?.let { return it }
        // Also when memory runs out: playing without a picture is better than not playing.
        val bytes = runCatching {
            if (reciterImage != null && surah == null) context.assets.open(reciterImage).use { it.readBytes() } else render(name, surah)
        }.getOrNull() ?: return null
        cache.put(key, bytes)
        return bytes
    }

    fun clear() = cache.evictAll()

    private fun render(name: String?, number: Int?): ByteArray {
        val size = SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF664C37.toInt(), 0xFF33251D.toInt(), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 6f
            paint.color = 0xFFD9BC7F.toInt()
            canvas.drawRoundRect(28f, 28f, size - 28f, size - 28f, 36f, 36f, paint)
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (name != null) {
                paint.color = 0xFFFFFFFF.toInt()
                paint.textSize = 96f
                // Long names are narrowed to stay inside the frame.
                val width = paint.measureText(name)
                if (width > size - 120f) paint.textSize *= (size - 120f) / width
                canvas.drawText(name, size / 2f, size / 2f + 20f, paint)
            }
            if (number != null) {
                paint.color = 0xFFD9BC7F.toInt()
                paint.textSize = 56f
                canvas.drawText(number.toString(), size / 2f, size - 90f, paint)
            }
            return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    private companion object {
        const val SIZE = 512
        const val MAX_CACHE_BYTES = 2 * 1024 * 1024
    }
}
