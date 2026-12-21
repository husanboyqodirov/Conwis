package softromeda.myconwis

/** How live captions are added to the text the person already has. */
object Captions {
    /** Puts [addition] on a new line after [base]. */
    fun join(base: String, addition: String): String {
        val add = addition.trim()
        if (add.isEmpty()) return base
        val start = base.trimEnd()
        return if (start.isEmpty()) add else "$start\n$add"
    }
}
