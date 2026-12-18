package softromeda.myconwis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackValidatorTest {

    private fun input(name: String = "Ali", email: String = "", message: String = "Hello") =
        FeedbackInput(name, email, message, rating = 4f)

    @Test
    fun validMessageWithoutEmailPasses() {
        assertEquals(emptySet<FeedbackError>(), FeedbackValidator.validate(input()))
    }

    @Test
    fun validEmailPasses() {
        assertEquals(emptySet<FeedbackError>(), FeedbackValidator.validate(input(email = "ali@example.com")))
    }

    @Test
    fun blankFieldsAreRejected() {
        val errors = FeedbackValidator.validate(input(name = "  ", message = "\n"))
        assertEquals(setOf(FeedbackError.NAME_MISSING, FeedbackError.MESSAGE_MISSING), errors)
    }

    @Test
    fun badEmailIsRejected() {
        listOf("ali", "ali@", "a li@example.com", "ali@example").forEach {
            assertTrue(it, FeedbackError.EMAIL_INVALID in FeedbackValidator.validate(input(email = it)))
        }
    }

    @Test
    fun overlongFieldsAreRejected() {
        val errors = FeedbackValidator.validate(
            input(name = "a".repeat(FeedbackValidator.MAX_NAME + 1), message = "b".repeat(FeedbackValidator.MAX_MESSAGE + 1)),
        )
        assertEquals(setOf(FeedbackError.NAME_TOO_LONG, FeedbackError.MESSAGE_TOO_LONG), errors)
    }

    @Test
    fun rateLimit() {
        assertFalse(FeedbackValidator.tooSoon(lastSentAt = 0L, now = 1_000L))
        assertTrue(FeedbackValidator.tooSoon(lastSentAt = 1_000L, now = 30_000L))
        assertFalse(FeedbackValidator.tooSoon(lastSentAt = 1_000L, now = 61_000L))
        assertFalse("clock moved back", FeedbackValidator.tooSoon(lastSentAt = 90_000L, now = 1_000L))
    }
}
