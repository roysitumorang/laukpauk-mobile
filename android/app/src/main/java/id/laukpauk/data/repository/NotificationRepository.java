package id.laukpauk.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.data.remote.NotificationApi;
import id.laukpauk.data.remote.UserApi;

/**
 * The buyer's notifications ({@code buyer/notifications}): the list, one notification (which marks it read),
 * marking all read, and the unread counter shown as the bell badge in the header, read from the profile's
 * {@code unread_notifications}.
 */
public class NotificationRepository extends BaseRepository {

    private final NotificationApi api;
    private final UserApi userApi;
    private final MutableLiveData<Integer> unreadCount = new MutableLiveData<>(0);

    public NotificationRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(NotificationApi.class);
        this.userApi = api(UserApi.class);
    }

    /** Every page of the buyer's notifications, newest first. */
    public LiveData<Resource<List<BuyerNotification>>> getNotifications() {
        MutableLiveData<Resource<List<BuyerNotification>>> live = new MutableLiveData<>(Resource.loading());
        enqueue(api.notifications(100), body -> body, r -> page(r, new ArrayList<>(), live));
        return live;
    }

    private void page(Resource<BuyerNotification.Envelope> r, List<BuyerNotification> all,
                      MutableLiveData<Resource<List<BuyerNotification>>> live) {
        if (!r.isSuccess()) {
            live.setValue(Resource.error(r.message, r.code));
            return;
        }
        BuyerNotification.Page page = r.data == null ? null : r.data.data;
        if (page != null && page.rows != null) {
            for (BuyerNotification n : page.rows) {
                if (n != null) {
                    all.add(n);
                }
            }
        }
        String next = page == null || page.links == null ? null : page.links.next;
        if (next == null || next.trim().isEmpty() || page.rows == null || page.rows.isEmpty()) {
            live.setValue(Resource.success(all));
            return;
        }
        enqueue(api.notificationsPage(next), body -> body, n -> page(n, all, live));
    }

    /** One notification, marked read by the backend; the badge is reloaded. SUCCESS with null data: not found. */
    public void open(String id, ResultCallback<BuyerNotification> callback) {
        enqueue(api.notification(id), body -> body == null ? null : body.data, r -> {
            if (r.isSuccess()) {
                refreshUnreadCount();
            }
            callback.onResult(r);
        });
    }

    /** One notification (marked read), as LiveData. */
    public LiveData<Resource<BuyerNotification>> getNotification(String id) {
        MutableLiveData<Resource<BuyerNotification>> live = new MutableLiveData<>(Resource.loading());
        open(id, live::setValue);
        return live;
    }

    /** Marks all notifications read; the badge is reloaded. The result is how many were marked. */
    public void readAll(ResultCallback<Long> callback) {
        enqueue(api.readAll(), body -> body == null || body.data == null ? 0L : body.data.read, r -> {
            if (r.isSuccess()) {
                refreshUnreadCount();
            }
            callback.onResult(r);
        });
    }

    /** The unread notifications (0 when signed out). Observed by the header's bell badge. */
    public LiveData<Integer> unreadCount() {
        return unreadCount;
    }

    /** Sets the badge from a push's {@code unread_notifications}; safe from any thread. */
    public void setUnreadCount(int count) {
        unreadCount.postValue(Math.max(0, count));
    }

    /** Reloads {@link #unreadCount()} from the profile's {@code unread_notifications}. Signed out: 0, no request. */
    public void refreshUnreadCount() {
        if (authToken().isEmpty()) {
            unreadCount.setValue(0);
            return;
        }
        enqueue(userApi.me(), body -> body == null || body.data == null ? 0L : body.data.unreadNotifications, r -> {
            if (r.isSuccess() && r.data != null) {
                unreadCount.setValue((int) Math.min(Integer.MAX_VALUE, r.data));
            }
        });
    }
}
