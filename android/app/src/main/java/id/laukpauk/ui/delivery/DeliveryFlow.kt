package id.laukpauk.ui.delivery

import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.laukpauk.R
import id.laukpauk.data.repository.DeliveryRepository
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/**
 * Asks the delivery address (the buyer's addresses, or a new / edited one from the detected location) then the schedule
 * (the current delivery plan); [onDone] gets whether a selection was saved, only while this screen is still shown.
 * Checkout is the only place that needs both. They need a signed-in buyer: signed out, the Login screen opens instead
 * and nothing is asked.
 *
 * The dialogs are shown by [DeliveryFlowDialogs], their state is in [DeliveryFlowViewModel]; `DeliveryRepository` keeps
 * the selection.
 */
internal fun ScreenHost.askDelivery(onDone: (isSaved: Boolean) -> Unit = {}) {
    if (!isSignedIn) {
        open(Screen.Login)
        return
    }
    DeliveryFlowViewModel.of(activity).begin { isSaved ->
        if (isShown) {
            onDone(isSaved)
        }
    }
}

/** The header's address pill: "Ubah" clears the selection and asks again, "Reset" also empties the cart. */
internal fun ScreenHost.changeDelivery() {
    val address = container.deliveryRepository.current().address ?: DeliveryRepository.DEFAULT_ADDRESS
    MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.delivery_address_title)
        .setMessage(getString(R.string.delivery_change_subtitle).trim() + "\n\n" + address)
        .setCancelable(false)
        .setNeutralButton(R.string.delivery_close, null)
        .setNegativeButton(R.string.delivery_change_reset) { _, _ ->
            container.cartRepository.clearTransactionSession { container.deliveryRepository.reload() }
        }
        .setPositiveButton(R.string.delivery_change_edit) { _, _ ->
            container.deliveryRepository.clear()
            askDelivery()
        }
        .show()
}
