package id.laukpauk.ui.common

import androidx.annotation.ColorInt
import androidx.fragment.app.Fragment
import id.laukpauk.MainActivity

/**
 * Colours the area behind the status bar for the current screen. MainActivity resets it to white on every
 * navigation, which suits the white top bars; a screen with another colour at the top calls [tint].
 */
object StatusBar {

    @JvmStatic
    fun tint(fragment: Fragment, @ColorInt color: Int) {
        (fragment.activity as? MainActivity)?.setStatusBarColor(color)
    }
}
