package softromeda.myconwis

import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import java.util.Locale

/**
 * Writes one feedback message to Firebase Realtime Database under /messages.
 * Field names match what v1 of the app wrote, plus a server timestamp.
 */
object FeedbackSender {

    fun send(input: FeedbackInput, onDone: (success: Boolean) -> Unit) {
        val ref = FirebaseDatabase.getInstance().getReference("messages")
        val id = ref.push().key
        if (id == null) {
            onDone(false)
            return
        }
        val payload = mapOf(
            "id" to id,
            "name" to input.name.trim(),
            "email" to input.email.trim(),
            "xabar" to input.message.trim(),
            "rating" to String.format(Locale.ROOT, "%.1f", input.rating.coerceIn(0f, 5f)),
            "createdAt" to ServerValue.TIMESTAMP,
        )
        ref.child(id).setValue(payload).addOnCompleteListener { onDone(it.isSuccessful) }
    }
}
