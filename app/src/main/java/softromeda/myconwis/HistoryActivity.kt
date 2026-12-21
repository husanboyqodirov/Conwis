package softromeda.myconwis

import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import softromeda.myconwis.databinding.ActivityHistoryBinding
import softromeda.myconwis.databinding.ItemHistoryBinding
import java.text.DateFormat
import java.util.Date

/** Earlier conversations: what you said and what you heard, newest at the bottom. */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val adapter = HistoryAdapter { entry -> ShowTextActivity.open(this, entry.text) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val basePadding = binding.list.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.list) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, right = bars.right, bottom = basePadding + bars.bottom)
            insets
        }

        binding.list.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.list.adapter = adapter
    }

    override fun onStart() {
        super.onStart()
        render()
    }

    private fun render() {
        val entries = HistoryStore.get(this).load()
        adapter.submit(entries)
        binding.list.isVisible = entries.isNotEmpty()
        binding.emptyView.isVisible = entries.isEmpty()
        binding.txtEmpty.setText(
            if (AppPrefs(this).saveHistory) R.string.history_empty else R.string.history_off,
        )
        if (entries.isNotEmpty()) binding.list.scrollToPosition(entries.size - 1)
        invalidateOptionsMenu()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.history_menu, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val hasEntries = adapter.itemCount > 0
        menu.findItem(R.id.action_share_history)?.isEnabled = hasEntries
        menu.findItem(R.id.action_clear_history)?.isEnabled = hasEntries
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_share_history -> {
            shareAll()
            true
        }
        R.id.action_clear_history -> {
            confirmClear()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun shareAll() {
        val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        val text = ConversationHistory.asPlainText(
            HistoryStore.get(this).load(),
            formatTime = { format.format(Date(it)) },
            me = getString(R.string.history_me),
            them = getString(R.string.history_them),
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(send, getString(R.string.share_title)))
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.history_clear_title)
            .setMessage(R.string.history_clear_message)
            .setPositiveButton(R.string.history_clear) { _, _ ->
                HistoryStore.get(this).clear()
                render()
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }
}

/** Chat-style rows: your lines on the end side, the other person's on the start side. */
private class HistoryAdapter(private val onClick: (HistoryEntry) -> Unit) :
    RecyclerView.Adapter<HistoryAdapter.Holder>() {

    private var entries: List<HistoryEntry> = emptyList()

    @android.annotation.SuppressLint("NotifyDataSetChanged") // the whole list is replaced at once
    fun submit(newEntries: List<HistoryEntry>) {
        entries = newEntries
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = entries.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val entry = entries[position]
        val b = holder.binding
        val context = b.root.context
        val mine = entry.side == Side.ME
        val time = DateUtils.formatDateTime(
            context,
            entry.time,
            DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
        )
        b.txtMeta.text = context.getString(
            R.string.history_meta,
            context.getString(if (mine) R.string.history_me else R.string.history_them),
            time,
        )
        b.txtText.text = entry.text
        val params = b.card.layoutParams as FrameLayout.LayoutParams
        params.gravity = if (mine) android.view.Gravity.END else android.view.Gravity.START
        b.card.layoutParams = params
        b.card.setCardBackgroundColor(
            com.google.android.material.color.MaterialColors.getColor(
                b.card,
                if (mine) com.google.android.material.R.attr.colorPrimaryContainer
                else com.google.android.material.R.attr.colorSurfaceContainerHigh,
            ),
        )
        b.card.setOnClickListener { onClick(entry) }
    }

    class Holder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)
}
