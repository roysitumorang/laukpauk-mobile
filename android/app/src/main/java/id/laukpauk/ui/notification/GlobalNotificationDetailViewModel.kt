package id.laukpauk.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.Resource
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Loads one notification once (the backend marks it read); kept across rotation. */
class GlobalNotificationDetailViewModel(repository: NotificationRepository, notificationId: String?) : ViewModel() {

    private val _notification = MutableStateFlow(Resource.loading<BuyerNotification>())
    val notification: StateFlow<Resource<BuyerNotification>> = _notification.asStateFlow()

    init {
        viewModelScope.launch { _notification.value = repository.open(notificationId) }
    }
}
