package com.mfouad.almushaf.core.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import javax.inject.Inject

/** Thrown when a downloaded file is not byte-identical to the pinned one. The file is never used. */
class ChecksumMismatchException(what: String) : IOException("checksum mismatch: $what")

object Checksums {
    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

    /**
     * Downloads a gzip file, checks it against [expectedSha256] and only then returns its
     * decompressed text. Fails closed: any mismatch throws and nothing is returned.
     */
    fun fetchVerifiedGzip(client: OkHttpClient, url: String, expectedSha256: String): String {
        val bytes = client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.bytes() ?: throw IOException("empty body")
        }
        if (sha256(bytes) != expectedSha256) throw ChecksumMismatchException(url)
        return GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}

/** Pinned version of the tafsir and translation files: where they are and what each must hash to. */
@Serializable
data class LibraryPins(
    val version: String,
    val baseUrl: String,
    /** Work id -> SHA-256 of each surah's file, index = surah - 1. */
    val works: Map<String, List<String>>,
) {
    fun url(workId: String, surah: Int): String = "$baseUrl/$workId/${"%03d".format(java.util.Locale.ROOT, surah)}.json.gz"
    fun sha256(workId: String, surah: Int): String? = works[workId]?.getOrNull(surah - 1)
}

fun interface LibraryPinSource {
    suspend fun load(): LibraryPins
}

class AssetLibraryPinSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : LibraryPinSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): LibraryPins =
        json.decodeFromString(context.assets.open("library/catalog.json").bufferedReader().use { it.readText() })
}
