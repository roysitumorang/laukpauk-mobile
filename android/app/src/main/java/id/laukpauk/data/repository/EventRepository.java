package id.laukpauk.data.repository;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import id.laukpauk.data.model.event.EventTicket;
import id.laukpauk.data.model.event.TransactionEvent;
import id.laukpauk.data.remote.EventApi;
import id.laukpauk.data.remote.EventStream;

/**
 * The signed-in buyer's event stream ({@code GET buyer/events}), shared by the screens that listen: it is open
 * while at least one listening screen is started, with a ticket from {@code POST buyer/events/ticket}. A dropped
 * stream is opened again with a new ticket, waiting longer after each failure; once it is back the listeners are
 * told to reload, as events may have been missed. The backend ends a stream after 30 minutes, which reopens it
 * the same way.
 */
public class EventRepository extends BaseRepository {

    /** A screen listening for the buyer's events, on the main thread. */
    public interface Listener {
        /** One of the buyer's orders changed: reload it if shown. */
        void onTransaction(@NonNull TransactionEvent event);

        /** The stream came back after a gap: reload what is shown. */
        default void onReconnected() {
        }
    }

    private static final long FIRST_RETRY_MILLIS = 3000;
    private static final long MAX_RETRY_MILLIS = 60000;

    private final EventApi api;
    private final NotificationRepository notificationRepository;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<Listener> listeners = new LinkedHashSet<>();
    private EventStream stream;
    /** counts the streams asked for, so the callbacks of a stream closed meanwhile are ignored */
    private int generation;
    private long retryMillis = FIRST_RETRY_MILLIS;
    /** a stream was open, then dropped: tell the listeners to reload once it is back */
    private boolean dropped;

    public EventRepository(RepositoryDeps deps, NotificationRepository notificationRepository) {
        super(deps);
        this.api = api(EventApi.class);
        this.notificationRepository = notificationRepository;
    }

    /** Listens while owner is started (a fragment's view lifecycle owner), until it is destroyed. */
    public void listen(@NonNull LifecycleOwner owner, @NonNull Listener listener) {
        owner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(@NonNull LifecycleOwner o) {
                add(listener);
            }

            @Override
            public void onStop(@NonNull LifecycleOwner o) {
                remove(listener);
            }

            @Override
            public void onDestroy(@NonNull LifecycleOwner o) {
                o.getLifecycle().removeObserver(this);
            }
        });
    }

    private void add(Listener listener) {
        listeners.add(listener);
        if (stream == null && listeners.size() == 1) {
            retryMillis = FIRST_RETRY_MILLIS;
            dropped = false;
            open();
        }
    }

    private void remove(Listener listener) {
        listeners.remove(listener);
        if (listeners.isEmpty()) {
            close();
        }
    }

    private void close() {
        generation++;
        main.removeCallbacksAndMessages(null);
        if (stream != null) {
            stream.close();
            stream = null;
        }
    }

    private void open() {
        if (listeners.isEmpty() || authToken().isEmpty()) {
            return;
        }
        int asked = ++generation;
        enqueue(api.buyerTicket(), body -> body == null || body.data == null ? null : body.data.ticket, r -> {
            if (asked != generation) {
                return;
            }
            // 401: signed out meanwhile; the next listening screen tries again
            if (r.code == 401 || r.code == 403) {
                return;
            }
            if (!r.isSuccess() || r.data == null || r.data.isEmpty()) {
                retry();
                return;
            }
            stream = EventStream.open(deps.apiClient.okHttp(), "/v1/buyer/events?ticket=" + Uri.encode(r.data),
                    new EventStream.Listener() {
                        @Override
                        public void onEvent(@NonNull String name, @NonNull String data) {
                            if (asked != generation || !"transaction".equals(name)) {
                                return;
                            }
                            TransactionEvent event = deps.apiClient.fromJson(data, TransactionEvent.class);
                            if (event == null || event.id == null) {
                                return;
                            }
                            notificationRepository.setUnreadCount((int) event.unreadNotifications);
                            for (Listener listener : new ArrayList<>(listeners)) {
                                listener.onTransaction(event);
                            }
                        }

                        @Override
                        public void onLive(boolean live) {
                            if (asked != generation) {
                                return;
                            }
                            if (live) {
                                retryMillis = FIRST_RETRY_MILLIS;
                                if (dropped) {
                                    dropped = false;
                                    for (Listener listener : new ArrayList<>(listeners)) {
                                        listener.onReconnected();
                                    }
                                }
                                return;
                            }
                            dropped = true;
                            stream = null;
                            retry();
                        }
                    });
        });
    }

    /** Opens the stream again later, waiting twice as long as last time (at most a minute). */
    private void retry() {
        if (listeners.isEmpty()) {
            return;
        }
        int asked = ++generation;
        main.postDelayed(() -> {
            if (asked == generation) {
                open();
            }
        }, retryMillis);
        retryMillis = Math.min(retryMillis * 2, MAX_RETRY_MILLIS);
    }
}
