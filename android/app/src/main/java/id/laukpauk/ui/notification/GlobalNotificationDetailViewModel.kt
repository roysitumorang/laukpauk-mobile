package id.laukpauk.ui.notification

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import id.laukpauk.data.Resource
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.repository.NotificationRepository

/** Loads one notification once (the backend marks it read); kept across rotation. */
class GlobalNotificationDetailViewModel(repository: NotificationRepository, notificationId: String?) : ViewModel() {

    val notification: LiveData<Resource<BuyerNotification>> = repository.getNotification(notificationId)
}
