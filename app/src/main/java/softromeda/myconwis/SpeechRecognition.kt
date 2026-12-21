package softromeda.myconwis

import android.content.Intent
import android.speech.RecognizerIntent

/** Builds the system "speak now" request and reads its answers. */
object SpeechRecognition {

    fun intent(languageTag: String, prompt: String, preferOffline: Boolean = false): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
        }

    /** Every alternative the recognizer offered, best first. Empty if it was cancelled. */
    fun results(data: Intent?): List<String> =
        data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.filter { it.isNotBlank() }
            .orEmpty()

    private const val MAX_RESULTS = 5
}
