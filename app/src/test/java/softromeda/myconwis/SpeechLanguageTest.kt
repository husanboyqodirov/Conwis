package softromeda.myconwis

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SpeechLanguageTest {

    @Test
    fun readsValuesSavedByVersionOne() {
        assertEquals(SpeechLanguage.KOREAN, SpeechLanguage.fromPref("Korean"))
        assertEquals(SpeechLanguage.ENGLISH_US, SpeechLanguage.fromPref("English (US)"))
    }

    @Test
    fun defaultFollowsPhoneLanguage() {
        assertEquals(SpeechLanguage.KOREAN, SpeechLanguage.fromPref(null, Locale.KOREA))
        assertEquals(SpeechLanguage.ENGLISH_US, SpeechLanguage.fromPref(null, Locale.forLanguageTag("uz-UZ")))
    }
}
