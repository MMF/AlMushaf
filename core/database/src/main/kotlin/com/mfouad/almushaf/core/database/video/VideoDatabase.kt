package com.mfouad.almushaf.core.database.video

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** A lesson of a series, as listed by the playlist. Replaced whole on every refresh. */
@Entity(tableName = "video_lesson", primaryKeys = ["series_id", "video_id"], indices = [Index("series_id", "position")])
data class VideoLessonEntity(
    @ColumnInfo(name = "series_id") val seriesId: String,
    @ColumnInfo(name = "video_id") val videoId: String,
    val position: Int,
    val title: String,
    /** Normalised title for searching within a series. */
    @ColumnInfo(name = "title_search") val titleSearch: String,
    val thumbnail: String?,
    val surah: Int?,
)

/** When a series' lesson list was last fetched. */
@Entity(tableName = "video_series_state")
data class VideoSeriesStateEntity(
    @PrimaryKey @ColumnInfo(name = "series_id") val seriesId: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
)

/** How far the user has watched a video. Kept when the lesson list is refreshed. */
@Entity(tableName = "video_progress")
data class VideoProgressEntity(
    @PrimaryKey @ColumnInfo(name = "video_id") val videoId: String,
    @ColumnInfo(name = "series_id") val seriesId: String,
    @ColumnInfo(name = "position_ms") val positionMs: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    val watched: Boolean,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

data class LessonWithProgress(
    @ColumnInfo(name = "series_id") val seriesId: String,
    @ColumnInfo(name = "video_id") val videoId: String,
    val position: Int,
    val title: String,
    val thumbnail: String?,
    val surah: Int?,
    @ColumnInfo(name = "position_ms") val positionMs: Long?,
    @ColumnInfo(name = "duration_ms") val durationMs: Long?,
    val watched: Boolean?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long?,
)

data class SeriesCount(
    @ColumnInfo(name = "series_id") val seriesId: String,
    val lessons: Int,
    val watched: Int,
)

@Dao
interface VideoDao {
    @Query(
        "SELECT l.series_id, l.video_id, l.position, l.title, l.thumbnail, l.surah, p.position_ms, p.duration_ms, p.watched, p.updated_at " +
            "FROM video_lesson l LEFT JOIN video_progress p ON p.video_id = l.video_id " +
            "WHERE l.series_id = :seriesId ORDER BY l.position",
    )
    fun observeLessons(seriesId: String): Flow<List<LessonWithProgress>>

    /** Lessons started but not finished, most recent first. */
    @Query(
        "SELECT l.series_id, l.video_id, l.position, l.title, l.thumbnail, l.surah, p.position_ms, p.duration_ms, p.watched, p.updated_at " +
            "FROM video_progress p JOIN video_lesson l ON l.video_id = p.video_id AND l.series_id = p.series_id " +
            "WHERE p.watched = 0 AND p.position_ms > 0 ORDER BY p.updated_at DESC LIMIT :limit",
    )
    fun observeContinueWatching(limit: Int): Flow<List<LessonWithProgress>>

    @Query(
        "SELECT l.series_id, COUNT(*) AS lessons, COALESCE(SUM(p.watched), 0) AS watched " +
            "FROM video_lesson l LEFT JOIN video_progress p ON p.video_id = l.video_id GROUP BY l.series_id",
    )
    fun observeCounts(): Flow<List<SeriesCount>>

    @Query("SELECT * FROM video_series_state WHERE series_id = :seriesId")
    suspend fun seriesState(seriesId: String): VideoSeriesStateEntity?

    @Query("SELECT COUNT(*) FROM video_lesson WHERE series_id = :seriesId")
    suspend fun lessonCount(seriesId: String): Int

    @Query("SELECT * FROM video_progress WHERE video_id = :videoId")
    suspend fun progress(videoId: String): VideoProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: VideoProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<VideoLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSeriesState(state: VideoSeriesStateEntity)

    @Query("DELETE FROM video_lesson WHERE series_id = :seriesId")
    suspend fun deleteLessons(seriesId: String)

    /** Swaps in a freshly fetched list. Progress is in its own table and survives. */
    @Transaction
    suspend fun replaceLessons(seriesId: String, lessons: List<VideoLessonEntity>, fetchedAt: Long) {
        deleteLessons(seriesId)
        insertLessons(lessons)
        saveSeriesState(VideoSeriesStateEntity(seriesId, fetchedAt))
    }
}

/** Lesson lists cached from YouTube, and the user's watch progress. */
@Database(
    entities = [VideoLessonEntity::class, VideoSeriesStateEntity::class, VideoProgressEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class VideoDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao

    companion object {
        const val FILE = "video.db"
    }
}
