package softromeda.myconwis

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import java.util.Locale

/** Rules for the saved "quick phrases" list. Kept free of Android types so it can be unit tested. */
object QuickPhrases {
    const val MAX_PHRASES = 30
    const val MAX_LENGTH = 200

    /** Starter phrases, in the language they will be spoken in. */
    fun defaults(language: SpeechLanguage): List<String> = when (language) {
        SpeechLanguage.ENGLISH_US -> listOf(
            "Hello!",
            "I can't speak well, so I'm using my phone to talk.",
            "Please wait a moment while I type.",
            "Could you say that again?",
            "Yes",
            "No",
            "Thank you!",
        )
        SpeechLanguage.KOREAN -> listOf(
            "안녕하세요!",
            "제가 말하기가 어려워서 휴대폰으로 대화하고 있어요.",
            "입력하는 동안 잠시만 기다려 주세요.",
            "다시 한번 말씀해 주시겠어요?",
            "네",
            "아니요",
            "감사합니다!",
        )
    }

    /** Adds [text] to the front. A phrase that is already saved moves to the front instead. */
    fun add(phrases: List<String>, text: String): List<String> {
        val clean = text.trim().replace(Regex("\\s+"), " ").take(MAX_LENGTH)
        if (clean.isEmpty()) return phrases
        val rest = phrases.filterNot { it.lowercase(Locale.ROOT) == clean.lowercase(Locale.ROOT) }
        return (listOf(clean) + rest).take(MAX_PHRASES)
    }

    fun remove(phrases: List<String>, text: String): List<String> = phrases.filterNot { it == text }

    fun encode(phrases: List<String>): String = JSONArray(phrases).toString()

    /** Reads a saved list; anything unreadable counts as "nothing saved". */
    fun decode(json: String?): List<String>? {
        if (json == null) return null
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { array.optString(it).trim() }.filter { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }
}

/** Saves quick phrases in the app's settings file. */
class QuickPhraseStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(AppPrefs.FILE, Context.MODE_PRIVATE)
    private val appPrefs = AppPrefs(context)

    fun load(): List<String> =
        QuickPhrases.decode(prefs.getString(KEY, null)) ?: QuickPhrases.defaults(appPrefs.speechLanguage)

    fun save(phrases: List<String>) = prefs.edit { putString(KEY, QuickPhrases.encode(phrases)) }

    private companion object {
        const val KEY = "QuickPhrases"
    }
}
