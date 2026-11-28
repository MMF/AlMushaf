package com.mfouad.almushaf.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.data.video.RefreshResult
import com.mfouad.almushaf.core.data.video.VideoCatalogSource
import com.mfouad.almushaf.core.data.video.VideoFetchException
import com.mfouad.almushaf.core.data.video.VideoRepository
import com.mfouad.almushaf.core.data.video.YouTubeApi
import com.mfouad.almushaf.core.data.video.YouTubeConfig
import com.mfouad.almushaf.core.database.quran.QuranDatabase
import com.mfouad.almushaf.core.database.video.VideoDatabase
import com.mfouad.almushaf.core.model.VideoSeries
import com.mfouad.almushaf.core.model.VideoSurahMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val server = MockWebServer()
    private val quranDb = Room.databaseBuilder(context, QuranDatabase::class.java, "video-test-quran.db").createFromAsset(QuranDatabase.ASSET).build()
    private val quran = QuranRepository(quranDb.quranDao())
    private lateinit var db: VideoDatabase
    private lateinit var repo: VideoRepository
    private var now = 1_000_000_000_000L
    private val requests = ArrayList<RecordedRequest>()
    /** token ("" for the first page) -> response */
    private val pages = HashMap<String, MockResponse>()
    private val series = VideoSeries("s1", "ع", "S", "ش", "Sh", playlistId = "PLtest")
    private var catalogSeries = listOf(series)

    private fun item(id: String, title: String, position: Int, privacy: String = "public", thumbs: Boolean = true) =
        """{"snippet":{"title":"$title","position":$position,"resourceId":{"videoId":"$id"}""" +
            (if (thumbs) ""","thumbnails":{"medium":{"url":"https://i/$id.jpg"}}""" else "") +
            """},"status":{"privacyStatus":"$privacy"}}"""

    private fun page(items: List<String>, next: String? = null) = MockResponse().setBody(
        """{"items":[${items.joinToString(",")}]""" + (next?.let { ""","nextPageToken":"$it"""" } ?: "") + "}",
    )

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, VideoDatabase::class.java).build()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                return pages[request.requestUrl!!.queryParameter("pageToken").orEmpty()] ?: MockResponse().setResponseCode(500)
            }
        }
        server.start()
        repo = repository("KEY")
    }

    private fun repository(key: String): VideoRepository {
        val api = YouTubeApi(OkHttpClient(), YouTubeConfig(server.url("/youtube/v3/"), key, "com.almushaf.app", "AB12"))
        val catalog = object : VideoCatalogSource {
            override suspend fun local() = catalogSeries
            override suspend fun refresh(): List<VideoSeries>? = null
        }
        return VideoRepository(catalog, api, db.videoDao(), quran, Dispatchers.IO).also { it.clock = { now } }
    }

    @After fun tearDown() {
        server.shutdown()
        db.close()
        quranDb.close()
    }

    // ---- pagination -------------------------------------------------------------------

    @Test fun followsEveryPageAndKeepsPlaylistOrder(): Unit = runBlocking {
        pages[""] = page((0 until 50).map { item("v$it", "Lesson $it", it) }, next = "T2")
        pages["T2"] = page((50 until 100).map { item("v$it", "Lesson $it", it) }, next = "T3")
        pages["T3"] = page((100 until 120).map { item("v$it", "Lesson $it", it) })
        assertThat(repo.refresh(series)).isEqualTo(RefreshResult.Refreshed)
        val lessons = repo.lessons("s1").first()
        assertThat(lessons.map { it.videoId }).isEqualTo((0 until 120).map { "v$it" })
        assertThat(lessons.map { it.position }).isEqualTo((0 until 120).toList())
        assertThat(requests).hasSize(3)
        val first = requests.first()
        assertThat(first.requestUrl!!.queryParameter("playlistId")).isEqualTo("PLtest")
        assertThat(first.requestUrl!!.queryParameter("maxResults")).isEqualTo("50")
        assertThat(first.requestUrl!!.queryParameter("key")).isEqualTo("KEY")
        // What lets a key restricted to this app be accepted.
        assertThat(first.getHeader("X-Android-Package")).isEqualTo("com.almushaf.app")
        assertThat(first.getHeader("X-Android-Cert")).isEqualTo("AB12")
    }

    @Test fun privateAndDeletedVideosAreLeftOutAndLessonsRenumbered(): Unit = runBlocking {
        pages[""] = page(
            listOf(
                item("a", "One", 0),
                item("b", "Private video", 1, privacy = "private", thumbs = false),
                item("c", "Deleted video", 2, privacy = "privacyStatusUnspecified", thumbs = false),
                item("d", "Deleted video", 3, thumbs = false),
                item("e", "Two", 4, privacy = "unlisted"),
            ),
        )
        repo.refresh(series)
        val lessons = repo.lessons("s1").first()
        assertThat(lessons.map { it.videoId }).containsExactly("a", "e").inOrder()
        assertThat(lessons.map { it.position }).containsExactly(0, 1).inOrder()
    }

    // ---- caching ----------------------------------------------------------------------

    @Test fun aListLessThanADayOldIsNotFetchedAgainUnlessAsked(): Unit = runBlocking {
        pages[""] = page(listOf(item("a", "One", 0)))
        assertThat(repo.refresh(series)).isEqualTo(RefreshResult.Refreshed)
        now += VideoRepository.REFRESH_INTERVAL_MS - 1
        assertThat(repo.refresh(series)).isEqualTo(RefreshResult.Fresh)
        assertThat(requests).hasSize(1)
        // Pull to refresh.
        assertThat(repo.refresh(series, force = true)).isEqualTo(RefreshResult.Refreshed)
        assertThat(requests).hasSize(2)
        now += VideoRepository.REFRESH_INTERVAL_MS
        assertThat(repo.refresh(series)).isEqualTo(RefreshResult.Refreshed)
        assertThat(requests).hasSize(3)
    }

    @Test fun aFailedRefreshKeepsTheStoredListForOfflineBrowsing(): Unit = runBlocking {
        pages[""] = page(listOf(item("a", "One", 0), item("b", "Two", 1)))
        repo.refresh(series)
        pages[""] = MockResponse().setResponseCode(503)
        val result = repo.refresh(series, force = true)
        assertThat(result).isInstanceOf(RefreshResult.Failed::class.java)
        assertThat((result as RefreshResult.Failed).hasCachedLessons).isTrue()
        assertThat(repo.lessons("s1").first()).hasSize(2)
    }

    @Test fun quotaAndKeyErrorsAreToldApart(): Unit = runBlocking {
        pages[""] = MockResponse().setResponseCode(403).setBody("""{"error":{"errors":[{"reason":"quotaExceeded"}]}}""")
        val quota = repo.refresh(series) as RefreshResult.Failed
        assertThat(quota.error).isInstanceOf(VideoFetchException.QuotaExceeded::class.java)
        assertThat(quota.hasCachedLessons).isFalse()
        pages[""] = MockResponse().setResponseCode(403).setBody("""{"error":{"errors":[{"reason":"forbidden"}]}}""")
        assertThat((repo.refresh(series) as RefreshResult.Failed).error).isInstanceOf(VideoFetchException.KeyRefused::class.java)
        pages[""] = MockResponse().setResponseCode(404).setBody("""{"error":{"errors":[{"reason":"playlistNotFound"}]}}""")
        assertThat((repo.refresh(series) as RefreshResult.Failed).error).isInstanceOf(VideoFetchException.PlaylistNotFound::class.java)
    }

    @Test fun aBuildWithoutAKeyMakesNoRequest(): Unit = runBlocking {
        val result = repository("").refresh(series) as RefreshResult.Failed
        assertThat(result.error).isInstanceOf(VideoFetchException.NotConfigured::class.java)
        assertThat(requests).isEmpty()
    }

    // ---- progress ---------------------------------------------------------------------

    @Test fun progressIsSavedResumedAndMarkedWatchedAtNinetyPercent(): Unit = runBlocking {
        pages[""] = page(listOf(item("a", "One", 0), item("b", "Two", 1)))
        repo.refresh(series)
        repo.saveProgress("s1", "a", 60_000, 600_000)
        var a = repo.lessons("s1").first().first()
        assertThat(a.positionMs).isEqualTo(60_000)
        assertThat(a.watched).isFalse()
        assertThat(repo.resumePosition("a")).isEqualTo(60_000)
        assertThat(repo.continueWatching().first().map { it.videoId }).containsExactly("a")

        repo.saveProgress("s1", "a", 539_999, 600_000)
        assertThat(repo.lessons("s1").first().first().watched).isFalse()
        repo.saveProgress("s1", "a", 540_000, 600_000)
        a = repo.lessons("s1").first().first()
        assertThat(a.watched).isTrue()
        // Finished: it leaves "continue watching" and starts from the beginning next time.
        assertThat(repo.continueWatching().first()).isEmpty()
        assertThat(repo.resumePosition("a")).isEqualTo(0)
        // Watching part of it again does not un-watch it.
        repo.saveProgress("s1", "a", 10_000, 600_000)
        assertThat(repo.lessons("s1").first().first().watched).isTrue()
        assertThat(repo.counts().first()["s1"]).isEqualTo(2 to 1)
    }

    @Test fun progressSurvivesARefreshOfTheLessonListAndUnknownDurationsAreIgnored(): Unit = runBlocking {
        pages[""] = page(listOf(item("a", "One", 0)))
        repo.refresh(series)
        repo.saveProgress("s1", "a", 5_000, 0)
        assertThat(repo.resumePosition("a")).isEqualTo(0)
        repo.saveProgress("s1", "a", 42_000, 600_000)
        repo.refresh(series, force = true)
        assertThat(repo.lessons("s1").first().single().positionMs).isEqualTo(42_000)
    }

    @Test fun continueWatchingListsTheMostRecentFirst(): Unit = runBlocking {
        pages[""] = page(listOf(item("a", "One", 0), item("b", "Two", 1), item("c", "Three", 2)))
        repo.refresh(series)
        repo.saveProgress("s1", "a", 1_000, 100_000)
        now += 1000
        repo.saveProgress("s1", "c", 1_000, 100_000)
        assertThat(repo.continueWatching().first().map { it.videoId }).containsExactly("c", "a").inOrder()
    }

    // ---- surah matching ---------------------------------------------------------------

    @Test fun aLessonIsLinkedToASurahOnlyWhenItsTitleLeavesNoDoubt(): Unit = runBlocking {
        val surahs = quran.surahs()
        val m = VideoSurahMatcher(surahs)
        fun name(n: Int) = surahs[n - 1].nameArabic
        // Certain: "سورة" followed by exactly one surah's name, with or without diacritics or "ال".
        assertThat(m.match("تفسير سورة ${name(2)} - الدرس 5")).isEqualTo(2)
        assertThat(m.match("الشيخ الشعراوي | تفسير سورة ${name(4)}، (آية 1-3)")).isEqualTo(4)
        assertThat(m.match("تفسير سورة ${name(3)} (12)")).isEqualTo(3)
        assertThat(m.match("تفسير سورة ${name(18).removePrefix("ال")}")).isEqualTo(18)
        // Every surah's own name is recognised as itself.
        for (s in surahs) assertThat(m.match("تفسير سورة ${s.nameArabic}")).isEqualTo(s.number)
        // Not certain: no surah named, the name without "سورة", two surahs, or a longer word.
        assertThat(m.match("مقدمة في علم التفسير")).isNull()
        assertThat(m.match("فضل ${name(2)}")).isNull()
        assertThat(m.match("من سورة ${name(2)} إلى سورة ${name(3)}")).isNull()
        assertThat(m.match("تفسير جزء عم")).isNull()
        assertThat(m.match("سورة")).isNull()
        assertThat(m.match("Lesson 12")).isNull()
        // The same surah named twice is still one surah.
        assertThat(m.match("سورة ${name(12)} - تتمة سورة ${name(12)}")).isEqualTo(12)
    }

    @Test fun titlesAreMatchedOnRefreshAndACatalogSurahOverridesThem(): Unit = runBlocking {
        val surahs = quran.surahs()
        pages[""] = page(listOf(item("a", "تفسير سورة ${surahs[1].nameArabic} 1", 0), item("b", "مقدمة", 1)))
        repo.refresh(series)
        assertThat(repo.lessons("s1").first().map { it.surah }).containsExactly(2, null).inOrder()
        val nisa = series.copy(id = "s2", surah = 4)
        repo.refresh(nisa)
        assertThat(repo.lessons("s2").first().map { it.surah }).containsExactly(4, 4).inOrder()
    }

    // ---- catalog and search -----------------------------------------------------------

    @Test fun catalogIsParsedSortedAndTheBundledCopyIsEmptyUntilSourcesAreConfirmed() {
        val parsed = VideoCatalogSource.parse(
            """{"version":1,"series":[
              {"id":"b","title_ar":"ب","title_en":"B","scholar_ar":"ش","scholar_en":"S","playlist_id":"PL2","sort_order":2,"surah":4},
              {"id":"a","title_ar":"ا","title_en":"A","scholar_ar":"ش","scholar_en":"S","playlist_id":"PL1","sort_order":1,"extra":true},
              {"id":"x","title_ar":"x","title_en":"x","scholar_ar":"x","scholar_en":"x","playlist_id":""}]}""",
        )
        assertThat(parsed.map { it.id }).containsExactly("a", "b").inOrder()
        assertThat(parsed[1].surah).isEqualTo(4)
        val bundled = context.assets.open("video/catalog.json").use { it.readBytes().decodeToString() }
        assertThat(VideoCatalogSource.parse(bundled)).isEmpty()
    }

    @Test fun searchWithinASeriesFoldsSpellingAndFindsLessonNumbers(): Unit = runBlocking {
        pages[""] = page(listOf(item("a", "تفسير آية الكرسي", 0), item("b", "الدرس الثاني", 1), item("c", "أحكام الصيام", 2)))
        repo.refresh(series)
        val lessons = repo.lessons("s1").first()
        assertThat(VideoRepository.search(lessons, "ايه الكرسي").map { it.videoId }).containsExactly("a")
        assertThat(VideoRepository.search(lessons, "احكام").map { it.videoId }).containsExactly("c")
        assertThat(VideoRepository.search(lessons, "2").map { it.videoId }).containsExactly("b")
        assertThat(VideoRepository.search(lessons, "  ")).hasSize(3)
        assertThat(VideoRepository.search(lessons, "غير موجود")).isEmpty()
    }
}
