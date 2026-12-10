package id.laukpauk.push;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import id.laukpauk.di.AppContainer;

/**
 * Receives Firebase Cloud Messaging events.
 * <ul>
 *   <li>Messages with a {@code notification} payload are shown by the system while the app is in the
 *       background; tapping one opens MainActivity with the {@code data} payload as extras.</li>
 *   <li>Everything else (data-only messages, and any message while the app is in the foreground) is shown
 *       here with the same tap behaviour.</li>
 * </ul>
 * Either way the bell badge is set from the push's {@code unread_notifications} (refreshed from the profile when a
 * legacy push has none). A data-only {@code "type": "badge"} push (a notification read on another device) only sets
 * the badge.
 */
public class PushMessagingService extends FirebaseMessagingService {

    private static final String TAG = "PushMessagingService";

    @Override
    public void onRegistered(@NonNull String installationId) {
        AppContainer.from(this).pushRepository.onRegistered(installationId);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = new HashMap<>(message.getData());
        final AppContainer c = AppContainer.from(this);
        Integer unread = PushNotifications.unreadNotifications(data);
        if (unread != null) {
            c.notificationRepository.setUnreadCount(unread);
        } else {
            new Handler(Looper.getMainLooper()).post(c.notificationRepository::refreshUnreadCount);
        }
        if (PushNotifications.isBadgeOnly(data)) {
            return;
        }
        RemoteMessage.Notification n = message.getNotification();
        String title = n != null && n.getTitle() != null ? n.getTitle() : first(data, "title", "judul");
        String body = n != null && n.getBody() != null ? n.getBody() : first(data, "body", "pesan", "isi");
        String imageUrl = n != null && n.getImageUrl() != null ? n.getImageUrl().toString() : first(data, "image", "foto");

        PushNotifications.show(this, notificationId(message), title, body, loadImage(imageUrl), data);
    }

    private static int notificationId(RemoteMessage message) {
        String id = message.getMessageId();
        return id != null ? id.hashCode() : (int) (System.currentTimeMillis() & 0x7fffffff);
    }

    @Nullable
    private Bitmap loadImage(@Nullable String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        try {
            // onMessageReceived runs on a background thread and may take a few seconds
            return Glide.with(getApplicationContext()).asBitmap().load(url).submit().get(8, TimeUnit.SECONDS);
        } catch (Exception e) {
            Log.w(TAG, "notification image " + url, e);
            return null;
        }
    }

    @Nullable
    private static String first(Map<String, String> data, String... keys) {
        for (String k : keys) {
            String v = data.get(k);
            if (v != null && !v.isEmpty()) {
                return v;
            }
        }
        return null;
    }
}
