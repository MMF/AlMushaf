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
import com.mfouad.almushaf.core.model.MushafId
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Downloads every page font of a mushaf so it reads fully offline. Resumable: each page is a
 * separate verified file, so an interrupted run simply continues with what is missing.
 */
@HiltWorker
class MushafDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val fonts: PageFontStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val mushaf = MushafId(inputData.getString(KEY_MUSHAF) ?: return Result.failure())
        val around = inputData.getInt(KEY_AROUND, 1)
        var failures = 0
        for (page in fonts.missingPages(mushaf, around)) {
            if (isStopped) return Result.retry()
            if (fonts.ensure(mushaf, page) == null) {
                failures++
                if (failures >= MAX_FAILURES) return Result.retry()
            }
        }
        fonts.refreshState(mushaf)
        return if (fonts.missingPages(mushaf).isEmpty()) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_MUSHAF = "mushaf"
        const val KEY_AROUND = "around"
        private const val MAX_FAILURES = 5
        fun workName(mushaf: MushafId) = "mushaf-download-${mushaf.value}"
    }
}

@Singleton
class MushafDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val workManager get() = WorkManager.getInstance(context)

    fun start(mushaf: MushafId, aroundPage: Int = 1, wifiOnly: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<MushafDownloadWorker>()
            .setInputData(
                workDataOf(
                    MushafDownloadWorker.KEY_MUSHAF to mushaf.value,
                    MushafDownloadWorker.KEY_AROUND to aroundPage,
                ),
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        workManager.enqueueUniqueWork(MushafDownloadWorker.workName(mushaf), ExistingWorkPolicy.KEEP, request)
    }

    fun cancel(mushaf: MushafId) {
        workManager.cancelUniqueWork(MushafDownloadWorker.workName(mushaf))
    }

    /** True while a download is queued or running. */
    fun active(mushaf: MushafId): Flow<Boolean> =
        workManager.getWorkInfosForUniqueWorkFlow(MushafDownloadWorker.workName(mushaf)).map { infos ->
            infos.any { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
        }
}
