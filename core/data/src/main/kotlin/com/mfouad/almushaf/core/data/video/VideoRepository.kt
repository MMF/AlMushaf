package com.mfouad.almushaf.core.data.video

import android.content.Context
import com.mfouad.almushaf.core.data.IoDispatcher
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.database.video.LessonWithProgress
import com.mfouad.almushaf.core.database.video.VideoDao
import com.mfouad.almushaf.core.database.video.VideoLessonEntity
import com.mfouad.almushaf.core.database.video.VideoProgressEntity
import com.mfouad.almushaf.core.model.ArabicNormalizer
import com.mfouad.almushaf.core.model.VideoLesson
import com.mfouad.almushaf.core.model.VideoSeries
import com.mfouad.almushaf.core.model.VideoSurahMatcher
import com.mfouad.almushaf.core.model.WatchRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** The catalog file's shape (bundled copy and remote copy are the same). */
@Serializable
private class CatalogDto(val version: Int = 1, val series: List<SeriesDto> = emptyList())

@Serializable
private class SeriesDto(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("scholar_ar") val scholarAr: String,
    @SerialName("scholar_en") val scholarEn: String,
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = "",
    val language: String = "ar",
    @SerialName("playlist_id") val playlistId: String,
    val thumbnail: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
    val surah: Int? = null,
) {
    fun toModel() = VideoSeries(id, titleAr, titleEn, scholarAr, scholarEn, descriptionAr, descriptionEn, language, playlistId, thumbnail, sortOrder, surah)
}

/** Where the list of series comes from. */
interface VideoCatalogSource {
    /** The copy shipped in the app, or the last remote copy that was fetched. */
    suspend fun local(): List<VideoSeries>
    /** Fetches the remote copy and keeps it for next time. Returns null when it cannot be had. */
    suspend fun refresh(): List<VideoSeries>?

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        /** Reads a catalog document. Entries without a playlist are dropped; order follows sort_order. */
        fun parse(text: String): List<VideoSeries> = json.decodeFromString<CatalogDto>(text).series
            .filter { it.id.isNotBlank() && it.playlistId.isNotBlank() }
            .map { it.toModel() }
            .sortedBy { it.sortOrder }
    }
}

@Singleton
class DefaultVideoCatalogSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
    @IoDispatcher private val io: CoroutineDispatcher,
) : VideoCatalogSource {
    private val cached get() = File(context.filesDir, "video/catalog.json")

    override suspend fun local(): List<VideoSeries> = withContext(io) {
        runCatching { VideoCatalogSource.parse(cached.readText()) }.getOrNull()
            ?: VideoCatalogSource.parse(context.assets.open("video/catalog.json").use { it.readBytes().decodeToString() })
    }

    override suspend fun refresh(): List<VideoSeries>? = withContext(io) {
        runCatching {
            val text = client.newCall(Request.Builder().url(REMOTE).build()).execute().use { r ->
                if (!r.isSuccessful) return@runCatching null
                r.body?.string()
            } ?: return@runCatching null
            // Only a document that parses replaces the stored copy.
            val parsed = VideoCatalogSource.parse(text)
            cached.parentFile?.mkdirs()
            cached.writeText(text)
            parsed
        }.getOrNull()
    }

    private companion object {
        const val REMOTE = "https://raw.githubusercontent.com/MMF/AlMushaf/main/downloads/video/catalog.json"
    }
}

sealed interface RefreshResult {
    /** The list was fetched now. */
    data object Refreshed : RefreshResult
    /** The stored list is recent enough; nothing was fetched. */
    data object Fresh : RefreshResult
    data class Failed(val error: Throwable, val hasCachedLessons: Boolean) : RefreshResult
}

/**
 * Video tafsir series and their lessons. Lesson lists are fetched from YouTube at most once a
 * day (or when asked), stored, and browsed offline. Watch progress is kept per video.
 */
@Singleton
class VideoRepository @Inject constructor(
    private val catalog: VideoCatalogSource,
    private val api: YouTubeApi,
    private val dao: VideoDao,
    private val quran: QuranRepository,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    /** Milliseconds now; replaced in tests. */
    var clock: () -> Long = System::currentTimeMillis

    private val refreshLock = Mutex()
    private var series: List<VideoSeries>? = null
    private var catalogCheckedAt = 0L

    /** The series to show. The remote catalog is consulted at most once a day. */
    suspend fun series(forceRefresh: Boolean = false): List<VideoSeries> {
        val now = clock()
        if (forceRefresh || now - catalogCheckedAt >= REFRESH_INTERVAL_MS) {
            catalogCheckedAt = now
            catalog.refresh()?.let { series = it }
        }
        return series ?: catalog.local().also { series = it }
    }

    /** For tests: forget the loaded catalog and read only the copy on the device. */
    fun useLocalCatalogOnly() {
        series = null
        catalogCheckedAt = Long.MAX_VALUE / 2
    }

    suspend fun seriesById(id: String): VideoSeries? = series().firstOrNull { it.id == id }

    fun lessons(seriesId: String): Flow<List<VideoLesson>> = dao.observeLessons(seriesId).map { rows -> rows.map { it.toModel() } }

    fun continueWatching(limit: Int = 10): Flow<List<VideoLesson>> = dao.observeContinueWatching(limit).map { rows -> rows.map { it.toModel() } }

    /** Per series: (lessons, watched). */
    fun counts(): Flow<Map<String, Pair<Int, Int>>> = dao.observeCounts().map { rows -> rows.associate { it.seriesId to (it.lessons to it.watched) } }

    /**
     * Brings a series' lesson list up to date. Without [force] nothing is fetched when the
     * stored list is less than a day old. A failure leaves the stored list as it was.
     */
    suspend fun refresh(series: VideoSeries, force: Boolean = false): RefreshResult = refreshLock.withLock {
        withContext(io) {
            val state = dao.seriesState(series.id)
            val now = clock()
            if (!force && state != null && now - state.fetchedAt < REFRESH_INTERVAL_MS) return@withContext RefreshResult.Fresh
            try {
                val matcher = VideoSurahMatcher(quran.surahs())
                val lessons = api.playlist(series.playlistId).mapIndexed { index, v ->
                    VideoLessonEntity(
                        seriesId = series.id,
                        videoId = v.videoId,
                        // Numbered again after private and deleted entries are left out.
                        position = index,
                        title = v.title,
                        titleSearch = ArabicNormalizer.normalize(v.title),
                        thumbnail = v.thumbnail,
                        // A series about one surah says so in the catalog; otherwise only a title that leaves no doubt.
                        surah = series.surah ?: matcher.match(v.title),
                    )
                }.distinctBy { it.videoId }
                dao.replaceLessons(series.id, lessons, now)
                RefreshResult.Refreshed
            } catch (e: java.io.IOException) {
                RefreshResult.Failed(e, hasCachedLessons = dao.lessonCount(series.id) > 0)
            } catch (e: kotlinx.serialization.SerializationException) {
                RefreshResult.Failed(e, hasCachedLessons = dao.lessonCount(series.id) > 0)
            }
        }
    }

    /** Records how far a video has been watched; it is marked watched at 90%, and stays so. */
    suspend fun saveProgress(seriesId: String, videoId: String, positionMs: Long, durationMs: Long) = withContext(io) {
        if (durationMs <= 0) return@withContext
        val before = dao.progress(videoId)
        dao.saveProgress(
            VideoProgressEntity(
                videoId = videoId,
                seriesId = seriesId,
                positionMs = positionMs.coerceIn(0, durationMs),
                durationMs = durationMs,
                watched = before?.watched == true || WatchRules.isWatched(positionMs, durationMs),
                updatedAt = clock(),
            ),
        )
    }

    /** Where to start a video: where it stopped, or the beginning if it was finished. */
    suspend fun resumePosition(videoId: String): Long = withContext(io) {
        dao.progress(videoId)?.let { WatchRules.resumeAt(it.positionMs, it.durationMs) } ?: 0L
    }

    private fun LessonWithProgress.toModel() = VideoLesson(
        seriesId = seriesId, videoId = videoId, position = position, title = title, thumbnail = thumbnail, surah = surah,
        positionMs = positionMs ?: 0, durationMs = durationMs ?: 0, watched = watched == true, updatedAt = updatedAt ?: 0,
    )

    companion object {
        const val REFRESH_INTERVAL_MS = 24 * 60 * 60 * 1000L

        /** Lessons whose title contains every word of the query (Arabic spelling variants folded). */
        fun search(lessons: List<VideoLesson>, query: String): List<VideoLesson> {
            val words = ArabicNormalizer.normalize(query).split(' ').filter { it.isNotBlank() }
            if (words.isEmpty()) return lessons
            return lessons.filter { lesson ->
                val title = ArabicNormalizer.normalize(lesson.title)
                // A bare number finds the lesson with that number.
                words.all { w -> title.contains(w) || w.toIntOrNull() == lesson.position + 1 }
            }
        }
    }
}
