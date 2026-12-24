package id.laukpauk.ui.common

import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import id.laukpauk.R

/** Snackbars and simple dialogs. */
object Messages {

    @JvmStatic
    fun snack(fragment: Fragment, text: CharSequence) {
        val view = fragment.view ?: return
        Snackbar.make(view, text, Snackbar.LENGTH_SHORT).show()
    }

    /** Text + "Lihat Keranjang" action that opens the cart. */
    @JvmStatic
    fun cartSnack(fragment: Fragment, text: CharSequence) {
        val view = fragment.view ?: return
        Snackbar.make(view, text, 2000)
            .setAction(R.string.view_cart) {
                if (fragment.isAdded) {
                    fragment.findNavController().navigate(R.id.cartFragment)
                }
            }
            .show()
    }

    /** Title, message, one OK button. */
    @JvmStatic
    fun info(fragment: Fragment, title: CharSequence?, message: CharSequence?, afterOk: Runnable?) {
        if (!fragment.isAdded) {
            return
        }
        MaterialAlertDialogBuilder(fragment.requireContext())
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton(android.R.string.ok) { _, _ -> afterOk?.run() }
            .show()
    }

    /** Title, message, "Batal" / [yesLabel]. */
    @JvmStatic
    fun confirm(
        fragment: Fragment,
        title: CharSequence?,
        message: CharSequence?,
        yesLabel: CharSequence,
        onYes: Runnable,
    ) {
        if (!fragment.isAdded) {
            return
        }
        MaterialAlertDialogBuilder(fragment.requireContext())
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(yesLabel) { _, _ -> onYes.run() }
            .show()
    }
}
