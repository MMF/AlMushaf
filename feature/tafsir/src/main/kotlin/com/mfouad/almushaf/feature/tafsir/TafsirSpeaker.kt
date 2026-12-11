package com.mfouad.almushaf.feature.tafsir

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Reads a tafsir aloud with the phone's own text-to-speech. Every engine on the phone is
 * started (a Samsung phone has Samsung's and Google's) and the Arabic voice is taken from
 * Google's when it is there: the phone's default is often a woman's voice, and the owner chose
 * Google's third voice by ear ([readingVoice]).
 *
 * Long commentary is cut at sentence ends into pieces the engine accepts, queued one after
 * another. One speaker per tafsir window; [release] when it closes.
 */
class TafsirSpeaker(context: Context) {
    enum class Status { IDLE, PREPARING, SPEAKING, NO_VOICE }

    /** An Arabic voice of one engine. [id] is what is stored: "engine package|voice name". */
    data class VoiceOption(val id: String, val engine: String, val engineLabel: String, val name: String, val network: Boolean)

    private val _status = MutableStateFlow(Status.IDLE)
    val status: StateFlow<Status> = _status.asStateFlow()

    private val _voices = MutableStateFlow<List<VoiceOption>>(emptyList())
    /** Every Arabic voice found, engine by engine; filled in as the engines start. */
    val voices: StateFlow<List<VoiceOption>> = _voices.asStateFlow()

    private val appContext = context.applicationContext

    /** Engine package -> its label, as the phone lists them. */
    private val engineLabels: Map<String, String> = run {
        val pm = appContext.packageManager
        pm.queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
            .associate { it.serviceInfo.packageName to it.loadLabel(pm).toString() }
    }
    private val engines = LinkedHashMap<String, TextToSpeech>()
    private val voiceObjects = HashMap<String, Voice>()
    private var started = 0

    /** Asked for before the engines had started: spoken as soon as they have. */
    private var pending: (() -> Unit)? = null
    /** Id of the last piece of the current reading; its end is the end of the reading. */
    @Volatile private var lastPiece = ""
    private var reading = 0

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) {
            _status.value = Status.SPEAKING
        }

        override fun onDone(utteranceId: String) {
            if (utteranceId == lastPiece) _status.value = Status.IDLE
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) {
            _status.value = Status.IDLE
        }

        override fun onStop(utteranceId: String, interrupted: Boolean) {
            if (utteranceId == lastPiece) _status.value = Status.IDLE
        }
    }

    private val allStarted get() = started >= engines.size

    init {
        val packages = engineLabels.keys.ifEmpty { setOf("") }
        for (pkg in packages) {
            lateinit var tts: TextToSpeech
            tts = TextToSpeech(appContext, { result -> onStarted(pkg, tts, result) }, pkg.ifEmpty { null })
            tts.setOnUtteranceProgressListener(listener)
            engines[pkg] = tts
        }
    }

    private fun onStarted(pkg: String, tts: TextToSpeech, result: Int) {
        started++
        if (result == TextToSpeech.SUCCESS) {
            val arabic = runCatching { tts.voices.orEmpty() }.getOrDefault(emptySet())
                .filter { it.locale.language == "ar" && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
                .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))
            val options = arabic.map { v ->
                val id = "$pkg|${v.name}"
                voiceObjects[id] = v
                VoiceOption(id, pkg, engineLabels[pkg] ?: pkg, v.name, v.isNetworkConnectionRequired)
            }
            _voices.value = (_voices.value + options).sortedBy { if (it.engine == GOOGLE) 0 else 1 }
        }
        if (allStarted) pending?.let { pending = null; it() }
    }

    /**
     * The voice that reads: Google's third Arabic voice that works without a connection, in
     * the order of [onStarted] (voices by name), the one the owner chose by ear. Where Google
     * has fewer, its first; without Google, the first Arabic voice of any engine.
     */
    fun readingVoice(): VoiceOption? {
        val all = _voices.value
        val google = all.filter { it.engine == GOOGLE && !it.network }
        return google.getOrNull(GOOGLE_VOICE_INDEX) ?: google.firstOrNull() ?: all.firstOrNull()
    }

    /** Reads [text] from the start, replacing anything being read. [language] is "ar" or "en". */
    fun speak(text: String, language: String) {
        if (text.isBlank()) return
        if (!allStarted) {
            pending = { speak(text, language) }
            _status.value = Status.PREPARING
            return
        }
        val tts: TextToSpeech
        if (language == "ar") {
            val option = readingVoice() ?: run { _status.value = Status.NO_VOICE; return }
            tts = engines[option.engine] ?: return
            tts.voice = voiceObjects[option.id]
            tts.setSpeechRate(0.95f)
        } else {
            tts = engines.values.first()
            val support = tts.setLanguage(Locale.ENGLISH)
            if (support == TextToSpeech.LANG_MISSING_DATA || support == TextToSpeech.LANG_NOT_SUPPORTED) {
                _status.value = Status.NO_VOICE
                return
            }
            tts.setSpeechRate(1f)
        }
        stopAll()
        reading++
        val pieces = pieces(text, maxOf(500, TextToSpeech.getMaxSpeechInputLength() - 200))
        lastPiece = "r$reading-${pieces.lastIndex}"
        _status.value = Status.PREPARING
        pieces.forEachIndexed { i, piece ->
            tts.speak(piece, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "r$reading-$i")
        }
    }

    fun stop() {
        pending = null
        stopAll()
        _status.value = Status.IDLE
    }

    private fun stopAll() {
        engines.values.forEach { runCatching { it.stop() } }
    }

    /** Back to idle after the "no voice" message has been shown. */
    fun acknowledge() {
        if (_status.value == Status.NO_VOICE) _status.value = Status.IDLE
    }

    /** Opens the system's screen for adding text-to-speech voices. */
    fun installVoices(context: Context) {
        runCatching {
            context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun release() {
        pending = null
        engines.values.forEach {
            runCatching { it.stop() }
            it.shutdown()
        }
    }

    internal companion object {
        const val GOOGLE = "com.google.android.tts"

        /** "Voice 3" of Google's offline Arabic voices, counted from 0. */
        const val GOOGLE_VOICE_INDEX = 2

        /**
         * [text] cut into pieces of at most [max] characters, at the end of a sentence where
         * one falls within the piece, else at a space.
         */
        fun pieces(text: String, max: Int): List<String> {
            val out = ArrayList<String>()
            var rest = text.trim()
            while (rest.length > max) {
                val window = rest.substring(0, max)
                val cut = listOf('.', '؟', '?', '!', '؛', '\n').maxOf { window.lastIndexOf(it) }
                    .takeIf { it > max / 3 }
                    ?: window.lastIndexOf(' ').takeIf { it > 0 }
                    ?: (max - 1)
                out += rest.substring(0, cut + 1).trim()
                rest = rest.substring(cut + 1).trim()
            }
            if (rest.isNotEmpty()) out += rest
            return out
        }
    }
}
