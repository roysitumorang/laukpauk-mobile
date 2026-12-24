package id.laukpauk.ui.recipe

import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.openUrl

/** Opens a recipe's Facebook / Instagram link, or says that it isn't valid. */
internal fun Fragment.openLink(link: String?, @StringRes invalidMessage: Int) {
    if (!openUrl(link)) {
        Messages.snack(this, getString(invalidMessage))
    }
}
