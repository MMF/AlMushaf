package com.mfouad.almushaf.core.audio

import com.mfouad.almushaf.core.data.Checksums
import com.mfouad.almushaf.core.data.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** When one ayah is recited inside a surah file, with a time span for each of its words. */
class AyahTiming(
    val ayah: Int,
    val fromMs: Long,
    val toMs: Long,
    /** Flattened triples: word position, start ms, end ms. */
    private val segments: LongArray,
) {
    val hasWords: Boolean get() = segments.isNotEmpty()

    /** 1-based position of the word being recited at [positionMs], or 0. */
    fun wordAt(positionMs: Long): Int {
        var i = 0
        var last = 0
        while (i + 2 < segments.size) {
            if (positionMs < segments[i + 1]) return last
            if (positionMs < segments[i + 2]) return segments[i].toInt()
            last = segments[i].toInt()
            i += 3
        }
        return last
    }
}

class SurahTiming(val surah: Int, val ayat: List<AyahTiming>) {
    /** The ayah being recited at [positionMs]; the first one before the recitation starts. */
    fun ayahAt(positionMs: Long): AyahTiming? {
        if (ayat.isEmpty()) return null
        var lo = 0
        var hi = ayat.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (ayat[mid].fromMs <= positionMs) lo = mid else hi = mid - 1
        }
        return ayat[lo]
    }

    fun ayah(number: Int): AyahTiming? = ayat.getOrNull(number - 1)?.takeIf { it.ayah == number }
        ?: ayat.firstOrNull { it.ayah == number }

    companion object {
        /** Parses the `audio_files[0]` object of the Quran.com audio API. */
        fun parse(surah: Int, json: String): SurahTiming? {
            val root = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return null
            val file = (root["audio_files"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
            val timings = file["verse_timings"] as? JsonArray ?: return null
            val ayat = timings.mapNotNull { element ->
                val o = element as? JsonObject ?: return@mapNotNull null
                val key = o["verse_key"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val ayah = key.substringAfter(':').toIntOrNull() ?: return@mapNotNull null
                val from = o["timestamp_from"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val to = o["timestamp_to"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val triples = ArrayList<Long>()
                (o["segments"] as? JsonArray)?.forEach { seg ->
                    val a = seg as? JsonArray ?: return@forEach
                    if (a.size < 3) return@forEach
                    val word = a[0].jsonPrimitive.doubleOrNull ?: return@forEach
                    val start = a[1].jsonPrimitive.doubleOrNull ?: return@forEach
                    val end = a[2].jsonPrimitive.doubleOrNull ?: return@forEach
                    triples += word.toLong()
                    triples += start.toLong()
                    triples += end.toLong()
                }
                AyahTiming(ayah, from.toLong(), to.toLong(), triples.toLongArray())
            }.sortedBy { it.fromMs }
            return if (ayat.isEmpty()) null else SurahTiming(surah, ayat)
        }
    }
}

/**
 * Verse and word timings for a reciter's surah file. Each is a pinned file in the project's
 * downloads/ folder: fetched once, verified against the SHA-256 compiled into the app, and
 * kept on disk next to the audio, so highlighting also works offline afterwards.
 */
@Singleton
class TimingRepository @Inject constructor(
    private val reciters: ReciterRepository,
    private val client: OkHttpClient,
    private val pinSource: AudioPinSource,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val memory = object : LinkedHashMap<String, SurahTiming>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SurahTiming>?) = size > 6
    }

    private fun file(reciterId: Int, surah: Int) = File(reciters.reciterDir(reciterId), "verified/timings/$surah.json")

    /** Null when the timings are neither stored nor obtainable in verified form; playback still works without them. */
    suspend fun get(reciterId: Int, surah: Int): SurahTiming? {
        val key = "$reciterId/$surah"
        synchronized(memory) { memory[key] }?.let { return it }
        return withContext(io) {
            val file = file(reciterId, surah)
            val cached = if (file.isFile) SurahTiming.parse(surah, file.readText()) else null
            val timing = cached ?: fetch(reciterId, surah)?.let { body ->
                SurahTiming.parse(surah, body)?.also {
                    file.parentFile?.mkdirs()
                    file.writeText(body)
                }
            }
            if (timing != null) synchronized(memory) { memory[key] = timing }
            timing
        }
    }

    private suspend fun fetch(reciterId: Int, surah: Int): String? {
        val pins = pinSource.load()
        val expected = pins.timingSha(reciterId, surah) ?: return null
        return try {
            Checksums.fetchVerifiedGzip(client, pins.timingUrl(reciterId, surah), expected)
        } catch (_: IOException) {
            null // unreachable, or not the pinned file: never used
        }
    }
}
