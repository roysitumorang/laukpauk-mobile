package id.laukpauk.ui.delivery

import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.laukpauk.R
import id.laukpauk.data.repository.DeliveryRepository
import id.laukpauk.di.AppContainer

/**
 * The delivery address + schedule flows: asking for them and the header's address pill.
 * Results are stored by [DeliveryRepository], so callers usually just observe `deliveryRepository.selection()`.
 */
object DeliveryFlow {

    fun interface Callback {
        fun onDone(selectionSaved: Boolean)
    }

    /**
     * Asks the delivery address (the buyer's addresses, or a new / edited one from the detected location) then the
     * schedule (the current delivery plan); `onDone(true)` when a selection was saved, only called while [fragment] is
     * still added. Both need a signed-in buyer: signed out, the Login screen opens instead and nothing is asked.
     *
     * The dialogs are shown by [DeliveryFlowDialogs], their state is in [DeliveryFlowViewModel].
     */
    fun ask(fragment: Fragment, onDone: Callback?) {
        val activity = fragment.activity ?: return
        if (!AppContainer.from(activity).addressRepository.isSignedIn) {
            fragment.findNavController().navigate(R.id.loginFragment)
            return
        }
        DeliveryFlowViewModel.of(activity).begin { saved ->
            if (fragment.isAdded) {
                onDone?.onDone(saved)
            }
        }
    }

    /**
     * Checkout is the only place that needs a delivery address and schedule: the (signed-in) buyer picks one from the
     * address list (`GET buyer/delivery_addresses`) or adds / edits one, then a schedule; [onReady] runs when the
     * selection was saved.
     */
    fun ensureForCheckout(fragment: Fragment, onReady: Runnable) = ask(fragment) { if (it) onReady.run() }

    /** The header's address pill: "Ubah" clears the selection and asks again, "Reset" also empties the cart. */
    fun change(fragment: Fragment, onDone: Callback?) {
        if (!fragment.isAdded) {
            return
        }
        val c = AppContainer.from(fragment.requireContext())
        val address = c.deliveryRepository.current().address ?: DeliveryRepository.DEFAULT_ADDRESS
        MaterialAlertDialogBuilder(fragment.requireContext())
            .setTitle(R.string.delivery_address_title)
            .setMessage(fragment.getString(R.string.delivery_change_subtitle).trim() + "\n\n" + address)
            .setCancelable(false)
            .setNeutralButton(R.string.delivery_close, null)
            .setNegativeButton(R.string.delivery_change_reset) { _, _ ->
                c.cartRepository.clearTransactionSession { c.deliveryRepository.reload() }
            }
            .setPositiveButton(R.string.delivery_change_edit) { _, _ ->
                c.deliveryRepository.clear()
                ask(fragment, onDone)
            }
            .show()
    }
}
