package softromeda.myconwis

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.getSystemService
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import softromeda.myconwis.databinding.FragmentSttBinding

/** Turns what someone says into large text, for people who find hearing hard. */
class SpeechToTextFragment : Fragment() {

    private var _binding: FragmentSttBinding? = null
    private val binding get() = _binding!!

    private val recognizeSpeech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = SpeechRecognition.results(result.data).firstOrNull()
        val b = _binding ?: return@registerForActivityResult
        if (heard != null) {
            b.txtResult.setText(heard)
            b.txtResult.setSelection(heard.length)
        } else if (result.resultCode == android.app.Activity.RESULT_OK) {
            Snackbar.make(b.root, R.string.stt_nothing_heard, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSttBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnListen.setOnClickListener { listen() }
        binding.btnCopy.setOnClickListener { copy() }
        binding.btnClear.setOnClickListener { binding.txtResult.text?.clear() }
        binding.btnShare.setOnClickListener { share() }
        binding.txtResult.doAfterTextChanged { updateActions() }
        updateActions()
    }

    private fun listen() {
        val language = AppPrefs(requireContext()).speechLanguage
        try {
            recognizeSpeech.launch(SpeechRecognition.intent(language.languageTag, getString(R.string.speech_prompt)))
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.stt_not_supported, Snackbar.LENGTH_LONG).show()
        }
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
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
