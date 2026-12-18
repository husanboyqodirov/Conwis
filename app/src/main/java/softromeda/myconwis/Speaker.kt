package softromeda.myconwis

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Wraps [TextToSpeech] so screens only deal with "ready / voice missing / failed".
 * Always uses the application context so a screen can't be leaked by the engine.
 */
class Speaker(
    context: Context,
    private val locale: Locale,
    private val onStatus: (Status) -> Unit,
) : TextToSpeech.OnInitListener {

    enum class Status { READY, VOICE_MISSING, FAILED }

    private val tts = TextToSpeech(context.applicationContext, this)
    private var released = false

    var isReady: Boolean = false
        private set

    override fun onInit(status: Int) {
        if (released) return
        if (status != TextToSpeech.SUCCESS) {
            onStatus(Status.FAILED)
            return
        }
        when (tts.setLanguage(locale)) {
            TextToSpeech.LANG_MISSING_DATA, TextToSpeech.LANG_NOT_SUPPORTED ->
                onStatus(Status.VOICE_MISSING)
            else -> {
                isReady = true
                onStatus(Status.READY)
            }
        }
    }

    fun speak(text: String, rate: Float = 1f) {
        if (!isReady || text.isBlank()) return
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle.EMPTY, UTTERANCE_ID)
    }

    fun stop() {
        if (isReady) tts.stop()
    }

    fun release() {
        released = true
        isReady = false
        tts.stop()
        tts.shutdown()
    }

    private companion object {
        const val UTTERANCE_ID = "conwis"
    }
}
