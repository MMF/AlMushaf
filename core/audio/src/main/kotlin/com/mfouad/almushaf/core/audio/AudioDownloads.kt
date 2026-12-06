package com.mfouad.almushaf.core.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mfouad.almushaf.core.data.ChecksumMismatchException
import com.mfouad.almushaf.core.data.Checksums
import com.mfouad.almushaf.core.data.IoDispatcher
import com.mfouad.almushaf.core.database.user.AudioDownloadDao
import com.mfouad.almushaf.core.database.user.AudioDownloadEntity
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import javax.inject.Inject
import javax.inject.Singleton

enum class DownloadState { QUEUED, DOWNLOADING, PAUSED, DONE, FAILED }

data class AudioDownload(
    val reciterId: Int,
    val surah: Int,
    val state: DownloadState,
    val bytesDownloaded: Long,
    val totalBytes: Long,
) {
    val fraction: Float get() = if (totalBytes <= 0) 0f else (bytesDownloaded.toFloat() / totalBytes).coerceIn(0f, 1f)
}

/** The queue of recitation downloads: add, pause, resume, delete, and how much space they use. */
@Singleton
class AudioDownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AudioDownloadDao,
    private val reciters: ReciterRepository,
    private val preferences: UserPreferencesStore,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    val all: Flow<List<AudioDownload>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    fun forReciter(reciterId: Int): Flow<Map<Int, AudioDownload>> =
        dao.observeReciter(reciterId).map { list -> list.associate { it.surah to it.toModel() } }

    /**
     * Makes sure a surah is on the device in verified form, downloading it ahead of everything
     * else in the queue if needed. Recitation plays only from verified files.
     *
     * @param onProgress fraction downloaded so far
     * @return false when it could not be downloaded or failed verification
     */
    suspend fun ensureDownloaded(reciterId: Int, surah: Int, onProgress: (Float) -> Unit = {}): Boolean {
        if (reciters.isDownloaded(reciterId, surah)) return true
        enqueue(reciterId, listOf(surah), urgent = true)
        val final = dao.observeReciter(reciterId).map { rows -> rows.firstOrNull { it.surah == surah } }.first { row ->
            if (row != null && row.totalBytes > 0) onProgress(row.bytesDownloaded.toFloat() / row.totalBytes)
            row == null || row.state == DownloadState.DONE.ordinal || row.state == DownloadState.FAILED.ordinal ||
                row.state == DownloadState.PAUSED.ordinal
        }
        return final?.state == DownloadState.DONE.ordinal && reciters.isDownloaded(reciterId, surah)
    }

    /** Queues the surahs that are not already downloaded or queued. [urgent] puts them at the front. */
    suspend fun enqueue(reciterId: Int, surahs: Collection<Int>, urgent: Boolean = false) {
        val reciter = reciters.reciter(reciterId) ?: return
        val now = if (urgent) 0L else System.currentTimeMillis()
        // The basmala recited before a surah whose file lacks it is taken from al-Fatihah,
        // so that goes with it: recitation is then complete without a connection too.
        val wanted = if (surahs.any(reciter::needsBasmalaBefore)) (surahs + 1).distinct() else surahs
        val rows = wanted.filter { it in 1..114 }.mapNotNull { surah ->
            val existing = dao.get(reciterId, surah)
            when (existing?.state) {
                DownloadState.DONE.ordinal -> if (reciters.isDownloaded(reciterId, surah)) null else existing.copy(state = 0, bytesDownloaded = 0)
                DownloadState.QUEUED.ordinal -> if (urgent) existing.copy(queuedAt = now) else null
                DownloadState.DOWNLOADING.ordinal -> null
                null -> AudioDownloadEntity(reciterId, surah, DownloadState.QUEUED.ordinal, 0, reciter.size(surah), now + surah)
                else -> existing.copy(state = DownloadState.QUEUED.ordinal, queuedAt = if (urgent) now else existing.queuedAt)
            }
        }
        if (rows.isNotEmpty()) dao.upsertAll(rows)
        startWorker()
    }

    suspend fun pauseAll() {
        dao.setStateWhere(listOf(DownloadState.QUEUED.ordinal, DownloadState.DOWNLOADING.ordinal), DownloadState.PAUSED.ordinal)
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    suspend fun resumeAll() {
        dao.setStateWhere(listOf(DownloadState.PAUSED.ordinal, DownloadState.FAILED.ordinal), DownloadState.QUEUED.ordinal)
        startWorker()
    }

    /** Removes a surah: cancels it when pending, deletes the file when stored. */
    suspend fun delete(reciterId: Int, surah: Int) = withContext(io) {
        dao.delete(reciterId, surah)
        reciters.audioFile(reciterId, surah).delete()
        partFile(reciters.audioFile(reciterId, surah)).delete()
    }

    suspend fun deleteReciter(reciterId: Int) = withContext(io) {
        dao.deleteReciter(reciterId)
        File(reciters.reciterDir(reciterId), "verified").listFiles { f -> f.name.endsWith(".mp3") || f.name.endsWith(".part") }?.forEach { it.delete() }
    }

    /** Clears everything that has not finished downloading. */
    suspend fun cancelPending() = withContext(io) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        dao.deleteUnfinished()
        File(context.filesDir, "audio").walkTopDown().filter { it.name.endsWith(".part") }.forEach { it.delete() }
    }

    /** Bytes of stored audio per reciter id. */
    suspend fun storageByReciter(): Map<Int, Long> = withContext(io) {
        File(context.filesDir, "audio").listFiles().orEmpty().mapNotNull { dir ->
            val id = dir.name.toIntOrNull() ?: return@mapNotNull null
            val size = File(dir, "verified").listFiles { f -> f.name.endsWith(".mp3") }.orEmpty().sumOf { it.length() }
            if (size > 0) id to size else null
        }.toMap()
    }

    private suspend fun startWorker() {
        val wifiOnly = preferences.preferences.first().downloadOverWifiOnly
        val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    private fun AudioDownloadEntity.toModel() = AudioDownload(
        reciterId, surah, DownloadState.entries.getOrElse(state) { DownloadState.FAILED }, bytesDownloaded, totalBytes,
    )

    companion object {
        const val WORK_NAME = "audio-downloads"
        fun partFile(target: File) = File(target.parentFile, "${target.name}.part")
    }
}

/**
 * Works through the download queue one surah at a time. Each file resumes from where it
 * stopped (HTTP range), and its timings are fetched with it so highlighting works offline.
 */
@HiltWorker
class AudioDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val dao: AudioDownloadDao,
    private val reciters: ReciterRepository,
    private val timings: TimingRepository,
    private val client: OkHttpClient,
    private val pins: AudioPinSource,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(kotlinx.coroutines.Dispatchers.IO) {
        var failures = 0
        while (true) {
            if (isStopped) return@withContext Result.retry()
            val next = dao.next() ?: break
            val reciter = reciters.reciter(next.reciterId)
            if (reciter == null) {
                dao.delete(next.reciterId, next.surah)
                continue
            }
            runCatching { setForeground(foregroundInfo(reciter, next.surah)) }
            try {
                download(reciter, next)
                timings.get(reciter.id, next.surah)
                failures = 0
            } catch (e: IOException) {
                if (isStopped) {
                    // Paused or interrupted: the row keeps its progress and state for next time.
                    return@withContext Result.retry()
                }
                failures++
                dao.update(next.reciterId, next.surah, DownloadState.FAILED.ordinal, partLength(reciter, next.surah), next.totalBytes)
                if (failures >= 3) return@withContext Result.retry()
            }
        }
        Result.success()
    }

    private fun partLength(reciter: Reciter, surah: Int) =
        AudioDownloadRepository.partFile(reciters.audioFile(reciter.id, surah)).length()

    private suspend fun download(reciter: Reciter, row: AudioDownloadEntity) {
        val target = reciters.audioFile(reciter.id, row.surah)
        target.parentFile?.mkdirs()
        val part = AudioDownloadRepository.partFile(target)
        var have = if (part.isFile) part.length() else 0L
        val request = Request.Builder().url(reciter.url(row.surah)).apply {
            if (have > 0) header("Range", "bytes=$have-")
        }.build()
        client.newCall(request).execute().use { response ->
            if (response.code == 416) {
                // The partial file is already complete.
                finish(part, target, row, have)
                return
            }
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            if (have > 0 && response.code != 206) have = 0 // the server ignored the range: start over
            val body = response.body ?: throw IOException("empty body")
            val total = if (body.contentLength() > 0) have + body.contentLength() else row.totalBytes
            dao.update(row.reciterId, row.surah, DownloadState.DOWNLOADING.ordinal, have, total)
            RandomAccessFile(part, "rw").use { file ->
                file.setLength(have)
                file.seek(have)
                body.byteStream().use { input ->
                    val buffer = ByteArray(128 * 1024)
                    var sinceReport = 0L
                    while (true) {
                        if (isStopped) throw IOException("stopped")
                        val n = input.read(buffer)
                        if (n < 0) break
                        file.write(buffer, 0, n)
                        have += n
                        sinceReport += n
                        if (sinceReport >= REPORT_EVERY) {
                            sinceReport = 0
                            // A pause or delete may have changed the row while we were writing.
                            val current = dao.get(row.reciterId, row.surah)
                            if (current == null || current.state == DownloadState.PAUSED.ordinal) throw IOException("stopped")
                            dao.update(row.reciterId, row.surah, DownloadState.DOWNLOADING.ordinal, have, total)
                        }
                    }
                }
            }
            if (total > 0 && have != total) throw IOException("incomplete: $have of $total bytes")
            finish(part, target, row, have)
        }
    }

    private suspend fun finish(part: File, target: File, row: AudioDownloadEntity, size: Long) {
        if (dao.get(row.reciterId, row.surah) == null) {
            part.delete() // deleted by the user meanwhile
            return
        }
        // Fail closed: the file is kept only when it is byte-identical to the pinned recording.
        val pin = pins.load().audio(row.reciterId, row.surah)
        if (pin == null || Checksums.sha256(part) != pin.sha256) {
            part.delete()
            throw ChecksumMismatchException("reciter ${row.reciterId} surah ${row.surah}")
        }
        target.parentFile?.mkdirs()
        if (!part.renameTo(target)) throw IOException("cannot store ${target.name}")
        dao.update(row.reciterId, row.surah, DownloadState.DONE.ordinal, size, size)
    }

    private fun foregroundInfo(reciter: Reciter, surah: Int): ForegroundInfo {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, applicationContext.getString(R.string.audio_channel_downloads), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_recitation)
            .setContentTitle(applicationContext.getString(R.string.audio_download_notification_title))
            .setContentText(applicationContext.getString(R.string.audio_download_notification_text, reciter.nameAr, surah.toString()))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(0, 0, true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        const val CHANNEL = "audio_downloads"
        const val NOTIFICATION_ID = 4101
        const val REPORT_EVERY = 512 * 1024L
    }
}
