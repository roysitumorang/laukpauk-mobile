package id.laukpauk.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Opens a link in the browser or the app it belongs to; false when nothing can open it. */
internal fun Context.openUrl(url: String?): Boolean = !url.isNullOrEmpty() && try {
    startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    true
} catch (e: ActivityNotFoundException) {
    false
} catch (e: SecurityException) {
    false
}
