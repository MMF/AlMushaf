package com.mfouad.almushaf.core.data

import android.content.Context
import com.mfouad.almushaf.core.model.FontSource
import com.mfouad.almushaf.core.model.MushafId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class FontCatalog(
    val mushaf: String,
    val version: Int,
    val baseUrl: String,
    val filePattern: String,
    val totalSize: Long,
    val lineWidthEm: Float,
    val bundledPages: List<Int>,
    val pages: List<Entry>,
) {
    @Serializable
    data class Entry(val page: Int, val size: Long, val sha256: String)

    fun url(page: Int): String = "$baseUrl/${filePattern.replace("{page}", page.toString())}"
}

data class FontDownloadState(
    /** Pages whose font is on the device (bundled or downloaded). */
    val availablePages: Int,
    val totalPages: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
) {
    val complete: Boolean get() = totalPages > 0 && availablePages >= totalPages
    val fraction: Float get() = if (totalPages == 0) 0f else availablePages.toFloat() / totalPages
}

/**
 * Per-page mushaf fonts: a few ship in the APK, the rest are downloaded on demand and verified
 * against the SHA-256 recorded by the content pipeline before they are ever used.
 */
/** Supplies the font catalogue of a mushaf. The app reads the one the content pipeline bundled. */
fun interface FontCatalogSource {
    suspend fun load(mushaf: MushafId): FontCatalog
}

class AssetFontCatalogSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : FontCatalogSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(mushaf: MushafId): FontCatalog {
        val text = context.assets.open("mushaf/${mushaf.value}/fonts.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(text)
    }
}

@Singleton
class PageFontStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
    private val catalogSource: FontCatalogSource,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val catalogs = HashMap<MushafId, FontCatalog>()
    private val inFlight = HashMap<String, CompletableDeferred<FontSource?>>()
    private val states = HashMap<MushafId, MutableStateFlow<FontDownloadState>>()

    suspend fun catalog(mushaf: MushafId): FontCatalog = synchronized(catalogs) { catalogs[mushaf] }
        ?: withContext(io) {
            catalogSource.load(mushaf).also { synchronized(catalogs) { catalogs[mushaf] = it } }
        }

    private fun dir(mushaf: MushafId) = File(context.filesDir, "mushaf/${mushaf.value}/fonts").apply { mkdirs() }

    private fun file(mushaf: MushafId, page: Int) = File(dir(mushaf), "p$page.ttf")

    /** The font if it is already on the device; never touches the network. */
    suspend fun local(mushaf: MushafId, page: Int): FontSource? {
        val catalog = catalog(mushaf)
        if (page in catalog.bundledPages) return FontSource.Asset("mushaf/${mushaf.value}/p$page.ttf")
        val f = file(mushaf, page)
        return if (f.isFile) FontSource.Local(f) else null
    }

    /** Returns the font, downloading and verifying it first when needed. Null when offline. */
    suspend fun ensure(mushaf: MushafId, page: Int): FontSource? {
        local(mushaf, page)?.let { return it }
        val key = "${mushaf.value}/$page"
        val (deferred, owner) = synchronized(inFlight) {
            inFlight[key]?.let { it to false } ?: (CompletableDeferred<FontSource?>().also { inFlight[key] = it } to true)
        }
        if (!owner) return deferred.await()
        val result = try {
            withContext(io) { download(mushaf, page) }
        } catch (_: IOException) {
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Others may be waiting on this download: they must not wait for ever.
            deferred.complete(null)
            throw e
        } finally {
            synchronized(inFlight) { inFlight.remove(key) }
        }
        deferred.complete(result)
        if (result != null) refreshState(mushaf)
        return result
    }

    private suspend fun download(mushaf: MushafId, page: Int): FontSource? {
        val catalog = catalog(mushaf)
        val entry = catalog.pages.firstOrNull { it.page == page } ?: return null
        val target = file(mushaf, page)
        val tmp = File(target.parentFile, "${target.name}.part")
        val digest = MessageDigest.getInstance("SHA-256")
        client.newCall(Request.Builder().url(catalog.url(page)).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("empty body")
            tmp.outputStream().use { out ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        digest.update(buffer, 0, n)
                        out.write(buffer, 0, n)
                    }
                }
            }
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        if (hex != entry.sha256) {
            // Never render Quran text with a font that is not byte-identical to the verified one.
            tmp.delete()
            throw IOException("checksum mismatch for page $page")
        }
        if (!tmp.renameTo(target)) {
            tmp.delete()
            throw IOException("cannot store font for page $page")
        }
        return FontSource.Local(target)
    }

    fun state(mushaf: MushafId): StateFlow<FontDownloadState> = synchronized(states) {
        states.getOrPut(mushaf) { MutableStateFlow(FontDownloadState(0, 0, 0, 0)) }
    }.asStateFlow()

    suspend fun refreshState(mushaf: MushafId) {
        val catalog = catalog(mushaf)
        val computed = withContext(io) {
            val present = dir(mushaf).list { _, name -> name.endsWith(".ttf") }?.toSet().orEmpty()
            var pages = 0
            var bytes = 0L
            for (e in catalog.pages) {
                val bundled = e.page in catalog.bundledPages
                if (bundled || "p${e.page}.ttf" in present) {
                    pages++
                    if (!bundled) bytes += e.size
                }
            }
            FontDownloadState(pages, catalog.pages.size, bytes, catalog.totalSize)
        }
        synchronized(states) { states.getOrPut(mushaf) { MutableStateFlow(computed) } }.update { computed }
    }

    /** Pages that still need downloading, nearest to [around] first. */
    suspend fun missingPages(mushaf: MushafId, around: Int = 1): List<Int> {
        val catalog = catalog(mushaf)
        return withContext(io) {
            val present = dir(mushaf).list()?.toSet().orEmpty()
            catalog.pages.map { it.page }
                .filter { it !in catalog.bundledPages && "p$it.ttf" !in present }
                .sortedBy { kotlin.math.abs(it - around) }
        }
    }

    suspend fun deleteDownloaded(mushaf: MushafId) {
        withContext(io) { dir(mushaf).listFiles()?.forEach { it.delete() } }
        refreshState(mushaf)
    }
}
