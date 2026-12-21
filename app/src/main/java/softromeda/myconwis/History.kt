package softromeda.myconwis

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Who said a line: the phone's owner (typed and spoken aloud) or the other person (heard). */
enum class Side { ME, THEM }

data class HistoryEntry(val time: Long, val side: Side, val text: String)

/** Conversation history rules, free of Android types so they can be unit tested. */
object ConversationHistory {
    const val MAX_ENTRIES = 500

    /** Don't save the same line twice when someone taps Speak again within this time. */
    const val REPEAT_WINDOW_MS = 60_000L

    fun append(entries: List<HistoryEntry>, entry: HistoryEntry): List<HistoryEntry> {
        val text = entry.text.trim()
        if (text.isEmpty()) return entries
        val last = entries.lastOrNull()
        if (last != null && last.side == entry.side && last.text == text &&
            entry.time - last.time in 0..REPEAT_WINDOW_MS
        ) {
            return entries
        }
        return (entries + entry.copy(text = text)).takeLast(MAX_ENTRIES)
    }

    fun encode(entries: List<HistoryEntry>): String {
        val array = JSONArray()
        entries.forEach {
            array.put(JSONObject().put("t", it.time).put("s", it.side.name).put("x", it.text))
        }
        return array.toString()
    }

    /** Reads saved history, skipping any entry that can't be read. */
    fun decode(json: String): List<HistoryEntry> = try {
        val array = JSONArray(json)
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val side = Side.entries.firstOrNull { it.name == o.optString("s") } ?: return@mapNotNull null
            val text = o.optString("x").trim()
            if (text.isEmpty()) null else HistoryEntry(o.optLong("t"), side, text)
        }
    } catch (_: Exception) {
        emptyList()
    }

    /** The whole conversation as plain text, for sharing. */
    fun asPlainText(entries: List<HistoryEntry>, formatTime: (Long) -> String, me: String, them: String): String =
        entries.joinToString("\n") { "[${formatTime(it.time)}] ${if (it.side == Side.ME) me else them}: ${it.text}" }
}

/**
 * Keeps the conversation history in a private file on this phone only.
 * The backup rules only include the settings file, so this is never backed up.
 */
class HistoryStore private constructor(context: Context) {
    private val file = AtomicFile(File(context.filesDir, FILE_NAME))
    private val prefs = AppPrefs(context)
    private var cache: List<HistoryEntry>? = null

    @Synchronized
    fun load(): List<HistoryEntry> = cache ?: read().also { cache = it }

    /** Saves a line, if the person hasn't turned history off. */
    @Synchronized
    fun add(side: Side, text: String, now: Long = System.currentTimeMillis()) {
        if (!prefs.saveHistory) return
        val updated = ConversationHistory.append(load(), HistoryEntry(now, side, text))
        if (updated !== cache) write(updated)
    }

    @Synchronized
    fun clear() {
        file.delete()
        cache = emptyList()
    }

    private fun read(): List<HistoryEntry> = try {
        ConversationHistory.decode(file.readFully().toString(Charsets.UTF_8))
    } catch (_: java.io.IOException) {
        emptyList()
    }

    private fun write(entries: List<HistoryEntry>) {
        val out = try {
            file.startWrite()
        } catch (_: java.io.IOException) {
            return
        }
        try {
            out.write(ConversationHistory.encode(entries).toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
            cache = entries
        } catch (_: java.io.IOException) {
            file.failWrite(out)
        }
    }

    companion object {
        private const val FILE_NAME = "conversation_history.json"

        @Volatile
        private var instance: HistoryStore? = null

        fun get(context: Context): HistoryStore =
            instance ?: synchronized(this) {
                instance ?: HistoryStore(context.applicationContext).also { instance = it }
            }
    }
}
