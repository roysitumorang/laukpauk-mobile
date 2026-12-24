package id.laukpauk.ui.delivery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import id.laukpauk.R
import id.laukpauk.ui.location.PinGMAPSFragment
import id.laukpauk.ui.theme.LaukpaukTheme

/** Shows the dialogs of [DeliveryFlow.ask] over whichever screen is open. */
object DeliveryFlowHost {

    /** [view] takes no room: the dialogs are windows of their own. */
    @JvmStatic
    fun attach(activity: ComponentActivity, view: ComposeView, nav: NavController) = view.setContent {
        LaukpaukTheme { DeliveryFlowDialogs(DeliveryFlowViewModel.of(activity), nav) }
    }
}

@Composable
private fun DeliveryFlowDialogs(vm: DeliveryFlowViewModel, nav: NavController) {
    val state by vm.state.collectAsStateWithLifecycle()
    when (state.step) {
        DeliveryStep.IDLE, DeliveryStep.GEOCODE, DeliveryStep.SAVING -> Unit
        DeliveryStep.ADDRESS_LOADING -> ProgressDialog(R.string.address_loading)
        DeliveryStep.ADDRESSES ->
            AddressesDialog(state.addresses, vm::chooseAddress, vm::editAddress, vm::addNewAddress, vm::closeAddresses)
        DeliveryStep.ADDRESS_FAILED -> Notice(
            R.string.address_list_title, stringResource(R.string.address_load_failed, state.error.orEmpty()),
            vm::closeAddresses,
        )
        DeliveryStep.DETECT -> DetectLocation(state.isDetecting, vm::detecting, vm::onLocation)
        DeliveryStep.GPS_OFF ->
            Notice(R.string.delivery_laukpauk, stringResource(R.string.delivery_gps_off), vm::cancelForm)
        DeliveryStep.GEOCODE_FAILED -> Notice(
            R.string.delivery_detection_failed_title, stringResource(R.string.delivery_detection_failed), vm::pickOnMap,
        )
        DeliveryStep.CONFIRM ->
            ConfirmDialog(state.place?.address.orEmpty(), vm::openForm, vm::pickOnMap, vm::cancelForm)
        DeliveryStep.PIN -> PickOnMap(vm, nav)
        DeliveryStep.FORM -> AddressFormDialog(state, vm::saveForm, vm::cancelForm)
        DeliveryStep.FORM_SAVING -> ProgressDialog(R.string.address_saving)
        DeliveryStep.SCHEDULE -> ScheduleDialog(
            state.place?.address.orEmpty(), state.schedules, state.selected, vm::select, vm::closeSchedule,
        )
    }
}

/** Opens the map screen and waits until it is closed. */
@Composable
private fun PickOnMap(vm: DeliveryFlowViewModel, nav: NavController) = LaunchedEffect(Unit) {
    if (vm.takePinOpening()) {
        val args = Bundle().apply {
            putString("currentLatitude", vm.state.value.place?.latitude)
            putString("currentLongitude", vm.state.value.place?.longitude)
        }
        nav.navigate(R.id.pinGMAPSFragment, args)
    }
    nav.currentBackStackEntryFlow.collect { entry ->
        vm.onScreen(entry.destination.id == R.id.pinGMAPSFragment) {
            entry.savedStateHandle.remove<String>(PinGMAPSFragment.RESULT_KEY)
        }
    }
}
