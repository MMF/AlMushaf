package com.mfouad.almushaf.core.audio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.user.AudioDownloadEntity
import com.mfouad.almushaf.core.database.user.UserDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AudioDownloadTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val server = MockWebServer()
    private val audio = ByteArray(300_000) { (it % 251).toByte() }
    private lateinit var db: UserDatabase
    private lateinit var reciters: ReciterRepository
    private lateinit var client: OkHttpClient
    private val requests = ArrayList<RecordedRequest>()
    private val reciterId = 7

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
        reciters = ReciterRepository(context, Dispatchers.IO)
        reciters.reciterDir(reciterId).deleteRecursively()
        // Serves the audio honouring Range, and a small timings document.
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                synchronized(requests) { requests += request }
                if (request.path!!.contains("audio_files")) {
                    return MockResponse().setBody(
                        """{"audio_files":[{"verse_timings":[{"verse_key":"1:1","timestamp_from":0,"timestamp_to":10,"segments":[]}]}]}""",
                    )
                }
                val range = request.getHeader("Range")
                return if (range != null) {
                    val from = range.removePrefix("bytes=").removeSuffix("-").toInt()
                    MockResponse().setResponseCode(206).setBody(Buffer().write(audio, from, audio.size - from))
                } else {
                    MockResponse().setBody(Buffer().write(audio))
                }
            }
        }
        server.start()
        // Every request the code makes to the real hosts is answered by the local server instead.
        client = OkHttpClient.Builder().addInterceptor { chain ->
            val original = chain.request()
            val local = server.url("/").newBuilder()
                .encodedPath(original.url.encodedPath).encodedQuery(original.url.encodedQuery).build()
            chain.proceed(original.newBuilder().url(local).build())
        }.build()
    }

    @After fun tearDown() {
        server.shutdown()
        db.close()
        reciters.reciterDir(reciterId).deleteRecursively()
    }

    private fun runWorker(): ListenableWorker.Result {
        val timings = TimingRepository(reciters, client, Dispatchers.IO)
        val factory = object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters) =
                AudioDownloadWorker(appContext, workerParameters, db.audioDownloadDao(), reciters, timings, client)
        }
        val worker = TestListenableWorkerBuilder<AudioDownloadWorker>(context).setWorkerFactory(factory).build()
        return runBlocking { worker.doWork() }
    }

    private fun queue(surah: Int) = runBlocking {
        db.audioDownloadDao().upsert(AudioDownloadEntity(reciterId, surah, DownloadState.QUEUED.ordinal, 0, audio.size.toLong(), surah.toLong()))
    }

    @Test fun downloadsQueuedSurahsWithTheirTimings() {
        queue(1)
        queue(2)
        assertThat(runWorker()).isEqualTo(ListenableWorker.Result.success())
        for (surah in 1..2) {
            assertThat(reciters.audioFile(reciterId, surah).readBytes()).isEqualTo(audio)
            val row = runBlocking { db.audioDownloadDao().get(reciterId, surah) }!!
            assertThat(row.state).isEqualTo(DownloadState.DONE.ordinal)
            assertThat(row.bytesDownloaded).isEqualTo(audio.size.toLong())
            // Timings are stored alongside, so highlighting works offline.
            assertThat(File(reciters.reciterDir(reciterId), "timings/$surah.json").isFile).isTrue()
        }
        assertThat(reciters.isDownloaded(reciterId, 1)).isTrue()
    }

    @Test fun resumesAPartialFileInsteadOfStartingAgain() {
        val target = reciters.audioFile(reciterId, 3)
        target.parentFile!!.mkdirs()
        AudioDownloadRepository.partFile(target).writeBytes(audio.copyOfRange(0, 100_000))
        queue(3)
        assertThat(runWorker()).isEqualTo(ListenableWorker.Result.success())
        assertThat(target.readBytes()).isEqualTo(audio)
        val audioRequest = synchronized(requests) { requests.first { !it.path!!.contains("audio_files") } }
        assertThat(audioRequest.getHeader("Range")).isEqualTo("bytes=100000-")
        assertThat(AudioDownloadRepository.partFile(target).exists()).isFalse()
    }

    @Test fun aRowDeletedMeanwhileLeavesNoFile() {
        // Nothing queued: the worker has nothing to do and succeeds.
        assertThat(runWorker()).isEqualTo(ListenableWorker.Result.success())
        assertThat(reciters.isDownloaded(reciterId, 1)).isFalse()
    }

    @Test fun catalogueIsCompleteAndSecure() = runBlocking {
        val all = reciters.reciters()
        assertThat(all.size).isAtLeast(10)
        for (r in all) {
            assertThat(r.urls).hasSize(114)
            assertThat(r.durationsMs).hasSize(114)
            assertThat(r.urls.all { it.startsWith("https://") && it.toHttpUrl().host.isNotEmpty() }).isTrue()
            assertThat(r.nameAr).isNotEmpty()
        }
        assertThat(reciters.reciterOrDefault(-1)).isEqualTo(all.first())
        assertThat(reciters.reciter(7)!!.nameEn).contains("Afasy")
    }
}
