package id.laukpauk.ui.recipe

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import id.laukpauk.ui.common.Messages

/** Opens a recipe's Facebook / Instagram link, or says that it isn't valid. */
internal fun Fragment.openLink(link: String?, @StringRes invalidMessage: Int) {
    val opened = !link.isNullOrEmpty() && try {
        startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
    if (!opened) {
        Messages.snack(this, getString(invalidMessage))
    }
}
