package softromeda.myconwis

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

/** Opens the app's store page, falling back to the web page if no store app is installed. */
fun Context.openStorePage() {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
    val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$packageName".toUri())
    try {
        startActivity(market)
    } catch (_: ActivityNotFoundException) {
        try {
            startActivity(web)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.open_link_failed, Toast.LENGTH_SHORT).show()
        }
    }
}
