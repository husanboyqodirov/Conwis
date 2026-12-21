package softromeda.myconwis

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import androidx.core.view.isVisible
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.snackbar.Snackbar
import softromeda.myconwis.databinding.ActivityPreferencesBinding

/** Speaking/listening language, offline listening and conversation history. */
class PreferencesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreferencesBinding
    private var downloader: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityPreferencesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val basePadding = binding.scroll.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.scroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, right = bars.right, bottom = basePadding + bars.bottom)
            insets
        }

        val prefs = AppPrefs(this)
        binding.radioLanguage.check(
            when (prefs.speechLanguage) {
                SpeechLanguage.KOREAN -> R.id.radioKorean
                SpeechLanguage.ENGLISH_US -> R.id.radioEnglish
            },
        )
        binding.radioLanguage.setOnCheckedChangeListener { _, checkedId ->
            val chosen = if (checkedId == R.id.radioKorean) SpeechLanguage.KOREAN else SpeechLanguage.ENGLISH_US
            if (chosen == prefs.speechLanguage) return@setOnCheckedChangeListener
            prefs.speechLanguage = chosen
            Snackbar.make(
                binding.root,
                getString(R.string.settings_saved, getString(chosen.labelRes)),
                Snackbar.LENGTH_SHORT,
            ).show()
        }

        binding.switchOffline.isChecked = prefs.preferOffline
        binding.switchOffline.setOnCheckedChangeListener { _, checked -> prefs.preferOffline = checked }
        // Android 13+ can download the offline speech model for the chosen language on request.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
        ) {
            binding.btnDownloadOffline.isVisible = true
            binding.btnDownloadOffline.setOnClickListener { downloadOfflineModel(prefs.speechLanguage) }
        }

        binding.switchHistory.isChecked = prefs.saveHistory
        binding.switchHistory.setOnCheckedChangeListener { _, checked -> prefs.saveHistory = checked }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun downloadOfflineModel(language: SpeechLanguage) {
        val recognizer = downloader ?: SpeechRecognizer.createOnDeviceSpeechRecognizer(this).also { downloader = it }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.languageTag)
        try {
            recognizer.triggerModelDownload(intent)
            Snackbar.make(
                binding.root,
                getString(R.string.settings_offline_download_started, getString(language.labelRes)),
                Snackbar.LENGTH_LONG,
            ).show()
        } catch (_: RuntimeException) {
            Snackbar.make(binding.root, R.string.settings_offline_download_failed, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        downloader?.destroy()
        downloader = null
        super.onDestroy()
    }
}
