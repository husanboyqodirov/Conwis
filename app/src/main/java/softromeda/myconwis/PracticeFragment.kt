package softromeda.myconwis

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import softromeda.myconwis.databinding.FragmentPracticeBinding
import java.util.Locale

/** Pronunciation exercise in English or Korean: read the word, say it, get instant feedback. */
class PracticeFragment : Fragment() {

    private var _binding: FragmentPracticeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PracticeViewModel by viewModels()
    private var speaker: Speaker? = null

    private val recognizeSpeech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = SpeechRecognition.results(result.data)
        if (heard.isNotEmpty()) {
            viewModel.recordAttempt(heard)
            render()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPracticeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnPronounce.setOnClickListener { listen() }
        binding.btnNext.setOnClickListener { onNext() }
        binding.btnHear.setOnClickListener {
            viewModel.currentWord?.let { speaker?.speak(it.word, 0.9f) }
        }
        binding.toggleLanguage.check(
            if (viewModel.language == SpeechLanguage.KOREAN) R.id.btnPracticeKorean else R.id.btnPracticeEnglish,
        )
        binding.toggleLanguage.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val chosen = if (checkedId == R.id.btnPracticeKorean) SpeechLanguage.KOREAN else SpeechLanguage.ENGLISH_US
            if (chosen == viewModel.language) return@addOnButtonCheckedListener
            viewModel.switchLanguage(chosen)
            startVoice()
            render()
        }
        startVoice()

        // "Results" only shows in the toolbar while this tab is on screen.
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.practice_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId != R.id.action_results) return false
                showResults()
                return true
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        render()
    }

    /** The "Listen" voice always matches the exercise language. */
    private fun startVoice() {
        speaker?.release()
        binding.btnHear.isEnabled = false
        speaker = Speaker(requireContext(), viewModel.language.locale) { status ->
            _binding?.btnHear?.isEnabled = status == Speaker.Status.READY
        }
    }

    override fun onPause() {
        super.onPause()
        speaker?.stop()
    }

    private fun listen() {
        try {
            recognizeSpeech.launch(
                SpeechRecognition.intent(
                    viewModel.language.languageTag,
                    getString(R.string.speech_prompt),
                    AppPrefs(requireContext()).preferOffline,
                ),
            )
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.stt_not_supported, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun onNext() {
        if (viewModel.solved) {
            viewModel.nextWord()
            render()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.practice_skip_title)
            .setMessage(R.string.practice_skip_message)
            .setPositiveButton(R.string.practice_skip) { _, _ ->
                viewModel.nextWord()
                render()
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun render() {
        val b = _binding ?: return
        val word = viewModel.currentWord
        b.txtWord.text = word?.word.orEmpty()
        // English shows IPA in brackets; Korean shows the romanized spelling.
        b.txtPronunciation.text = word?.ipa?.takeIf { it.isNotEmpty() }?.let {
            if (viewModel.language == SpeechLanguage.ENGLISH_US) "[$it]" else it
        }.orEmpty()

        when (viewModel.outcome) {
            PracticeViewModel.Outcome.NONE -> {
                Glide.with(this).asGif().load(R.drawable.listening).into(b.imgResult)
                b.imgResult.contentDescription = getString(R.string.listening_animation_desc)
                b.txtFeedback.text = ""
                b.btnPronounce.setText(R.string.practice_pronounce)
                b.btnNext.setText(R.string.practice_skip)
            }
            PracticeViewModel.Outcome.CORRECT -> {
                Glide.with(this).clear(b.imgResult)
                b.imgResult.setImageResource(R.drawable.correct)
                b.imgResult.contentDescription = getString(R.string.result_correct_desc)
                b.txtFeedback.setText(R.string.practice_correct)
                b.txtFeedback.setTextColor(requireContext().getColor(R.color.result_correct))
                b.btnPronounce.setText(R.string.practice_pronounce)
                b.btnNext.setText(R.string.practice_next)
            }
            PracticeViewModel.Outcome.WRONG -> {
                Glide.with(this).clear(b.imgResult)
                b.imgResult.setImageResource(R.drawable.wrong)
                b.imgResult.contentDescription = getString(R.string.result_wrong_desc)
                b.txtFeedback.text = getString(R.string.practice_wrong, viewModel.lastHeard.orEmpty())
                b.txtFeedback.setTextColor(requireContext().getColor(R.color.result_wrong))
                b.btnPronounce.setText(R.string.practice_retry)
                b.btnNext.setText(R.string.practice_skip)
            }
        }
        b.txtScore.text = getString(
            R.string.practice_score,
            viewModel.wordsShown,
            viewModel.wordsCorrect,
            viewModel.attempts,
        )
    }

    private fun showResults() {
        val vm = viewModel
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.practice_results_title)
            .setMessage(
                getString(
                    R.string.practice_results_message,
                    vm.wordsShown,
                    vm.wordsCorrect, percent(vm.wordsCorrect, vm.wordsShown),
                    vm.attempts,
                    vm.correctAttempts, percent(vm.correctAttempts, vm.attempts),
                    vm.wrongAttempts, percent(vm.wrongAttempts, vm.attempts),
                ),
            )
            .setPositiveButton(R.string.practice_keep_going, null)
            .setNegativeButton(R.string.practice_start_over) { _, _ ->
                vm.reset()
                render()
            }
            .show()
    }

    private fun percent(part: Int, total: Int): String {
        val value = if (total == 0) 0.0 else part * 100.0 / total
        return String.format(Locale.getDefault(), "%.0f%%", value)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        speaker?.release()
        speaker = null
        _binding = null
    }
}
