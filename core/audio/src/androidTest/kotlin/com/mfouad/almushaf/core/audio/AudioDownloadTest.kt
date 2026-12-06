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
    private val timingJson = """{"audio_files":[{"verse_timings":[{"verse_key":"1:1","timestamp_from":0,"timestamp_to":10,"segments":[]}]}]}"""
    private val timingFile: ByteArray = java.io.ByteArrayOutputStream().also { out ->
        java.util.zip.GZIPOutputStream(out).use { it.write(timingJson.toByteArray()) }
    }.toByteArray()
    /** What the audio host sends; a test can swap it to simulate a changed or corrupted file. */
    private var servedAudio = audio
    private lateinit var pins: AudioPins

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
        server.start()
        // Pins as the pipeline records them: every file of the reciter has a known checksum.
        pins = AudioPins(
            version = "test",
            timingsBaseUrl = server.url("/timings").toString().trimEnd('/'),
            timings = mapOf("7" to List(114) { com.mfouad.almushaf.core.data.Checksums.sha256(timingFile) }),
            audio = mapOf("7" to List(114) { AudioPins.FilePin(com.mfouad.almushaf.core.data.Checksums.sha256(audio), audio.size.toLong()) }),
        )
        reciters = ReciterRepository(context, { pins }, Dispatchers.IO)
        reciters.reciterDir(reciterId).deleteRecursively()
        // Serves the audio honouring Range, and a small timings document.
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                synchronized(requests) { requests += request }
                if (request.path!!.startsWith("/timings/")) return MockResponse().setBody(Buffer().write(timingFile))
                val range = request.getHeader("Range")
                return if (range != null) {
                    val from = range.removePrefix("bytes=").removeSuffix("-").toInt()
                    MockResponse().setResponseCode(206).setBody(Buffer().write(servedAudio, from, servedAudio.size - from))
                } else {
                    MockResponse().setBody(Buffer().write(servedAudio))
                }
            }
        }
        // Requests to the real audio host are answered by the local server instead.
        client = OkHttpClient.Builder().addInterceptor { chain ->
            val original = chain.request()
            if (original.url.host == server.hostName) return@addInterceptor chain.proceed(original)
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
        val timings = TimingRepository(reciters, client, { pins }, Dispatchers.IO)
        val factory = object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters) =
                AudioDownloadWorker(appContext, workerParameters, db.audioDownloadDao(), reciters, timings, client, { pins })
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
            assertThat(File(reciters.reciterDir(reciterId), "verified/timings/$surah.json").isFile).isTrue()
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
        val audioRequest = synchronized(requests) { requests.first { !it.path!!.startsWith("/timings/") } }
        assertThat(audioRequest.getHeader("Range")).isEqualTo("bytes=100000-")
        assertThat(AudioDownloadRepository.partFile(target).exists()).isFalse()
    }

    @Test fun aFileThatDoesNotMatchItsPinnedChecksumIsDeletedAndNeverPlayable() {
        servedAudio = audio.copyOf().also { it[1234] = 0x55 }
        queue(4)
        runWorker()
        assertThat(reciters.isDownloaded(reciterId, 4)).isFalse()
        val dir = File(reciters.reciterDir(reciterId), "verified")
        assertThat(dir.listFiles { f -> f.name.startsWith("4.") }.orEmpty().toList()).isEmpty()
        assertThat(runBlocking { db.audioDownloadDao().get(reciterId, 4) }!!.state).isEqualTo(DownloadState.FAILED.ordinal)
    }

    @Test fun timingsThatDoNotMatchTheirPinAreNotUsed() = runBlocking {
        val wrong = pins.copy(timings = mapOf("7" to List(114) { "0".repeat(64) }))
        val timings = TimingRepository(reciters, client, { wrong }, Dispatchers.IO)
        assertThat(timings.get(reciterId, 1)).isNull()
        assertThat(File(reciters.reciterDir(reciterId), "verified/timings/1.json").exists()).isFalse()
        assertThat(TimingRepository(reciters, client, { pins }, Dispatchers.IO).get(reciterId, 1)).isNotNull()
    }

    @Test fun aRowDeletedMeanwhileLeavesNoFile() {
        // Nothing queued: the worker has nothing to do and succeeds.
        assertThat(runWorker()).isEqualTo(ListenableWorker.Result.success())
        assertThat(reciters.isDownloaded(reciterId, 1)).isFalse()
    }

    @Test fun onlyRecitersWhoseFilesAreAllPinnedAreOffered() = runBlocking {
        assertThat(reciters.reciters().map { it.id }).containsExactly(7)
        val none = ReciterRepository(context, { pins.copy(audio = emptyMap()) }, Dispatchers.IO)
        assertThat(none.reciters()).isEmpty()
    }

    @Test fun theShippedCatalogueKnowsWhereTheBasmalaHasToBeRecited() = runBlocking {
        val shipped = ReciterRepository(context, { AssetAudioPinSource(context).load() }, Dispatchers.IO).reciters()
        assertThat(shipped.size).isAtLeast(17)
        for (r in shipped) {
            // Never before al-Fatihah, whose first ayah it is, nor before at-Tawbah, which has none.
            assertThat(r.needsBasmalaBefore(1)).isFalse()
            assertThat(r.needsBasmalaBefore(9)).isFalse()
            if (r.basmalaMissing.isNotEmpty()) {
                // It is cut from the reciter's own al-Fatihah: a few seconds near its start, after
                // the isti'adha where the file opens with one.
                assertThat(r.basmalaFromMs!!).isIn(0L..10_000L)
                assertThat(r.basmalaToMs!! - r.basmalaFromMs!!).isIn(2_000L..15_000L)
            }
        }
        // Quran.com's files start at ayah 1: the basmala is recited before them.
        val afasy = shipped.first { it.id == 7 }
        assertThat((2..114).filter { it != 9 }.all(afasy::needsBasmalaBefore)).isTrue()
        // Yasser ad-Dussary's files have it up to an-Naba and not after.
        val dussary = shipped.first { it.id == 97 }
        assertThat(dussary.needsBasmalaBefore(2)).isFalse()
        assertThat(dussary.needsBasmalaBefore(78)).isFalse()
        assertThat(dussary.needsBasmalaBefore(79)).isTrue()
        assertThat(dussary.needsBasmalaBefore(114)).isTrue()
        // The mp3quran.net reciters' files open with it themselves.
        val ghamdi = shipped.first { it.id == 1030 }
        assertThat(ghamdi.nameAr).contains("الغامدي")
        assertThat((1..114).none(ghamdi::needsBasmalaBefore)).isTrue()
        assertThat(ghamdi.durationsMs.all { it > 0 }).isTrue()
    }

    @Test fun catalogueIsCompleteAndSecure() = runBlocking {
        val all = reciters.reciters()
        assertThat(all).isNotEmpty()
        for (r in all) {
            assertThat(r.urls).hasSize(114)
            assertThat(r.durationsMs).hasSize(114)
            assertThat(r.urls.all { it.startsWith("https://") && it.toHttpUrl().host.isNotEmpty() }).isTrue()
            assertThat(r.nameAr).isNotEmpty()
        }
        assertThat(reciters.reciterOrDefault(-1)).isEqualTo(all.first())
        assertThat(reciters.reciter(7)!!.nameEn).contains("Afasy")
        // The shipped pins file parses and names the pinned version.
        assertThat(AssetAudioPinSource(context).load().version).isNotEmpty()
    }
}
