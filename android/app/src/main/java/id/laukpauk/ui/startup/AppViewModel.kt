package id.laukpauk.ui.startup

import androidx.lifecycle.ViewModel
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.install.model.UpdateAvailability
import id.laukpauk.data.local.SessionStore
import id.laukpauk.data.model.delivery.DeliveryPlans
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.data.repository.CartRepository
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the app tells over whichever screen is open: an update in the Play store, and the expired delivery schedule. */
class AppViewModel(private val session: SessionStore, private val cart: CartRepository, updates: AppUpdateManager) :
    ViewModel() {

    private val _hasUpdate = MutableStateFlow(false)
    val hasUpdate: StateFlow<Boolean> = _hasUpdate.asStateFlow()

    private val _isScheduleExpired = MutableStateFlow(false)
    val isScheduleExpired: StateFlow<Boolean> = _isScheduleExpired.asStateFlow()

    private var isPermissionAsked = false

    init {
        // it fails without the Play store: then nothing is told
        updates.appUpdateInfo.addOnSuccessListener { info ->
            _hasUpdate.value = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
        }
    }

    /** "Nanti Saja" or "Update": not asked again until the app is started again. */
    fun closeUpdate() {
        _hasUpdate.value = false
    }

    /** True once: the permission to notify is asked at the first start of the activity, not after a rotation. */
    fun takePermissionRequest(): Boolean = !isPermissionAsked.also { isPermissionAsked = true }

    /**
     * A saved delivery plan option expires when its delivery time starts: then the selection is forgotten.
     * A schedule saved by an older version is not checked: checkout asks for an address and schedule again anyway.
     */
    fun checkSchedule() {
        val time = session.savedDeliveryScheduleMap()?.get(DeliverySchedule.KEY_DELIVERY_TIME) ?: return
        if (!isScheduleExpired.value && DeliveryPlans.isPast(time, ZonedDateTime.now())) {
            cart.clearTransactionSession()
            _isScheduleExpired.value = true
        }
    }

    fun closeExpired() {
        _isScheduleExpired.value = false
    }
}
