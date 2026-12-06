package com.mfouad.almushaf.core.audio

import android.content.Context
import com.mfouad.almushaf.core.data.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class RecitationStyle { MURATTAL, MUJAWWAD, MUALLIM, KIDS_REPEAT, OTHER }

data class Reciter(
    val id: Int,
    val nameEn: String,
    val nameAr: String,
    val style: RecitationStyle,
    val riwayah: String,
    /** Per surah, index = surah - 1. */
    val urls: List<String>,
    /** Bytes; 0 when the source does not publish the size. */
    val sizes: List<Long>,
    val durationsMs: List<Long>,
    /** Asset path of the reciter's photograph, when one with a clear licence is bundled. */
    val image: String? = null,
    /** Where the basmala (ayah 1) starts and ends in this reciter's al-Fatihah file; null when unknown. */
    val basmalaFromMs: Long? = null,
    val basmalaToMs: Long? = null,
    /** Surahs whose file does not begin with the basmala although the surah does. */
    val basmalaMissing: Set<Int> = emptySet(),
) {
    /**
     * True when the basmala has to be recited before [surah] because its file starts at ayah 1.
     * Never for al-Fatihah, whose first ayah it is, nor for at-Tawbah, which has none.
     */
    fun needsBasmalaBefore(surah: Int): Boolean =
        surah != 1 && surah != 9 && surah in basmalaMissing && basmalaFromMs != null && basmalaToMs != null

    fun url(surah: Int): String = urls[surah - 1]
    fun size(surah: Int): Long = sizes[surah - 1]
    val totalSize: Long get() = sizes.sum()
}

@Serializable
internal data class ReciterCatalogDto(val version: Int, val reciters: List<ReciterDto>)

@Serializable
internal data class ReciterDto(
    val id: Int,
    val nameEn: String,
    val nameAr: String,
    val style: String,
    val riwayah: String,
    val urls: List<String>,
    val sizes: List<Long>,
    val durationsMs: List<Long>,
    val image: String? = null,
    /** Start and end, in milliseconds, of the basmala in the al-Fatihah file. */
    val basmala: List<Long>? = null,
    val basmalaMissing: List<Int> = emptyList(),
)

/** The bundled catalogue of reciters, and where their files live on the device. */
@Singleton
class ReciterRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pinSource: AudioPinSource,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var cache: List<Reciter>? = null

    /** The catalogue in the order of the names as they are shown: Arabic names in Arabic, else English. */
    suspend fun reciters(): List<Reciter> {
        val language = java.util.Locale.getDefault().language
        sorted?.takeIf { sortedFor == language }?.let { return it }
        val all = load()
        val collator = java.text.Collator.getInstance(java.util.Locale.getDefault())
        return all.sortedWith(compareBy(collator) { if (language == "ar") it.nameAr else it.nameEn }).also {
            sorted = it
            sortedFor = language
        }
    }

    @Volatile private var sorted: List<Reciter>? = null
    @Volatile private var sortedFor: String? = null

    private suspend fun load(): List<Reciter> = cache ?: mutex.withLock {
        cache ?: withContext(io) {
            val text = context.assets.open("audio/reciters.json").bufferedReader().use { it.readText() }
            json.decodeFromString<ReciterCatalogDto>(text).reciters.map {
                Reciter(
                    id = it.id, nameEn = it.nameEn, nameAr = it.nameAr,
                    style = when (it.style.lowercase()) {
                        "murattal" -> RecitationStyle.MURATTAL
                        "mujawwad" -> RecitationStyle.MUJAWWAD
                        "muallim" -> RecitationStyle.MUALLIM
                        "kids repeat" -> RecitationStyle.KIDS_REPEAT
                        else -> RecitationStyle.OTHER
                    },
                    riwayah = it.riwayah, urls = it.urls, sizes = it.sizes, durationsMs = it.durationsMs,
                    image = it.image,
                    basmalaFromMs = it.basmala?.takeIf { clip -> clip.size == 2 && clip[0] >= 0 && clip[0] < clip[1] }?.get(0),
                    basmalaToMs = it.basmala?.takeIf { clip -> clip.size == 2 && clip[0] >= 0 && clip[0] < clip[1] }?.get(1),
                    basmalaMissing = it.basmalaMissing.toSet(),
                )
            }.let { all ->
                // Only reciters whose every file has a pinned checksum are offered.
                val pins = pinSource.load()
                all.filter { pins.covers(it.id) }.map { r ->
                    r.copy(sizes = (1..114).map { s -> pins.audio(r.id, s)?.size ?: r.size(s) })
                }
            }
        }.also { cache = it }
    }

    suspend fun reciter(id: Int): Reciter? = reciters().firstOrNull { it.id == id }

    /** The reciter with [id], or the first in the catalogue when it no longer exists. */
    suspend fun reciterOrDefault(id: Int): Reciter = reciter(id) ?: reciters().first()

    fun reciterDir(reciterId: Int): File = File(context.filesDir, "audio/$reciterId")

    /**
     * Where a downloaded surah is stored. A file only ever gets this name after its SHA-256 has
     * been checked against the pinned one, so its existence means "verified".
     */
    fun audioFile(reciterId: Int, surah: Int): File = File(reciterDir(reciterId), "verified/$surah.mp3")

    fun isDownloaded(reciterId: Int, surah: Int): Boolean = audioFile(reciterId, surah).isFile
}
