package softromeda.myconwis

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import softromeda.myconwis.databinding.ActivityShowTextBinding

/**
 * Shows text as large as the screen allows, so the other person can read it.
 * "Turn around" flips it upside down for someone sitting across the table.
 */
class ShowTextActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShowTextBinding
    private var flipped = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityShowTextBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }

        binding.txtShown.text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        flipped = savedInstanceState?.getBoolean(KEY_FLIPPED) ?: false
        applyFlip()
        binding.btnFlip.setOnClickListener {
            flipped = !flipped
            applyFlip()
        }
        binding.btnClose.setOnClickListener { finish() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FLIPPED, flipped)
    }

    private fun applyFlip() {
        binding.txtShown.rotation = if (flipped) 180f else 0f
    }

    companion object {
        private const val EXTRA_TEXT = "text"
        private const val KEY_FLIPPED = "flipped"

        fun open(context: Context, text: String) {
            if (text.isBlank()) return
            context.startActivity(Intent(context, ShowTextActivity::class.java).putExtra(EXTRA_TEXT, text.trim()))
        }
    }
}
