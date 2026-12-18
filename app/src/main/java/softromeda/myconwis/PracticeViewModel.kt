package softromeda.myconwis

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import kotlin.random.Random

/**
 * Holds the pronunciation exercise's score. Backed by [SavedStateHandle] so the
 * session survives rotation and the app being killed in the background.
 */
class PracticeViewModel(app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {

    enum class Outcome { NONE, CORRECT, WRONG }

    val words: List<PracticeWord> = loadWords(app)

    var index: Int
        get() = state[KEY_INDEX] ?: -1
        private set(value) { state[KEY_INDEX] = value }
    var wordsShown: Int
        get() = state[KEY_SHOWN] ?: 0
        private set(value) { state[KEY_SHOWN] = value }
    var wordsCorrect: Int
        get() = state[KEY_CORRECT] ?: 0
        private set(value) { state[KEY_CORRECT] = value }
    var attempts: Int
        get() = state[KEY_ATTEMPTS] ?: 0
        private set(value) { state[KEY_ATTEMPTS] = value }
    var correctAttempts: Int
        get() = state[KEY_CORRECT_ATTEMPTS] ?: 0
        private set(value) { state[KEY_CORRECT_ATTEMPTS] = value }
    var outcome: Outcome
        get() = state.get<String>(KEY_OUTCOME)?.let(Outcome::valueOf) ?: Outcome.NONE
        private set(value) { state[KEY_OUTCOME] = value.name }
    var lastHeard: String?
        get() = state[KEY_HEARD]
        private set(value) { state[KEY_HEARD] = value }

    val wrongAttempts: Int get() = attempts - correctAttempts
    val currentWord: PracticeWord? get() = words.getOrNull(index)
    /** True once the current word has been said correctly. */
    val solved: Boolean get() = outcome == Outcome.CORRECT

    init {
        if (index !in words.indices && words.isNotEmpty()) nextWord()
    }

    fun nextWord() {
        if (words.isEmpty()) return
        var next = Random.nextInt(words.size)
        if (words.size > 1) while (next == index) next = Random.nextInt(words.size)
        index = next
        wordsShown += 1
        outcome = Outcome.NONE
        lastHeard = null
    }

    /** Records one try. Returns true if any of the recognizer's guesses was the word. */
    fun recordAttempt(heard: List<String>): Boolean {
        val word = currentWord ?: return false
        val correct = Pronunciation.matches(word.word, heard)
        attempts += 1
        if (correct) {
            correctAttempts += 1
            if (!solved) wordsCorrect += 1 // a word counts once, however often it's repeated
            outcome = Outcome.CORRECT
        } else if (!solved) {
            outcome = Outcome.WRONG
        }
        lastHeard = heard.firstOrNull()
        return correct
    }

    fun reset() {
        listOf(KEY_SHOWN, KEY_CORRECT, KEY_ATTEMPTS, KEY_CORRECT_ATTEMPTS).forEach { state[it] = 0 }
        nextWord()
    }

    private companion object {
        const val KEY_INDEX = "index"
        const val KEY_SHOWN = "shown"
        const val KEY_CORRECT = "correct"
        const val KEY_ATTEMPTS = "attempts"
        const val KEY_CORRECT_ATTEMPTS = "correct_attempts"
        const val KEY_OUTCOME = "outcome"
        const val KEY_HEARD = "heard"

        fun loadWords(app: Application): List<PracticeWord> {
            val res = app.resources
            val words = res.openRawResource(R.raw.wordlist).bufferedReader().use { it.readLines() }
            val ipa = res.openRawResource(R.raw.pronunciation_list).bufferedReader().use { it.readLines() }
            return Pronunciation.parse(words, ipa)
        }
    }
}
