package softromeda.myconwis

import android.content.Context
import androidx.core.content.edit
import java.util.Locale

/** Languages the speak and listen screens can use. [prefValue] matches what v1 stored. */
enum class SpeechLanguage(val prefValue: String, val languageTag: String, val labelRes: Int) {
    ENGLISH_US("English (US)", "en-US", R.string.lang_english),
    KOREAN("Korean", "ko-KR", R.string.lang_korean);

    val locale: Locale get() = Locale.forLanguageTag(languageTag)

    companion object {
        /** Reads a saved value; with nothing saved, follows the phone's language. */
        fun fromPref(value: String?, deviceLocale: Locale = Locale.getDefault()): SpeechLanguage =
            entries.firstOrNull { it.prefValue == value }
                ?: if (deviceLocale.language == "ko") KOREAN else ENGLISH_US
    }
}

/** Small wrapper around the app's settings file ("myPref", same as v1). */
class AppPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var speechLanguage: SpeechLanguage
        get() = SpeechLanguage.fromPref(prefs.getString(KEY_LANGUAGE, null))
        set(value) = prefs.edit { putString(KEY_LANGUAGE, value.prefValue) }

    var speechRate: Float
        get() = prefs.getFloat(KEY_RATE, 1f).coerceIn(MIN_RATE, MAX_RATE)
        set(value) = prefs.edit { putFloat(KEY_RATE, value.coerceIn(MIN_RATE, MAX_RATE)) }

    var lastFeedbackSentAt: Long
        get() = prefs.getLong(KEY_LAST_FEEDBACK, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_FEEDBACK, value) }

    companion object {
        const val MIN_RATE = 0.5f
        const val MAX_RATE = 2.0f
        private const val FILE = "myPref"
        private const val KEY_LANGUAGE = "PreferredLang"
        private const val KEY_RATE = "SpeechRate"
        private const val KEY_LAST_FEEDBACK = "LastFeedbackSentAt"
    }
}
