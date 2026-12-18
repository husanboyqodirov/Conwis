package softromeda.myconwis

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import softromeda.myconwis.databinding.FragmentTtsBinding
import java.util.Locale

/** Speaks typed text aloud, for people who find speaking hard. */
class TextToSpeechFragment : Fragment() {

    private var _binding: FragmentTtsBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: AppPrefs
    private var speaker: Speaker? = null
    private var language: SpeechLanguage? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTtsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        prefs = AppPrefs(requireContext())
        binding.sliderRate.value = snapToStep(prefs.speechRate)
        binding.sliderRate.setLabelFormatter { value -> "×" + String.format(Locale.ROOT, "%.2f", value).trimEnd('0').trimEnd('.') }
        binding.sliderRate.addOnChangeListener { _, value, fromUser ->
            if (fromUser) prefs.speechRate = value
        }
        binding.btnSpeak.setOnClickListener { speak() }
        binding.btnStop.setOnClickListener { speaker?.stop() }
    }

    override fun onStart() {
        super.onStart()
        // Settings may have changed the language while this screen was in the background.
        val wanted = prefs.speechLanguage
        if (speaker == null || wanted != language) startEngine(wanted)
    }

    override fun onPause() {
        super.onPause()
        speaker?.stop()
    }

    private fun startEngine(lang: SpeechLanguage) {
        speaker?.release()
        language = lang
        setButtonsEnabled(false)
        speaker = Speaker(requireContext(), lang.locale) onStatus@{ status ->
            val b = _binding ?: return@onStatus
            when (status) {
                Speaker.Status.READY -> setButtonsEnabled(true)
                Speaker.Status.VOICE_MISSING ->
                    Snackbar.make(b.root, getString(R.string.tts_lang_missing, getString(lang.labelRes)), Snackbar.LENGTH_INDEFINITE)
                        .setAction(R.string.tts_install_voice) { installVoiceData() }
                        .show()
                Speaker.Status.FAILED ->
                    Snackbar.make(b.root, R.string.tts_init_failed, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun speak() {
        val text = binding.edtText.text?.toString().orEmpty().trim()
        if (text.isEmpty()) {
            binding.inputLayout.error = getString(R.string.tts_empty)
            return
        }
        binding.inputLayout.error = null
        val engine = speaker
        if (engine == null || !engine.isReady) {
            Snackbar.make(binding.root, R.string.tts_not_ready, Snackbar.LENGTH_SHORT).show()
            return
        }
        engine.speak(text, binding.sliderRate.value)
    }

    private fun installVoiceData() {
        try {
            startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.open_link_failed, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        _binding?.let {
            it.btnSpeak.isEnabled = enabled
            it.btnStop.isEnabled = enabled
        }
    }

    private fun snapToStep(rate: Float): Float =
        (Math.round(rate * 4) / 4f).coerceIn(AppPrefs.MIN_RATE, AppPrefs.MAX_RATE)

    override fun onDestroyView() {
        super.onDestroyView()
        speaker?.release()
        speaker = null
        language = null
        _binding = null
    }
}
