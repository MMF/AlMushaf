package com.mfouad.almushaf.core.data.video

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.mfouad.almushaf.core.data.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Why a lesson list could not be fetched. */
sealed class VideoFetchException(message: String) : IOException(message) {
    /** No API key was given to this build. */
    class NotConfigured : VideoFetchException("no YouTube API key in this build")
    /** The day's quota of the API key is used up. */
    class QuotaExceeded : VideoFetchException("YouTube API quota exceeded")
    /** The key was refused (wrong restriction, API not enabled). */
    class KeyRefused(detail: String) : VideoFetchException("YouTube API key refused: $detail")
    class PlaylistNotFound : VideoFetchException("playlist not found")
    class Http(code: Int) : VideoFetchException("HTTP $code")
}

/** A playable entry of a playlist. */
data class PlaylistVideo(val videoId: String, val position: Int, val title: String, val thumbnail: String?)

/** Where the API lives and who is calling; replaced in tests. */
data class YouTubeConfig(
    val baseUrl: HttpUrl,
    val apiKey: String,
    /** Sent so a key restricted to this app is accepted. */
    val packageName: String,
    val certSha1: String?,
)

/**
 * Reads playlists through the official YouTube Data API v3. Only metadata is read: titles,
 * ids and thumbnails. Videos themselves are played by YouTube's own embedded player.
 */
@Singleton
class YouTubeApi @Inject constructor(private val client: OkHttpClient, private val config: YouTubeConfig) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Every playable video of a playlist, in order, following the API's pages to the end. */
    fun playlist(playlistId: String): List<PlaylistVideo> {
        if (config.apiKey.isBlank()) throw VideoFetchException.NotConfigured()
        val out = ArrayList<PlaylistVideo>()
        var pageToken: String? = null
        var pages = 0
        do {
            val url = config.baseUrl.newBuilder()
                .addPathSegments("playlistItems")
                .addQueryParameter("part", "snippet,status")
                .addQueryParameter("maxResults", "50")
                .addQueryParameter("playlistId", playlistId)
                .addQueryParameter("key", config.apiKey)
                .apply { pageToken?.let { addQueryParameter("pageToken", it) } }
                .build()
            val request = Request.Builder().url(url)
                .header("X-Android-Package", config.packageName)
                .apply { config.certSha1?.let { header("X-Android-Cert", it) } }
                .build()
            val page = client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw errorFor(response.code, body)
                json.decodeFromString<Page>(body)
            }
            for (item in page.items) {
                val snippet = item.snippet ?: continue
                val videoId = snippet.resourceId?.videoId ?: continue
                if (!isPlayable(item)) continue
                val t = snippet.thumbnails
                out += PlaylistVideo(
                    videoId = videoId,
                    position = snippet.position ?: out.size,
                    title = snippet.title.trim(),
                    thumbnail = (t?.medium ?: t?.high ?: t?.default)?.url,
                )
            }
            pageToken = page.nextPageToken
            pages++
        } while (pageToken != null && pages < MAX_PAGES)
        return out
    }

    /** Private and deleted videos stay listed in a playlist but cannot be played. */
    private fun isPlayable(item: Item): Boolean {
        val status = item.status?.privacyStatus
        if (status == "private" || status == "privacyStatusUnspecified") return false
        val title = item.snippet?.title.orEmpty()
        // The API gives removed entries these fixed titles and no thumbnails.
        if (item.snippet?.thumbnails == null || item.snippet.thumbnails.isEmpty) return false
        return title != "Private video" && title != "Deleted video"
    }

    private fun errorFor(code: Int, body: String): VideoFetchException {
        val reason = runCatching { json.decodeFromString<ErrorBody>(body).error?.errors?.firstOrNull()?.reason }.getOrNull().orEmpty()
        return when {
            reason == "quotaExceeded" || reason == "dailyLimitExceeded" || reason == "rateLimitExceeded" -> VideoFetchException.QuotaExceeded()
            code == 404 || reason == "playlistNotFound" -> VideoFetchException.PlaylistNotFound()
            code == 400 || code == 403 -> VideoFetchException.KeyRefused(reason.ifBlank { "HTTP $code" })
            else -> VideoFetchException.Http(code)
        }
    }

    @Serializable private class Page(val nextPageToken: String? = null, val items: List<Item> = emptyList())
    @Serializable private class Item(val snippet: Snippet? = null, val status: Status? = null)
    @Serializable private class Snippet(val title: String = "", val position: Int? = null, val resourceId: ResourceId? = null, val thumbnails: Thumbnails? = null)
    @Serializable private class ResourceId(val videoId: String? = null)
    @Serializable private class Status(val privacyStatus: String? = null)
    @Serializable private class Thumbnails(val default: Thumbnail? = null, val medium: Thumbnail? = null, val high: Thumbnail? = null) {
        val isEmpty: Boolean get() = default == null && medium == null && high == null
    }
    @Serializable private class Thumbnail(val url: String? = null)
    @Serializable private class ErrorBody(val error: ErrorDetail? = null)
    @Serializable private class ErrorDetail(val errors: List<ErrorItem> = emptyList())
    @Serializable private class ErrorItem(val reason: String? = null)

    companion object {
        /** 50 per page: far more than any series, and a stop for a response that loops. */
        const val MAX_PAGES = 100

        /** The real API, with the key given at build time and this app's signing certificate. */
        fun defaultConfig(@ApplicationContext context: Context) = YouTubeConfig(
            baseUrl = "https://www.googleapis.com/youtube/v3/".toHttpUrl(),
            apiKey = BuildConfig.YOUTUBE_API_KEY,
            packageName = context.packageName,
            certSha1 = signingSha1(context),
        )

        @Suppress("DEPRECATION")
        private fun signingSha1(context: Context): String? = runCatching {
            val pm = context.packageManager
            val bytes = if (Build.VERSION.SDK_INT >= 28) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo ?: return null
                (if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory).firstOrNull()?.toByteArray()
            } else {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures?.firstOrNull()?.toByteArray()
            } ?: return null
            MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02X".format(it) }
        }.getOrNull()
    }
}
