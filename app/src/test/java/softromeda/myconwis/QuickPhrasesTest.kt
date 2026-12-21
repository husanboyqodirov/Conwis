package softromeda.myconwis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickPhrasesTest {

    @Test
    fun addPutsNewPhraseFirstAndTidiesSpaces() {
        val result = QuickPhrases.add(listOf("Yes", "No"), "  Thank   you  ")
        assertEquals(listOf("Thank you", "Yes", "No"), result)
    }

    @Test
    fun addingAnExistingPhraseMovesItToTheFront() {
        assertEquals(listOf("no", "Yes"), QuickPhrases.add(listOf("Yes", "No"), "no"))
    }

    @Test
    fun blankPhraseIsIgnored() {
        val list = listOf("Yes")
        assertEquals(list, QuickPhrases.add(list, "   "))
    }

    @Test
    fun listAndPhraseLengthAreCapped() {
        val many = (1..QuickPhrases.MAX_PHRASES).map { "phrase $it" }
        val result = QuickPhrases.add(many, "x".repeat(QuickPhrases.MAX_LENGTH + 50))
        assertEquals(QuickPhrases.MAX_PHRASES, result.size)
        assertEquals(QuickPhrases.MAX_LENGTH, result.first().length)
    }

    @Test
    fun removeDeletesOnlyThatPhrase() {
        assertEquals(listOf("Yes"), QuickPhrases.remove(listOf("Yes", "No"), "No"))
    }

    @Test
    fun encodeAndDecodeRoundTrip() {
        val phrases = listOf("안녕하세요!", "Say \"hi\"", "Line, with comma")
        assertEquals(phrases, QuickPhrases.decode(QuickPhrases.encode(phrases)))
    }

    @Test
    fun unreadableSavedValueMeansNothingSaved() {
        assertNull(QuickPhrases.decode(null))
        assertNull(QuickPhrases.decode("not json"))
    }

    @Test
    fun everyLanguageHasDefaults() {
        SpeechLanguage.entries.forEach { assertTrue(QuickPhrases.defaults(it).isNotEmpty()) }
    }
}
