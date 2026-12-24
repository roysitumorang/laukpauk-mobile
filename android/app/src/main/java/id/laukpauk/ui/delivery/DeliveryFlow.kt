package id.laukpauk.ui.delivery

import id.laukpauk.R
import id.laukpauk.data.repository.DeliveryRepository
import id.laukpauk.ui.common.AlertButton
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
    alert(
        getString(R.string.delivery_address_title),
        getString(R.string.delivery_change_subtitle).trim() + "\n\n" + address,
        AlertButton(getString(R.string.delivery_close)),
        AlertButton(getString(R.string.delivery_change_reset)) {
            container.cartRepository.clearTransactionSession()
            container.deliveryRepository.reload()
        },
        AlertButton(getString(R.string.delivery_change_edit)) {
            container.deliveryRepository.clear()
            askDelivery()
        },
    )
}
