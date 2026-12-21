package softromeda.myconwis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PronunciationTest {

    @Test
    fun matchIgnoresCaseSpacingAndPunctuation() {
        assertTrue(Pronunciation.matches("abandon", listOf("Abandon.")))
        assertTrue(Pronunciation.matches("widespread", listOf("wide spread")))
        assertTrue(Pronunciation.matches("long-term", listOf("long term")))
    }

    @Test
    fun anyAlternativeCanMatch() {
        assertTrue(Pronunciation.matches("yield", listOf("field", "yield")))
    }

    @Test
    fun wrongOrEmptyDoesNotMatch() {
        assertFalse(Pronunciation.matches("abroad", listOf("a broad way")))
        assertFalse(Pronunciation.matches("abroad", emptyList()))
        assertFalse(Pronunciation.matches("", listOf("")))
    }

    @Test
    fun parsePairsLinesAndSkipsBlanks() {
        val parsed = Pronunciation.parse(listOf("zone", "", " wrap "), listOf("zəʊn", "x", "ræp"))
        assertEquals(listOf(PracticeWord("zone", "zəʊn"), PracticeWord("wrap", "ræp")), parsed)
    }

    @Test
    fun bundledWordListsLineUp() {
        val raw = listOf("src/main/res/raw", "app/src/main/res/raw").map(::File).first { it.isDirectory }
        val words = File(raw, "wordlist.txt").readLines()
        val ipa = File(raw, "pronunciation_list.txt").readLines()
        assertEquals("word and IPA lists must have the same number of lines", words.size, ipa.size)
        assertTrue(Pronunciation.parse(words, ipa).size > 100)
    }

    @Test
    fun koreanWordListsLineUp() {
        val raw = listOf("src/main/res/raw", "app/src/main/res/raw").map(::File).first { it.isDirectory }
        val words = File(raw, "wordlist_ko.txt").readLines()
        val romanized = File(raw, "romanization_ko.txt").readLines()
        assertEquals("Korean word and romanization lists must have the same number of lines", words.size, romanized.size)
        assertTrue(Pronunciation.parse(words, romanized).size >= 50)
    }

    @Test
    fun koreanMatchIgnoresSpacingAndPunctuation() {
        assertTrue(Pronunciation.matches("감사합니다", listOf("감사 합니다.")))
        assertFalse(Pronunciation.matches("학교", listOf("학생")))
    }
}
