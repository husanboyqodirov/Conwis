package softromeda.myconwis

data class FeedbackInput(
    val name: String,
    val email: String,
    val message: String,
    val rating: Float,
)

enum class FeedbackError { NAME_MISSING, NAME_TOO_LONG, EMAIL_INVALID, MESSAGE_MISSING, MESSAGE_TOO_LONG }

/**
 * Client-side checks for the feedback form. The same limits are enforced on the
 * server by firebase/database.rules.json, so keep the two in sync.
 */
object FeedbackValidator {
    const val MAX_NAME = 60
    const val MAX_EMAIL = 100
    const val MAX_MESSAGE = 2000
    const val MIN_INTERVAL_MS = 60_000L

    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun validate(input: FeedbackInput): Set<FeedbackError> = buildSet {
        val name = input.name.trim()
        val email = input.email.trim()
        val message = input.message.trim()
        if (name.isEmpty()) add(FeedbackError.NAME_MISSING)
        if (name.length > MAX_NAME) add(FeedbackError.NAME_TOO_LONG)
        if (email.isNotEmpty() && (email.length > MAX_EMAIL || !EMAIL.matches(email))) {
            add(FeedbackError.EMAIL_INVALID)
        }
        if (message.isEmpty()) add(FeedbackError.MESSAGE_MISSING)
        if (message.length > MAX_MESSAGE) add(FeedbackError.MESSAGE_TOO_LONG)
    }

    /** True if a message was sent less than a minute ago. */
    fun tooSoon(lastSentAt: Long, now: Long): Boolean =
        lastSentAt in 1..now && now - lastSentAt < MIN_INTERVAL_MS
}
