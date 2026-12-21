package softromeda.myconwis

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import softromeda.myconwis.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    /** Back on the Listen or Practice tab returns to Speak instead of closing the app. */
    private val backToHome = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            binding.bottomNav.selectedItemId = R.id.nav_speak
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        onBackPressedDispatcher.addCallback(this, backToHome)

        // The app bar and bottom bar handle the status and navigation bars
        // themselves; here we only make room for the on-screen keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            view.updatePadding(bottom = ime)
            binding.bottomNav.isVisible = ime == 0
            insets
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
        binding.bottomNav.setOnItemReselectedListener { /* already showing */ }

        if (savedInstanceState == null) {
            // Speak is already the selected item, so setting it would only fire the
            // reselect listener. Add its fragment directly.
            showTab(R.id.nav_speak)
        } else {
            updateChrome(savedInstanceState.getInt(KEY_TAB, R.id.nav_speak))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, binding.bottomNav.selectedItemId)
    }

    /** Keeps each tab's fragment alive (so typed text survives switching tabs) and shows one. */
    private fun showTab(itemId: Int) {
        val tag = tagFor(itemId)
        val fm = supportFragmentManager
        fm.commit {
            setReorderingAllowed(true)
            TAB_IDS.map(::tagFor).filter { it != tag }.forEach { other ->
                fm.findFragmentByTag(other)?.let {
                    hide(it)
                    setMaxLifecycle(it, Lifecycle.State.STARTED)
                }
            }
            val existing = fm.findFragmentByTag(tag)
            if (existing == null) {
                add(R.id.fragmentContainer, newFragment(itemId), tag)
            } else {
                show(existing)
                setMaxLifecycle(existing, Lifecycle.State.RESUMED)
            }
        }
        updateChrome(itemId)
    }

    private fun updateChrome(itemId: Int) {
        supportActionBar?.setTitle(
            when (itemId) {
                R.id.nav_listen -> R.string.title_stt
                R.id.nav_practice -> R.string.title_practice
                else -> R.string.title_tts
            },
        )
        backToHome.isEnabled = itemId != R.id.nav_speak
    }

    private fun newFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_listen -> SpeechToTextFragment()
        R.id.nav_practice -> PracticeFragment()
        else -> TextToSpeechFragment()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_history -> {
            startActivity(Intent(this, HistoryActivity::class.java))
            true
        }
        R.id.action_settings -> {
            startActivity(Intent(this, PreferencesActivity::class.java))
            true
        }
        R.id.action_feedback -> {
            if (supportFragmentManager.findFragmentByTag(FeedbackDialogFragment.TAG) == null) {
                FeedbackDialogFragment().show(supportFragmentManager, FeedbackDialogFragment.TAG)
            }
            true
        }
        R.id.action_update -> {
            openStorePage()
            true
        }
        R.id.action_about -> {
            showAbout()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun showAbout() {
        MaterialAlertDialogBuilder(this)
            .setIcon(R.mipmap.ic_launcher)
            .setTitle(getString(R.string.about_title, getString(R.string.app_name), BuildConfig.VERSION_NAME))
            .setMessage(R.string.about_text)
            .setPositiveButton(R.string.common_ok, null)
            .show()
    }

    private companion object {
        const val KEY_TAB = "selected_tab"
        val TAB_IDS = listOf(R.id.nav_speak, R.id.nav_listen, R.id.nav_practice)
        fun tagFor(itemId: Int) = "tab_$itemId"
    }
}
