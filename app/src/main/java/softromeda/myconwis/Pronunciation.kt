package softromeda.myconwis

import java.util.Locale

/** One practice word and its IPA spelling. */
data class PracticeWord(val word: String, val ipa: String)

object Pronunciation {

    /** Pairs the word list with the IPA list line by line, skipping blank or unmatched lines. */
    fun parse(words: List<String>, ipa: List<String>): List<PracticeWord> =
        words.zip(ipa)
            .map { (w, p) -> PracticeWord(w.trim(), p.trim()) }
            .filter { it.word.isNotEmpty() }

    /** True if any recognizer alternative is the target word (case, spacing and punctuation ignored). */
    fun matches(target: String, heard: List<String>): Boolean {
        val expected = normalize(target)
        if (expected.isEmpty()) return false
        return heard.any { normalize(it) == expected }
    }

    internal fun normalize(text: String): String =
        text.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
}
