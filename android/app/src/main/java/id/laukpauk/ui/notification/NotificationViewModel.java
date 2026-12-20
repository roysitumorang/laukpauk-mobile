package id.laukpauk.ui.notification;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.data.repository.PagedList;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.NotificationRepository;

/** State of the Notifikasi screen: the buyer's notifications. Survives rotation. */
public class NotificationViewModel extends ViewModel {

    private final NotificationRepository repository;
    private final MediatorLiveData<Resource<List<BuyerNotification>>> notifications = new MediatorLiveData<>();
    private PagedList<BuyerNotification> source;

    public NotificationViewModel(NotificationRepository repository) {
        this.repository = repository;
    }

    public LiveData<Resource<List<BuyerNotification>>> getNotifications() {
        return notifications;
    }

    /** Loads the list (first open, pull-to-refresh, after reading) and the unread counter. */
    public void load() {
        repository.refreshUnreadCount();
        if (source != null) {
            notifications.removeSource(source.rows());
        }
        source = repository.getNotifications();
        notifications.addSource(source.rows(), notifications::setValue);
    }

    /**
     * Tapping a notification: an unread one is opened on the backend first (which marks it read), then the list and
     * the badge are reloaded. {@code callback} gets the result; the screen then opens its link or its detail.
     */
    public void open(BuyerNotification item, BaseRepository.ResultCallback<BuyerNotification> callback) {
        if (item.isRead()) {
            callback.onResult(Resource.success(item));
            return;
        }
        repository.open(item.id, result -> {
            if (result.isSuccess()) {
                load();
            }
            callback.onResult(result);
        });
    }

    /** "Tandai semua dibaca": marks all read, then reloads the list and the badge. */
    public void readAll(BaseRepository.ResultCallback<Long> callback) {
        repository.readAll(result -> {
            if (result.isSuccess()) {
                load();
            }
            callback.onResult(result);
        });
    }

    /** The next page, when the buyer scrolls to the end of the list. */
    public void loadMore() {
        if (source != null) {
            source.loadMore();
        }
    }
}
