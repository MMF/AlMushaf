package com.mfouad.almushaf.core.mushaf

import android.content.Context
import android.graphics.Typeface
import android.util.LruCache
import com.mfouad.almushaf.core.model.FontSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Loads and caches the typefaces used to draw mushaf pages. */
@Singleton
class MushafTypefaces @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val cache = LruCache<String, Typeface>(16)

    /** KFGQPC Uthmanic Hafs: list view, and pages whose own font is not on the device yet. */
    val unicodeHafs: Typeface by lazy { Typeface.createFromAsset(context.assets, "mushaf/UthmanicHafs1Ver18.ttf") }

    /** One calligraphic glyph per surah name. */
    val surahNames: Typeface by lazy { Typeface.createFromAsset(context.assets, "mushaf/sura_names_v1.ttf") }

    /** The ornamental frame a surah's name sits in; null if the picture cannot be read. */
    val surahBanner: android.graphics.Bitmap? by lazy {
        runCatching { context.assets.open("mushaf/surah_banner.webp").use(android.graphics.BitmapFactory::decodeStream) }.getOrNull()
    }

    fun load(source: FontSource): Typeface? {
        val key = when (source) {
            is FontSource.Asset -> "asset:${source.path}"
            is FontSource.Local -> "file:${source.file.path}"
        }
        cache.get(key)?.let { return it }
        val typeface = try {
            when (source) {
                is FontSource.Asset -> Typeface.createFromAsset(context.assets, source.path)
                is FontSource.Local -> Typeface.createFromFile(source.file)
            }
        } catch (_: RuntimeException) {
            return null
        }
        cache.put(key, typeface)
        return typeface
    }

    /** Lets go of the page fonts; those of a page still on screen live on with it. */
    fun clear() = cache.evictAll()

    companion object {
        /** The glyph for the word "surah" in the surah-name font. */
        const val SURAH_WORD_GLYPH = ""

        /** The surah-name font maps surah N to U+E000 + N read as hexadecimal digits (114 -> U+E114). */
        fun surahNameGlyph(surah: Int): String = String(Character.toChars(0xE000 + surah.toString().toInt(16)))
    }
}
