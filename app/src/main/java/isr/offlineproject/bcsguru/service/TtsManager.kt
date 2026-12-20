package isr.offlineproject.bcsguru.service

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Text-to-speech for BCS Guru.
 *
 * Two modes are available:
 *  1. **Device default** (voice = "en") — uses the phone's built-in TTS engine
 *     (Google, Samsung, etc.) for any language.
 *  2. **External sherpa-onnx APK** (voice = "bn") — when the user installs the
 *     sherpa-onnx Bengali engine APK, Bengali text is spoken through it via the
 *     framework [TextToSpeech] API. Falls back to the device default if absent.
 */
object TtsManager {
    const val SHERPA_ENGINE_PACKAGE = "com.k2fsa.sherpa.onnx.tts.engine"
    const val MODEL_APK_URL =
        "https://huggingface.co/csukuangfj2/sherpa-onnx-apk/resolve/main/tts-engine-new/1.13.4/" +
            "sherpa-onnx-1.13.4-arm64-v8a-ben-tts-engine-vits-coqui-bn-custom_female.apk"

    enum class SpeakResult { SPEAKING, INITIALIZING, NO_ENGINE }

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    // Active TTS preferences (synced from Settings by the ViewModel).
    //   voice = "bn" — Bengali: prefers the external sherpa engine APK,
    //                   falls back to the device's default voice.
    //   voice = "en" — English / device default: uses the device's default engine.
    @Volatile var voice: String = "bn"
    @Volatile var speechRate: Float = 1f
    @Volatile var pitch: Float = 1f

    /** Kept for Settings screen compatibility — always false now. */
    @Volatile var useInAppEngine: Boolean = false

    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var initialized = false
    @Volatile private var usingSherpaEngine = false
    @Volatile private var retriedDefault = false
    @Volatile private var initGeneration = 0L

    private val utteranceCallbacks = ConcurrentHashMap<String, () -> Unit>()

    @Volatile private var pendingText: String? = null
    @Volatile private var pendingCallback: (() -> Unit)? = null
    @Volatile private var pendingVoice: String? = null

    @Volatile private var chunkGeneration = 0L
    @Volatile private var chunkList: List<String> = emptyList()
    @Volatile private var chunkIndex = 0
    @Volatile private var chunkVoice: String? = null
    @Volatile private var chunkCallback: (() -> Unit)? = null

    /**
     * True when the sherpa-onnx Bengali engine APK is installed on the device.
     */
    fun isSherpaEngineInstalled(context: Context): Boolean {
        try {
            context.packageManager.getPackageInfo(SHERPA_ENGINE_PACKAGE, 0)
            return true
        } catch (_: Exception) {
            // Fall through to the engine-list check below.
        }
        return try {
            val intent = android.content.Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
            context.packageManager.queryIntentServices(intent, 0)
                .any { it.serviceInfo?.packageName == SHERPA_ENGINE_PACKAGE }
        } catch (_: Exception) {
            false
        }
    }

    fun isSpeaking(): Boolean = tts?.isSpeaking == true

    fun stop() {
        chunkGeneration++
        chunkList = emptyList()
        chunkVoice = null
        chunkCallback = null
        tts?.stop()
        val cbs = utteranceCallbacks.values.toList()
        utteranceCallbacks.clear()
        cbs.forEach { cb -> mainHandler.post { cb.invoke() } }
    }

    fun speakChunked(
        context: Context,
        text: String,
        language: String? = null,
        onDone: (() -> Unit)? = null
    ): SpeakResult {
        if (text.isBlank()) return SpeakResult.NO_ENGINE
        chunkGeneration++
        chunkList = emptyList()
        chunkVoice = null
        chunkCallback = null
        val chunks = chunkTextForTts(text)
        if (chunks.size <= 1) return speak(context, text, language, onDone)
        val gen = ++chunkGeneration
        chunkList = chunks
        chunkIndex = 0
        chunkVoice = language
        chunkCallback = onDone
        return speakNextChunk(context.applicationContext, gen)
    }

    /**
     * Read [text] aloud with the best available engine. [onDone] runs on the
     * main thread when the utterance finishes or fails.
     */
    fun speak(
        context: Context,
        text: String,
        language: String? = null,
        onDone: (() -> Unit)? = null
    ): SpeakResult {
        if (text.isBlank()) return SpeakResult.NO_ENGINE
        val engine = tts
        val effVoice = language ?: voice

        // Bengali: prefer the external sherpa engine APK if installed.
        // English / device default: always use the device's engine.
        val sherpaInstalled = isSherpaEngineInstalled(context)
        if (!sherpaInstalled) retriedDefault = false
        val wantSherpa = effVoice == "bn" && sherpaInstalled && !retriedDefault

        if (engine != null && initialized && usingSherpaEngine == wantSherpa) {
            return startSpeaking(engine, text, onDone, effVoice)
        }
        // Engine absent, still initializing, or the wrong family — (re)init.
        pendingText = text
        pendingCallback = onDone
        pendingVoice = effVoice
        init(context.applicationContext, effVoice)
        return SpeakResult.INITIALIZING
    }

    fun shutdown() {
        initGeneration++
        chunkGeneration++
        chunkList = emptyList()
        chunkVoice = null
        chunkCallback = null
        tts?.shutdown()
        tts = null
        initialized = false
        usingSherpaEngine = false
        retriedDefault = false
        utteranceCallbacks.clear()
        pendingText = null
        pendingCallback = null
        pendingVoice = null
    }

    /**
     * True when a Bengali voice is available — either the external sherpa engine
     * APK or the device's default engine (always available).
     */
    fun isBengaliEngineAvailable(context: Context): Boolean {
        return isSherpaEngineInstalled(context) || true // device default always works
    }

    // ── Internals ───────────────────────────────────────────────────────────

    private fun speakNextChunk(context: Context, gen: Long): SpeakResult {
        if (gen != chunkGeneration) return SpeakResult.NO_ENGINE
        if (chunkIndex >= chunkList.size) {
            chunkList = emptyList()
            chunkVoice = null
            val cb = chunkCallback
            chunkCallback = null
            if (cb != null) mainHandler.post { cb.invoke() }
            return SpeakResult.SPEAKING
        }
        val text = chunkList[chunkIndex]
        chunkIndex++
        val result = speak(context, text, chunkVoice) { speakNextChunk(context, gen) }
        if (result == SpeakResult.NO_ENGINE) {
            chunkList = emptyList()
            chunkVoice = null
            val cb = chunkCallback
            chunkCallback = null
            if (cb != null) mainHandler.post { cb.invoke() }
        }
        return result
    }

    private fun chunkTextForTts(text: String, maxLen: Int = 2400): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val result = mutableListOf<String>()
        var builder = StringBuilder()
        fun flush() {
            if (builder.isNotBlank()) result.add(builder.toString().trim())
            builder = StringBuilder()
        }
        for (para in text.split("\n\n")) {
            if (builder.isNotEmpty() && builder.length + para.length > maxLen) flush()
            if (para.length > maxLen) {
                for (sentence in para.split(Regex("(?<=[।.!?])\\s*"))) {
                    if (builder.isNotEmpty() && builder.length + sentence.length > maxLen) flush()
                    if (sentence.length > maxLen) {
                        var remaining = sentence
                        while (remaining.isNotEmpty()) {
                            builder.append(remaining.take(maxLen))
                            flush()
                            remaining = remaining.drop(maxLen)
                        }
                    } else {
                        builder.append(sentence).append(' ')
                    }
                }
            } else {
                builder.append(para).append("\n\n")
            }
        }
        flush()
        return result.ifEmpty { listOf(text) }
    }

    private fun init(context: Context, utteranceVoice: String) {
        val gen = ++initGeneration
        val sherpaInstalled = isSherpaEngineInstalled(context)
        val useSherpa = utteranceVoice == "bn" && sherpaInstalled && !retriedDefault
        tts?.shutdown()
        tts = null
        initialized = false

        val listener = TextToSpeech.OnInitListener { status ->
            if (gen != initGeneration) return@OnInitListener
            initialized = status == TextToSpeech.SUCCESS
            if (initialized) {
                usingSherpaEngine = useSherpa
                flushPending()
            } else if (useSherpa) {
                retriedDefault = true
                init(context, utteranceVoice)
            } else {
                val cb = pendingCallback
                pendingText = null
                pendingCallback = null
                pendingVoice = null
                if (cb != null) mainHandler.post { cb.invoke() }
            }
        }
        tts = if (useSherpa) {
            TextToSpeech(context, listener, SHERPA_ENGINE_PACKAGE)
        } else {
            TextToSpeech(context, listener)
        }
    }

    private fun startSpeaking(
        engine: TextToSpeech,
        text: String,
        onDone: (() -> Unit)?,
        utteranceVoice: String
    ): SpeakResult {
        engine.language = Locale.forLanguageTag(if (utteranceVoice == "en") "en-US" else "bn-BD")
        engine.setSpeechRate(speechRate)
        engine.setPitch(pitch)
        val speakText = if (usingSherpaEngine) {
            isr.offlineproject.bcsguru.utils.MixedTextTts.prepareForCoquiBengali(text)
        } else text
        val utteranceId = "bcsguru_tts_${System.currentTimeMillis()}"
        if (onDone != null) utteranceCallbacks[utteranceId] = onDone
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finishUtterance(utteranceId)
            override fun onError(utteranceId: String?) = finishUtterance(utteranceId)
            override fun onStop(utteranceId: String?, interrupted: Boolean) =
                finishUtterance(utteranceId)
        })
        return if (engine.speak(speakText, TextToSpeech.QUEUE_FLUSH, null, utteranceId) == TextToSpeech.SUCCESS) {
            SpeakResult.SPEAKING
        } else {
            utteranceCallbacks.remove(utteranceId)
            SpeakResult.NO_ENGINE
        }
    }

    private fun flushPending() {
        val text = pendingText ?: return
        pendingText = null
        val cb = pendingCallback
        pendingCallback = null
        val v = pendingVoice
        pendingVoice = null
        val engine = tts ?: return
        startSpeaking(engine, text, cb, v ?: voice)
    }

    private fun finishUtterance(utteranceId: String?) {
        if (utteranceId == null) return
        val cb = utteranceCallbacks.remove(utteranceId) ?: return
        mainHandler.post { cb.invoke() }
    }
}
