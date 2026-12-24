package id.laukpauk.ui.notification;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.data.repository.NotificationRepository;

/** Loads one notification once (the backend marks it read); kept across rotation. */
public class GlobalNotificationDetailViewModel extends ViewModel {

    private final NotificationRepository repository;
    private LiveData<Resource<BuyerNotification>> detail;

    public GlobalNotificationDetailViewModel(NotificationRepository repository) {
        this.repository = repository;
    }

    public LiveData<Resource<BuyerNotification>> getDetail(String notificationId) {
        if (detail == null) {
            detail = repository.getNotification(notificationId);
        }
        return detail;
    }
}
