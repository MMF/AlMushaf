package com.mfouad.almushaf.core.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.mfouad.almushaf.core.database.library.LibraryDao
import com.mfouad.almushaf.core.database.library.TextEntryEntity
import com.mfouad.almushaf.core.model.ArabicNormalizer
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.SearchQuery
import com.mfouad.almushaf.core.model.TextCleaner
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

enum class TextKind { TAFSIR, TRANSLATION }

/** A tafsir or a translation that can be read online and downloaded for offline use. */
data class TextPack(
    val id: String,
    val kind: TextKind,
    /** Resource id in the Quran.com API. */
    val sourceId: Int,
    val nameAr: String,
    val nameEn: String,
    val authorEn: String,
    /** "ar" or "en": decides text direction and search normalisation. */
    val language: String,
)

data class PackStatus(val pack: TextPack, val surahsStored: Int, val bytes: Long, val downloading: Boolean) {
    val complete: Boolean get() = surahsStored >= 114
    val fraction: Float get() = surahsStored / 114f
}

sealed interface TextResult {
    /** @param fromAyah first ayah the passage covers, when a commentary explains several ayat together */
    data class Found(val text: String, val fromAyah: Int) : TextResult
    /** The source has no text for this ayah. */
    data object Empty : TextResult
    /** Not stored on the device and the network is unreachable. */
    data object Offline : TextResult
}

data class TextSearchHit(val pack: TextPack, val key: AyahKey, val ayahId: Int, val snippet: String)

/**
 * Tafasir and translations. Each surah of each work is a pinned file (originally from the
 * Quran.com API, stored in the project's downloads/ folder); it is fetched the first time it is
 * needed, verified against the SHA-256 compiled into the app, and kept in the library database.
 * A work can also be downloaded whole. Nothing here is written by the app's makers: see docs/content-status.md for sources.
 */
@Singleton
class LibraryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: LibraryDao,
    private val quran: QuranRepository,
    private val client: OkHttpClient,
    private val pinSource: LibraryPinSource,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    @Volatile
    private var pins: LibraryPins? = null

    private suspend fun pins(): LibraryPins = pins ?: pinSource.load().also { pins = it }

    val catalogue: List<TextPack> = CATALOGUE

    fun pack(id: String): TextPack? = CATALOGUE.firstOrNull { it.id == id }

    fun packs(kind: TextKind): List<TextPack> = CATALOGUE.filter { it.kind == kind }

    private val fetchLocks = HashMap<String, Mutex>()

    /** The text of [packId] for an ayah, fetching and storing its surah first when necessary. */
    suspend fun text(packId: String, key: AyahKey): TextResult = withContext(io) {
        val pack = pack(packId) ?: return@withContext TextResult.Empty
        if (!ensureSurah(pack, key.surah)) return@withContext TextResult.Offline
        val entry = dao.entryAtOrBefore(packId, key.surah, key.ayah)
        if (entry == null || entry.text.isBlank()) TextResult.Empty else TextResult.Found(entry.text, entry.ayah)
    }

    /** Stored text for a run of ayat (list view); ayat whose surah is not stored are simply absent. */
    suspend fun storedTexts(packId: String, fromAyahId: Int, toAyahId: Int): Map<Int, String> = withContext(io) {
        dao.entries(packId, fromAyahId, toAyahId).filter { it.text.isNotBlank() }.associate { it.ayahId to it.text }
    }

    /** @return false when the surah is not stored and could not be fetched */
    suspend fun ensureSurah(pack: TextPack, surah: Int): Boolean = withContext(io) {
        if (dao.hasSurah(pack.id, surah) > 0) return@withContext true
        val lock = synchronized(fetchLocks) { fetchLocks.getOrPut("${pack.id}/$surah") { Mutex() } }
        lock.withLock {
            if (dao.hasSurah(pack.id, surah) > 0) return@withLock true
            val texts = try {
                fetch(pack, surah)
            } catch (_: IOException) {
                return@withLock false
            } ?: return@withLock false
            val info = quran.surah(surah) ?: return@withLock false
            var bytes = 0L
            val entries = (1..info.ayahCount).map { ayah ->
                val text = texts[ayah].orEmpty()
                bytes += text.length * 2L
                TextEntryEntity(
                    packId = pack.id,
                    ayahId = info.firstAyahId + ayah - 1,
                    surah = surah,
                    ayah = ayah,
                    text = text,
                    textSearch = if (pack.language == "ar") ArabicNormalizer.normalize(text) else text.lowercase(),
                )
            }
            dao.storeSurah(pack.id, surah, entries, bytes)
            true
        }
    }

    /**
     * Fetches the pinned file of a surah and verifies its SHA-256 before reading it.
     * @return ayah number -> cleaned text, or null when the file is unusable
     */
    private suspend fun fetch(pack: TextPack, surah: Int): Map<Int, String>? {
        val pins = pins()
        // A work or surah without a pinned checksum cannot be verified, so it is not fetched at all.
        val expected = pins.sha256(pack.id, surah) ?: return null
        val body = Checksums.fetchVerifiedGzip(client, pins.url(pack.id, surah), expected)
        val root = runCatching { Json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        return when (pack.kind) {
            TextKind.TAFSIR -> {
                val items = root["tafsirs"] as? JsonArray ?: return null
                items.mapNotNull { e ->
                    val o = e as? JsonObject ?: return@mapNotNull null
                    val key = o["verse_key"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val ayah = key.substringAfter(':').toIntOrNull() ?: return@mapNotNull null
                    ayah to TextCleaner.clean(o["text"]?.jsonPrimitive?.content.orEmpty())
                }.toMap()
            }
            TextKind.TRANSLATION -> {
                // Translations come as a plain list in ayah order.
                val items = root["translations"] as? JsonArray ?: return null
                items.mapIndexedNotNull { i, e ->
                    val o = e as? JsonObject ?: return@mapIndexedNotNull null
                    (i + 1) to TextCleaner.clean(o["text"]?.jsonPrimitive?.content.orEmpty())
                }.toMap()
            }
        }.takeIf { it.isNotEmpty() }
    }

    // ---- whole-pack downloads

    private val workManager get() = WorkManager.getInstance(context)

    fun status(): Flow<List<PackStatus>> {
        val running = workManager.getWorkInfosByTagFlow(LibraryDownloadWorker.TAG)
        return combine(dao.observeProgress(), running) { progress, infos ->
            val byId = progress.associateBy { it.packId }
            val active = infos.filter { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
                .flatMap { it.tags }.toSet()
            CATALOGUE.map { pack ->
                val p = byId[pack.id]
                PackStatus(pack, p?.surahs ?: 0, p?.bytes ?: 0, LibraryDownloadWorker.packTag(pack.id) in active)
            }
        }
    }

    fun download(packId: String, wifiOnly: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<LibraryDownloadWorker>()
            .setInputData(workDataOf(LibraryDownloadWorker.KEY_PACK to packId))
            .addTag(LibraryDownloadWorker.TAG)
            .addTag(LibraryDownloadWorker.packTag(packId))
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED).build(),
            )
            .build()
        workManager.enqueueUniqueWork("library-$packId", ExistingWorkPolicy.KEEP, request)
    }

    fun cancelDownload(packId: String) {
        workManager.cancelUniqueWork("library-$packId")
    }

    suspend fun delete(packId: String) = withContext(io) {
        cancelDownload(packId)
        dao.deletePack(packId)
    }

    suspend fun missingSurahs(packId: String): List<Int> = withContext(io) {
        val stored = dao.storedSurahs(packId).toSet()
        (1..114).filter { it !in stored }
    }

    // ---- search

    /** Whole-word search in the stored text of the given packs. */
    suspend fun search(query: String, kind: TextKind, limit: Int = 200): List<TextSearchHit> = withContext(io) {
        val packs = packs(kind)
        val arabicTerms = SearchQuery.terms(query)
        val latinTerms = query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        val terms = (arabicTerms + latinTerms).distinct()
        if (terms.isEmpty()) return@withContext emptyList()
        // A term may match in either normalisation; each word is a prefix match.
        val arabic = arabicTerms.joinToString(" ") { "$it*" }
        val latin = latinTerms.joinToString(" ") { "$it*" }
        val rows = LinkedHashMap<Long, TextEntryEntity>()
        for (match in listOf(arabic, latin).filter { it.isNotEmpty() }.distinct()) {
            for (row in dao.search(match, packs.map { it.id }, limit)) rows.putIfAbsent(row.id, row)
        }
        rows.values.sortedBy { it.ayahId }.take(limit).mapNotNull { row ->
            val pack = pack(row.packId) ?: return@mapNotNull null
            TextSearchHit(pack, AyahKey(row.surah, row.ayah), row.ayahId, snippet(row.text, terms))
        }
    }

    /** A window of the text around the first matching word. */
    private fun snippet(text: String, terms: List<String>): String {
        val lower = if (terms.any { t -> t.any { it in '؀'..'ۿ' } }) ArabicNormalizer.normalize(text) else text.lowercase()
        val at = terms.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: 0
        // The normalised text can be shorter than the original; the window is generous enough to cover that.
        val start = (at - 60).coerceAtLeast(0).let { s -> text.lastIndexOf(' ', s).takeIf { it > 0 } ?: 0 }
        val end = (start + 260).coerceAtMost(text.length)
        return (if (start > 0) "…" else "") + text.substring(start, end).trim().replace('\n', ' ') + (if (end < text.length) "…" else "")
    }

    companion object {
        /** The works offered. Names and ids are those of the Quran.com resource list. */
        val CATALOGUE: List<TextPack> = listOf(
            TextPack("tafsir-16", TextKind.TAFSIR, 16, "التفسير الميسر", "Tafsir al-Muyassar", "King Fahd Complex", "ar"),
            TextPack("tafsir-91", TextKind.TAFSIR, 91, "تفسير السعدي", "Tafsir as-Sa'di", "Abd ar-Rahman as-Sa'di", "ar"),
            TextPack("tafsir-14", TextKind.TAFSIR, 14, "تفسير ابن كثير", "Tafsir Ibn Kathir", "Ibn Kathir", "ar"),
            TextPack("tafsir-15", TextKind.TAFSIR, 15, "تفسير الطبري", "Tafsir at-Tabari", "At-Tabari", "ar"),
            TextPack("tafsir-90", TextKind.TAFSIR, 90, "تفسير القرطبي", "Tafsir al-Qurtubi", "Al-Qurtubi", "ar"),
            TextPack("tafsir-94", TextKind.TAFSIR, 94, "تفسير البغوي", "Tafsir al-Baghawi", "Al-Baghawi", "ar"),
            TextPack("tafsir-169", TextKind.TAFSIR, 169, "ابن كثير (مختصر بالإنجليزية)", "Ibn Kathir (abridged, English)", "Ibn Kathir", "en"),
            TextPack("translation-20", TextKind.TRANSLATION, 20, "صحيح إنترناشيونال", "Saheeh International", "Saheeh International", "en"),
            TextPack("translation-85", TextKind.TRANSLATION, 85, "عبد الحليم", "M.A.S. Abdel Haleem", "M.A.S. Abdel Haleem", "en"),
            TextPack("translation-19", TextKind.TRANSLATION, 19, "بكثال", "M. Pickthall", "Marmaduke Pickthall", "en"),
            TextPack("translation-22", TextKind.TRANSLATION, 22, "يوسف علي", "A. Yusuf Ali", "Abdullah Yusuf Ali", "en"),
            TextPack("translation-203", TextKind.TRANSLATION, 203, "الهلالي وخان", "Al-Hilali & Khan", "Al-Hilali & Muhsin Khan", "en"),
            TextPack("translation-84", TextKind.TRANSLATION, 84, "تقي عثماني", "T. Usmani", "Mufti Taqi Usmani", "en"),
        )
    }
}

/** Fetches every surah of a pack that is not stored yet. Resumable: surahs are stored one by one. */
@HiltWorker
class LibraryDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val library: LibraryRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pack = inputData.getString(KEY_PACK)?.let(library::pack) ?: return Result.failure()
        var failures = 0
        for (surah in library.missingSurahs(pack.id)) {
            if (isStopped) return Result.retry()
            if (!library.ensureSurah(pack, surah)) {
                failures++
                if (failures >= 3) return Result.retry()
            }
        }
        return if (library.missingSurahs(pack.id).isEmpty()) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_PACK = "pack"
        const val TAG = "library-download"
        fun packTag(packId: String) = "library-pack-$packId"
    }
}
