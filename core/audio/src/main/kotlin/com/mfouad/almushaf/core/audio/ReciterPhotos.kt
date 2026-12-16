package com.mfouad.almushaf.core.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The reciters' bundled photographs, decoded. Scrolling a list of reciters asks for the same
 * few again and again; they are kept up to a fixed limit and dropped when memory is short.
 */
object ReciterPhotos {
    private const val MAX_BYTES = 3 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    /** Null when there is no such picture or no memory for it; the lists then show a plain figure. */
    suspend fun load(context: Context, path: String): Bitmap? = cache.get(path) ?: withContext(Dispatchers.IO) {
        runCatching { context.assets.open(path).use(BitmapFactory::decodeStream) }.getOrNull()?.also { cache.put(path, it) }
    }

    // Not recycled: one may still be on screen.
    fun clear() = cache.evictAll()
}
