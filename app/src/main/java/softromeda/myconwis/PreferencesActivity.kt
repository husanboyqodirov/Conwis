package softromeda.myconwis

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.snackbar.Snackbar
import softromeda.myconwis.databinding.ActivityPreferencesBinding

/** Lets people choose the language used for speaking and listening. */
class PreferencesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreferencesBinding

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
    }
}
