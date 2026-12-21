package softromeda.myconwis

import org.junit.Assert.assertEquals
import org.junit.Test

class CaptionsTest {

    @Test
    fun firstLineHasNoSeparator() {
        assertEquals("Hello", Captions.join("", " Hello "))
    }

    @Test
    fun laterLinesGoOnANewLine() {
        assertEquals("Hello\nHow are you", Captions.join("Hello  ", "How are you"))
    }

    @Test
    fun emptyAdditionLeavesTextAlone() {
        assertEquals("Hello ", Captions.join("Hello ", "  "))
    }
}
