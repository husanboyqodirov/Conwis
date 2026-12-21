package softromeda.myconwis

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.SpeechRecognizer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import softromeda.myconwis.databinding.FragmentSttBinding

/**
 * Turns what someone says into large text, for people who find hearing hard.
 * Live captions keep listening and show words while the person is still talking.
 */
class SpeechToTextFragment : Fragment(), LiveCaptioner.Listener {

    private var _binding: FragmentSttBinding? = null
    private val binding get() = _binding!!

    private var captioner: LiveCaptioner? = null

    /** Text before the sentence that is being spoken right now. */
    private var committed = ""

    /** True while the field is being updated by captions, so it isn't mistaken for typing. */
    private var updatingFromSpeech = false

    private val askMicrophone = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startLive()
        } else {
            // Without the microphone permission, the system's own "speak now" window still works.
            _binding?.let { Snackbar.make(it.root, R.string.live_permission_denied, Snackbar.LENGTH_LONG).show() }
            listenOnce()
        }
    }

    private val recognizeOnce = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = SpeechRecognition.results(result.data).firstOrNull()
        val b = _binding ?: return@registerForActivityResult
        if (heard != null) {
            setFieldText(Captions.join(currentText(), heard))
            HistoryStore.get(requireContext()).add(Side.THEM, heard)
        } else if (result.resultCode == android.app.Activity.RESULT_OK) {
            Snackbar.make(b.root, R.string.stt_nothing_heard, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSttBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnListen.setOnClickListener { toggleListening() }
        binding.btnCopy.setOnClickListener { copy() }
        binding.btnClear.setOnClickListener {
            binding.txtResult.text?.clear()
            committed = ""
        }
        binding.btnShare.setOnClickListener { share() }
        binding.resultLayout.setEndIconOnClickListener { ShowTextActivity.open(requireContext(), currentText()) }
        binding.txtResult.doAfterTextChanged {
            if (!updatingFromSpeech) committed = currentText()
            updateActions()
        }
        updateActions()
        renderListening(false)
    }

    override fun onPause() {
        super.onPause()
        // Also runs when another tab is chosen: the microphone is only used on this screen.
        captioner?.stop()
    }

    private fun toggleListening() {
        if (captioner?.isActive == true) {
            captioner?.stop()
            return
        }
        val context = requireContext()
        when {
            !SpeechRecognizer.isRecognitionAvailable(context) -> listenOnce()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED -> startLive()
            else -> askMicrophone.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startLive() {
        val prefs = AppPrefs(requireContext())
        val live = captioner ?: LiveCaptioner(requireContext(), this).also { captioner = it }
        committed = currentText()
        live.start(prefs.speechLanguage.languageTag, prefs.preferOffline)
    }

    /** Fallback: the system's one-sentence "speak now" window. */
    private fun listenOnce() {
        val prefs = AppPrefs(requireContext())
        try {
            recognizeOnce.launch(
                SpeechRecognition.intent(prefs.speechLanguage.languageTag, getString(R.string.speech_prompt), prefs.preferOffline),
            )
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.stt_not_supported, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onPartial(text: String) {
        if (_binding == null) return
        setFieldText(if (text.isBlank()) committed else Captions.join(committed, text))
    }

    override fun onFinal(text: String) {
        if (_binding == null) return
        committed = Captions.join(committed, text)
        setFieldText(committed)
        HistoryStore.get(requireContext()).add(Side.THEM, text)
    }

    override fun onActiveChanged(active: Boolean) {
        if (!active && _binding != null) setFieldText(committed)
        renderListening(active)
    }

    override fun onStopped(problem: LiveCaptioner.Problem) {
        val b = _binding ?: return
        val message = when (problem) {
            LiveCaptioner.Problem.NO_PERMISSION -> R.string.live_permission_denied
            LiveCaptioner.Problem.NETWORK -> R.string.live_error_network
            LiveCaptioner.Problem.LANGUAGE_UNAVAILABLE -> R.string.live_error_language
            LiveCaptioner.Problem.BUSY, LiveCaptioner.Problem.OTHER -> R.string.live_error_other
        }
        Snackbar.make(b.root, message, Snackbar.LENGTH_LONG).show()
    }

    private fun renderListening(active: Boolean) {
        val b = _binding ?: return
        b.btnListen.setText(if (active) R.string.live_stop else R.string.live_start)
        b.btnListen.setIconResource(if (active) R.drawable.ic_stop else R.drawable.ic_mic)
        b.progressListening.visibility = if (active) View.VISIBLE else View.INVISIBLE
        b.txtLiveStatus.isVisible = active
        b.txtLiveStatus.setText(R.string.live_listening)
        // Keep the screen on while captions are running.
        val window = activity?.window ?: return
        if (active) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun setFieldText(text: String) {
        val field = _binding?.txtResult ?: return
        updatingFromSpeech = true
        field.setText(text)
        field.setSelection(text.length)
        updatingFromSpeech = false
    }

    private fun currentText(): String = binding.txtResult.text?.toString().orEmpty()

    private fun copy() {
        val clipboard = requireContext().getSystemService<ClipboardManager>() ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), currentText()))
        // Android 13+ shows its own confirmation when something is copied.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), R.string.stt_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun share() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, currentText())
        }
        startActivity(Intent.createChooser(send, getString(R.string.share_title)))
    }

    private fun updateActions() {
        val hasText = currentText().isNotBlank()
        binding.btnCopy.isEnabled = hasText
        binding.btnClear.isEnabled = hasText
        binding.btnShare.isEnabled = hasText
        binding.resultLayout.isEndIconVisible = hasText
    }

    override fun onDestroyView() {
        super.onDestroyView()
        captioner?.release()
        captioner = null
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        _binding = null
    }
}
