package softromeda.myconwis

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Keeps listening until stopped and reports words as they are spoken.
 * The system recognizer stops after each sentence, so this starts it again
 * straight away. Must be used from the main thread.
 */
class LiveCaptioner(context: Context, private val listener: Listener) : RecognitionListener {

    interface Listener {
        /** Words of the sentence being spoken now. They can still change. */
        fun onPartial(text: String)

        /** A finished sentence. */
        fun onFinal(text: String)

        fun onActiveChanged(active: Boolean)

        /** Listening stopped because of [problem]. */
        fun onStopped(problem: Problem)
    }

    enum class Problem { NO_PERMISSION, NETWORK, LANGUAGE_UNAVAILABLE, BUSY, OTHER }

    private val context = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var intent: Intent? = null
    private var quickFailures = 0

    var isActive: Boolean = false
        private set

    fun start(languageTag: String, preferOffline: Boolean) {
        if (isActive) return
        recognizer?.destroy()
        recognizer = createRecognizer(preferOffline).also { it.setRecognitionListener(this) }
        intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        quickFailures = 0
        isActive = true
        listener.onActiveChanged(true)
        listenAgain()
    }

    fun stop() {
        if (!isActive) return
        isActive = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.cancel()
        listener.onActiveChanged(false)
    }

    fun release() {
        stop()
        recognizer?.destroy()
        recognizer = null
    }

    private fun createRecognizer(preferOffline: Boolean): SpeechRecognizer =
        if (preferOffline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }

    private fun listenAgain(delayMs: Long = 0) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            if (isActive) intent?.let { recognizer?.startListening(it) }
        }, delayMs)
    }

    private fun stopBecause(problem: Problem) {
        stop()
        listener.onStopped(problem)
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
        if (isActive && !text.isNullOrBlank()) listener.onPartial(text)
    }

    override fun onResults(results: Bundle?) {
        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
        if (!isActive) return
        quickFailures = 0
        if (!text.isNullOrBlank()) listener.onFinal(text) else listener.onPartial("")
        listenAgain(RESTART_DELAY_MS)
    }

    override fun onError(error: Int) {
        if (!isActive) return
        listener.onPartial("")
        when (error) {
            // Nobody spoke, or nothing was understood: just keep listening.
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                quickFailures = 0
                listenAgain(RESTART_DELAY_MS)
            }
            // The recognizer is still finishing the last sentence; give it a moment.
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> {
                if (++quickFailures > MAX_QUICK_FAILURES) {
                    stopBecause(Problem.BUSY)
                } else {
                    recognizer?.cancel()
                    listenAgain(BUSY_DELAY_MS)
                }
            }
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> stopBecause(Problem.NO_PERMISSION)
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER, ERROR_SERVER_DISCONNECTED -> stopBecause(Problem.NETWORK)
            ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE -> stopBecause(Problem.LANGUAGE_UNAVAILABLE)
            else -> stopBecause(Problem.OTHER)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() = Unit
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    private companion object {
        const val RESTART_DELAY_MS = 150L
        const val BUSY_DELAY_MS = 600L
        const val MAX_QUICK_FAILURES = 5

        // Added in Android 12; the values are fixed, so older devices simply never send them.
        const val ERROR_SERVER_DISCONNECTED = 11
        const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
        const val ERROR_LANGUAGE_UNAVAILABLE = 13
    }
}
