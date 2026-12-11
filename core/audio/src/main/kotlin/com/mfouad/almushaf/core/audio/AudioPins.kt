package com.mfouad.almushaf.core.audio

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject

/**
 * Pinned version of everything audio: the SHA-256 (and size) every recitation file must have,
 * and the location and SHA-256 of every timing file. Built by the content pipeline.
 */
@Serializable
data class AudioPins(
    val version: String,
    val timingsBaseUrl: String,
    /** Reciter id -> SHA-256 of each surah's timing file, index = surah - 1. */
    val timings: Map<String, List<String>>,
    /** Reciter id -> checksum of each surah's audio file, index = surah - 1. */
    val audio: Map<String, List<FilePin>>,
) {
    @Serializable
    data class FilePin(val sha256: String, val size: Long)

    fun audio(reciterId: Int, surah: Int): FilePin? = audio[reciterId.toString()]?.getOrNull(surah - 1)
    fun timingSha(reciterId: Int, surah: Int): String? = timings[reciterId.toString()]?.getOrNull(surah - 1)
    fun timingUrl(reciterId: Int, surah: Int): String = "$timingsBaseUrl/$reciterId/${"%03d".format(java.util.Locale.ROOT, surah)}.json.gz"

    /** A reciter can be offered only when every one of its files can be verified. */
    fun covers(reciterId: Int): Boolean =
        audio[reciterId.toString()]?.size == 114 && timings[reciterId.toString()]?.size == 114
}

fun interface AudioPinSource {
    suspend fun load(): AudioPins
}

class AssetAudioPinSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioPinSource {
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cached: AudioPins? = null

    override suspend fun load(): AudioPins = cached
        ?: json.decodeFromString<AudioPins>(context.assets.open("audio/pins.json").bufferedReader().use { it.readText() }).also { cached = it }
}

@Module
@InstallIn(SingletonComponent::class)
object AudioPinModule {
    @Provides
    fun audioPinSource(source: AssetAudioPinSource): AudioPinSource = source
}
