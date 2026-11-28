package com.mfouad.almushaf.core.audio.cast

import android.content.Context
import androidx.media3.cast.CastPlayer
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.SessionProvider
import com.mfouad.almushaf.core.audio.AudioPinSource
import com.mfouad.almushaf.core.audio.BuildConfig
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.data.AppScope
import com.mfouad.almushaf.core.data.FontCatalogSource
import com.mfouad.almushaf.core.data.LibraryRepository
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.TextResult
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.MushafId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/** Configuration the Cast SDK reads at start-up. The receiver id comes from the build configuration. */
class CastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions = CastOptions.Builder()
        // Without a configured id casting is switched off in the app; the SDK still needs a valid value here.
        .setReceiverApplicationId(BuildConfig.CAST_APP_ID.ifBlank { CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID })
        .build()

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider>? = null
}

enum class TvMode { AYAH, PAGE }

data class CastUiState(
    /** Casting is built into this app (a receiver id is configured and Google Play services are present). */
    val available: Boolean = false,
    /** A custom receiver is configured, so the TV can show the ayah or the page. With Google's default receiver it shows the surah and reciter only. */
    val customDisplay: Boolean = false,
    val connected: Boolean = false,
    val deviceName: String? = null,
    val mode: TvMode = TvMode.AYAH,
    val showTranslation: Boolean = false,
)

/**
 * What the TV shows, as plain values. Turned into the JSON the receiver understands by
 * [CastMessages]; kept separate so the protocol can be tested without a Cast device.
 */
object CastMessages {
    const val NAMESPACE = "urn:x-cast:com.almushaf.app"

    /** Tells the receiver the checksum a recitation file must have before it may be played. */
    fun pins(files: List<Triple<String, String, Long>>): JsonObject = buildJsonObject {
        put("type", "pins")
        put("files", buildJsonArray {
            files.forEach { (url, sha256, size) ->
                add(buildJsonObject {
                    put("url", url)
                    put("sha256", sha256)
                    put("size", size)
                })
            }
        })
    }

    fun ayah(
        surahName: String, surah: Int, ayah: Int, words: List<String>, marker: String, word: Int,
        reciter: String?, progress: Float, playing: Boolean, translation: String?,
    ): JsonObject = buildJsonObject {
        put("type", "ayah")
        put("surahName", surahName)
        put("surah", surah)
        put("ayah", ayah)
        put("words", JsonArray(words.map(::JsonPrimitive)))
        put("marker", marker)
        put("word", word)
        put("reciter", reciter)
        put("progress", progress.coerceIn(0f, 1f))
        put("playing", playing)
        put("translation", translation)
    }

    /** A whole mushaf page: its lines of glyphs and the font that draws them. */
    fun page(
        page: Int, fontUrl: String, fontSha256: String, surahName: String, juz: Int, basmala: String,
        lines: List<Triple<Int, Int, List<Triple<String, Int, Int>>>>,
    ): JsonObject = buildJsonObject {
        put("type", "page")
        put("page", page)
        put("fontUrl", fontUrl)
        put("fontSha256", fontSha256)
        put("surahName", surahName)
        put("juz", juz)
        // The basmala's text, from the Quran database; the receiver never holds Quran text of its own.
        put("basmala", basmala)
        put("lines", buildJsonArray {
            lines.forEach { (kind, surah, words) ->
                add(buildJsonObject {
                    put("kind", kind) // 0 text, 1 surah header, 2 basmala
                    put("surah", surah)
                    put("words", buildJsonArray {
                        words.forEach { (glyph, ayahId, position) ->
                            add(buildJsonArray {
                                add(JsonPrimitive(glyph))
                                add(JsonPrimitive(ayahId))
                                add(JsonPrimitive(position))
                            })
                        }
                    })
                })
            }
        })
    }

    /** Which ayah and word of the page on screen are being recited. */
    fun highlight(ayahId: Int, word: Int, progress: Float, playing: Boolean, reciter: String?): JsonObject = buildJsonObject {
        put("type", "highlight")
        put("ayahId", ayahId)
        put("word", word)
        put("progress", progress.coerceIn(0f, 1f))
        put("playing", playing)
        put("reciter", reciter)
    }

    fun mode(mode: TvMode): JsonObject = buildJsonObject {
        put("type", "mode")
        put("mode", mode.name.lowercase())
    }
}

/**
 * Bridges the app to a TV through Google Cast. While a session is connected the recitation
 * plays on the TV (the engine drives a Cast player, so the phone's controls, notification and
 * lock screen keep working) and the TV is told what to show: the ayah being recited, or the
 * mushaf page, with the highlight following the audio. Reading without audio casts the page.
 */
@Singleton
class CastController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val engine: PlaybackEngine,
    private val quran: QuranRepository,
    private val mushaf: MushafRepository,
    private val library: LibraryRepository,
    private val fonts: FontCatalogSource,
    private val pins: AudioPinSource,
    private val preferences: UserPreferencesStore,
    @AppScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(CastUiState())
    val state: StateFlow<CastUiState> = _state.asStateFlow()

    private val customReceiver = BuildConfig.CAST_APP_ID.isNotBlank()
    private var castContext: CastContext? = null
    private var session: CastSession? = null
    private var castPlayer: CastPlayer? = null
    private var sentPage = 0
    private var sentAyah: AyahKey? = null
    private var readerPage = 0

    /** Call once from the activity. Does nothing when no receiver id is configured. */
    fun start() {
        // Without a configured receiver id Google's Default Media Receiver is used: no
        // registration or fee, audio and standard now-playing on the TV, no mushaf display.
        if (castContext != null) return
        val cc = try {
            CastContext.getSharedInstance(context)
        } catch (_: RuntimeException) {
            return // Google Play services missing or out of date: casting stays unavailable
        }
        castContext = cc
        _state.update { it.copy(available = true, customDisplay = customReceiver) }
        cc.sessionManager.addSessionManagerListener(listener, CastSession::class.java)
        engine.onBeforeRemoteLoad = { reciter, surahs ->
            scope.launch {
                val all = pins.load()
                send(CastMessages.pins(surahs.mapNotNull { s -> all.audio(reciter.id, s)?.let { Triple(reciter.url(s), it.sha256, it.size) } }))
            }
        }
        scope.launch(Dispatchers.Main) { engine.state.collect { onPlayback(it) } }
        cc.sessionManager.currentCastSession?.let { connected(it) }
    }

    private val listener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarted(s: CastSession, sessionId: String) = connected(s)
        override fun onSessionResumed(s: CastSession, wasSuspended: Boolean) = connected(s)
        override fun onSessionEnded(s: CastSession, error: Int) = disconnected()
        override fun onSessionSuspended(s: CastSession, reason: Int) = disconnected()
        override fun onSessionStarting(s: CastSession) = Unit
        override fun onSessionStartFailed(s: CastSession, error: Int) = disconnected()
        override fun onSessionEnding(s: CastSession) = Unit
        override fun onSessionResuming(s: CastSession, sessionId: String) = Unit
        override fun onSessionResumeFailed(s: CastSession, error: Int) = disconnected()
    }

    private fun connected(s: CastSession) {
        session = s
        sentPage = 0
        sentAyah = null
        val cc = castContext ?: return
        val player = castPlayer ?: CastPlayer(cc).also { castPlayer = it }
        engine.attachRemote(player)
        _state.update { it.copy(connected = true, deviceName = s.castDevice?.friendlyName) }
        send(CastMessages.mode(_state.value.mode))
        scope.launch { refresh(engine.state.value, force = true) }
    }

    private fun disconnected() {
        if (session == null) return
        session = null
        // Recitation carries on from the same ayah on the phone.
        engine.attachRemote(null)
        _state.update { it.copy(connected = false, deviceName = null) }
    }

    fun setMode(mode: TvMode) {
        _state.update { it.copy(mode = mode) }
        send(CastMessages.mode(mode))
        scope.launch { refresh(engine.state.value, force = true) }
    }

    fun setShowTranslation(show: Boolean) {
        _state.update { it.copy(showTranslation = show) }
        scope.launch { refresh(engine.state.value, force = true) }
    }

    /** The reader is showing this page: when nothing is being recited, the TV shows it too. */
    fun onReaderPage(page: Int) {
        readerPage = page
        if (session != null && !engine.state.value.active) scope.launch { sendPage(page, force = false) }
    }

    fun endSession() {
        castContext?.sessionManager?.endCurrentSession(true)
    }

    private fun onPlayback(s: PlaybackState) {
        if (session == null) return
        scope.launch { refresh(s, force = false) }
    }

    private suspend fun refresh(s: PlaybackState, force: Boolean) {
        if (session == null) return
        val key = s.ayahKey
        val progress = if (s.durationMs > 0) s.positionMs.toFloat() / s.durationMs else 0f
        val reciter = s.reciter?.nameAr
        if (key == null) {
            if (readerPage > 0) sendPage(readerPage, force)
            return
        }
        val ayahId = quran.ayahId(key) ?: return
        if (_state.value.mode == TvMode.PAGE) {
            val mushafId = preferences.preferences.first().mushaf
            sendPage(mushaf.pageOfAyah(mushafId, ayahId), force)
            send(CastMessages.highlight(ayahId, s.word, progress, s.playing, reciter))
        } else {
            if (force || key != sentAyah) {
                sentAyah = key
                sentPage = 0
            }
            val surah = quran.surah(key.surah)
            val ayah = quran.ayahById(ayahId)
            val translation = if (_state.value.showTranslation) {
                (library.text(preferences.preferences.first().translationId, key) as? TextResult.Found)?.text
            } else {
                null
            }
            send(
                CastMessages.ayah(
                    surahName = surah?.nameArabic.orEmpty(), surah = key.surah, ayah = key.ayah,
                    words = quran.words(ayahId),
                    marker = ayah?.text?.let { com.mfouad.almushaf.core.model.QuranText.displayWords(it).lastOrNull() }.orEmpty(),
                    word = s.word, reciter = reciter, progress = progress, playing = s.playing, translation = translation,
                ),
            )
        }
    }

    private suspend fun sendPage(page: Int, force: Boolean) {
        if (!force && page == sentPage) return
        val mushafId: MushafId = preferences.preferences.first().mushaf
        val layout = mushaf.page(mushafId, page) ?: return
        val catalog = withContext(Dispatchers.IO) { fonts.load(mushafId) }
        val entry = catalog.pages.firstOrNull { it.page == page } ?: return
        sentPage = page
        sentAyah = null
        send(
            CastMessages.page(
                page = page,
                fontUrl = catalog.url(page),
                fontSha256 = entry.sha256,
                surahName = quran.surah(layout.surah)?.nameArabic.orEmpty(),
                juz = layout.juz,
                basmala = quran.words(1).joinToString(" "),
                lines = layout.lines.map { line ->
                    Triple(
                        when (line.type) {
                            LineType.AYAH -> 0
                            LineType.SURAH_HEADER -> 1
                            LineType.BASMALA -> 2
                        },
                        line.surah,
                        line.words.map { Triple(it.glyph, it.ayahId, it.position) },
                    )
                },
            ),
        )
    }

    private fun send(message: JsonObject) {
        // The default receiver does not know this app's messages.
        if (!customReceiver) return
        val s = session ?: return
        try {
            s.sendMessage(CastMessages.NAMESPACE, message.toString())
        } catch (_: RuntimeException) {
            // The session went away between the check and the send.
        }
    }
}
