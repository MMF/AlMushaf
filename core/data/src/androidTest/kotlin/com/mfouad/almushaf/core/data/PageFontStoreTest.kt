package com.mfouad.almushaf.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.model.FontSource
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class PageFontStoreTest {
    private val server = MockWebServer()
    private val mushaf = MushafId("test_mushaf")
    private val good = ByteArray(4096) { (it % 251).toByte() }
    private lateinit var store: PageFontStore

    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Before fun setUp() {
        server.start()
        File(TestDatabases.context.filesDir, "mushaf/${mushaf.value}").deleteRecursively()
        val catalog = FontCatalog(
            mushaf = mushaf.value, version = 1,
            baseUrl = server.url("/fonts").toString().trimEnd('/'), filePattern = "p{page}.ttf",
            totalSize = good.size * 3L, lineWidthEm = 15.7f, bundledPages = listOf(1),
            pages = (1..3).map { FontCatalog.Entry(it, good.size.toLong(), sha(good)) },
        )
        store = PageFontStore(TestDatabases.context, OkHttpClient(), { catalog }, Dispatchers.IO)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun bundledPageNeedsNoNetwork() = runTest {
        assertThat(store.local(mushaf, 1)).isInstanceOf(FontSource.Asset::class.java)
        assertThat(server.requestCount).isEqualTo(0)
    }

    @Test fun downloadsVerifiesAndCachesAFont() = runTest {
        server.enqueue(MockResponse().setBody(Buffer().write(good)))
        assertThat(store.local(mushaf, 2)).isNull()
        val source = store.ensure(mushaf, 2) as FontSource.Local
        assertThat(source.file.readBytes()).isEqualTo(good)
        assertThat(server.takeRequest().path).isEqualTo("/fonts/p2.ttf")
        // Second request is served from disk.
        assertThat(store.ensure(mushaf, 2)).isEqualTo(source)
        assertThat(server.requestCount).isEqualTo(1)
        store.refreshState(mushaf)
        assertThat(store.state(mushaf).value.availablePages).isEqualTo(2)
        assertThat(store.missingPages(mushaf)).containsExactly(3)
    }

    @Test fun rejectsAFontWhoseChecksumDoesNotMatch() = runTest {
        val tampered = good.copyOf().also { it[100] = 0x7f }
        server.enqueue(MockResponse().setBody(Buffer().write(tampered)))
        assertThat(store.ensure(mushaf, 3)).isNull()
        assertThat(store.local(mushaf, 3)).isNull()
        val dir = File(TestDatabases.context.filesDir, "mushaf/${mushaf.value}/fonts")
        assertThat(dir.listFiles().orEmpty().toList()).isEmpty()
    }

    @Test fun serverErrorLeavesNothingBehind() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        assertThat(store.ensure(mushaf, 2)).isNull()
        assertThat(store.local(mushaf, 2)).isNull()
    }

    @Test fun realCatalogueListsEveryPage() = runTest {
        val real = AssetFontCatalogSource(TestDatabases.context).load(MushafId.HAFS_MADINAH_1422)
        assertThat(real.pages.map { it.page }).isEqualTo((1..604).toList())
        assertThat(real.pages.all { it.sha256.length == 64 && it.size > 0 }).isTrue()
        assertThat(real.baseUrl).startsWith("https://")
    }
}
