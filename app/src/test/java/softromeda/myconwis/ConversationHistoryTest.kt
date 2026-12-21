package softromeda.myconwis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationHistoryTest {

    private fun entry(time: Long, side: Side, text: String) = HistoryEntry(time, side, text)

    @Test
    fun appendTrimsAndKeepsOrder() {
        val list = ConversationHistory.append(listOf(entry(1, Side.THEM, "Hi")), entry(2, Side.ME, "  Hello  "))
        assertEquals(listOf(entry(1, Side.THEM, "Hi"), entry(2, Side.ME, "Hello")), list)
    }

    @Test
    fun sameLineRepeatedQuicklyIsSavedOnce() {
        val first = listOf(entry(1_000, Side.ME, "Hello"))
        assertEquals(first, ConversationHistory.append(first, entry(5_000, Side.ME, "Hello")))
        val later = ConversationHistory.append(first, entry(1_000 + ConversationHistory.REPEAT_WINDOW_MS + 1, Side.ME, "Hello"))
        assertEquals(2, later.size)
    }

    @Test
    fun blankLinesAreNotSaved() {
        assertTrue(ConversationHistory.append(emptyList(), entry(1, Side.ME, " ")).isEmpty())
    }

    @Test
    fun oldestEntriesAreDroppedPastTheLimit() {
        var list = emptyList<HistoryEntry>()
        repeat(ConversationHistory.MAX_ENTRIES + 10) { list = ConversationHistory.append(list, entry(it.toLong() * 100_000, Side.THEM, "line $it")) }
        assertEquals(ConversationHistory.MAX_ENTRIES, list.size)
        assertEquals("line 10", list.first().text)
    }

    @Test
    fun encodeAndDecodeRoundTrip() {
        val list = listOf(entry(1, Side.ME, "안녕하세요"), entry(2, Side.THEM, "Quote \" and\nnew line"))
        assertEquals(list, ConversationHistory.decode(ConversationHistory.encode(list)))
    }

    @Test
    fun brokenDataIsSkipped() {
        assertTrue(ConversationHistory.decode("garbage").isEmpty())
        val decoded = ConversationHistory.decode("""[{"t":1,"s":"ME","x":"ok"},{"t":2,"s":"NOBODY","x":"bad"},{"t":3,"s":"THEM","x":""}]""")
        assertEquals(listOf(entry(1, Side.ME, "ok")), decoded)
    }

    @Test
    fun plainTextLabelsEachLine() {
        val text = ConversationHistory.asPlainText(
            listOf(entry(1, Side.ME, "Hello"), entry(2, Side.THEM, "Hi")),
            formatTime = { "t$it" },
            me = "You",
            them = "They",
        )
        assertEquals("[t1] You: Hello\n[t2] They: Hi", text)
    }
}
