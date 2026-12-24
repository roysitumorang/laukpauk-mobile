package id.laukpauk.ui.recipe

import androidx.annotation.StringRes
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.nav.ScreenHost

/** Opens a recipe's Facebook / Instagram link, or says that it isn't valid. */
internal fun ScreenHost.openLink(link: String?, @StringRes invalidMessage: Int) {
    if (!openUrl(link)) {
        snack(getString(invalidMessage))
    }
}
