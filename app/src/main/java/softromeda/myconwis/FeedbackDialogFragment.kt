package softromeda.myconwis

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import softromeda.myconwis.databinding.DialogFeedbackBinding

/** Feedback form. Validates before closing, so a typo doesn't lose the message. */
class FeedbackDialogFragment : DialogFragment() {

    private var _binding: DialogFeedbackBinding? = null
    private val binding get() = _binding!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogFeedbackBinding.inflate(LayoutInflater.from(requireContext()))
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.feedback_title)
            .setView(binding.root)
            .setPositiveButton(R.string.feedback_send, null) // set in onStart to keep the dialog open on errors
            .setNegativeButton(R.string.common_cancel, null)
            .create()
    }

    override fun onStart() {
        super.onStart()
        (dialog as? AlertDialog)?.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener { trySend() }
    }

    private fun trySend() {
        val input = FeedbackInput(
            name = binding.editName.text?.toString().orEmpty(),
            email = binding.editEmail.text?.toString().orEmpty(),
            message = binding.editMessage.text?.toString().orEmpty(),
            rating = binding.ratingBar.rating,
        )
        val errors = FeedbackValidator.validate(input)
        binding.layoutName.error = when {
            FeedbackError.NAME_MISSING in errors -> getString(R.string.feedback_error_name)
            FeedbackError.NAME_TOO_LONG in errors -> getString(R.string.feedback_error_too_long)
            else -> null
        }
        binding.layoutEmail.error =
            if (FeedbackError.EMAIL_INVALID in errors) getString(R.string.feedback_error_email) else null
        binding.layoutMessage.error = when {
            FeedbackError.MESSAGE_MISSING in errors -> getString(R.string.feedback_error_message)
            FeedbackError.MESSAGE_TOO_LONG in errors -> getString(R.string.feedback_error_too_long)
            else -> null
        }
        if (errors.isNotEmpty()) return

        val appContext = requireContext().applicationContext
        val prefs = AppPrefs(appContext)
        val now = System.currentTimeMillis()
        if (FeedbackValidator.tooSoon(prefs.lastFeedbackSentAt, now)) {
            Toast.makeText(appContext, R.string.feedback_wait, Toast.LENGTH_LONG).show()
            return
        }
        prefs.lastFeedbackSentAt = now
        FeedbackSender.send(input) { success ->
            if (!success) prefs.lastFeedbackSentAt = 0L
            val text = if (success) R.string.feedback_sent else R.string.feedback_failed
            Toast.makeText(appContext, text, Toast.LENGTH_LONG).show()
        }
        dismiss()
    }


    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    companion object {
        const val TAG = "feedback"
    }
}
