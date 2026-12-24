package id.laukpauk.data.model.notification;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;
import java.util.Map;

/**
 * One of the buyer's notifications ({@code GET buyer/notifications}, {@code GET buyer/notifications/:id}): an order
 * update, or a message a seller wrote to the buyer. {@link #link()} is the backend's app-neutral resource path of
 * what it is about, e.g. {@code /transactions/<id>}.
 */
public class BuyerNotification {
    public String id;
    @Json(name = "notification_type")
    public String notificationType;
    public String subject;
    @Nullable public String body;
    /** Full URL of its picture ({@code photo_url}); null when it has none. */
    @Json(name = "photo_url")
    @Nullable public String photo;
    @Nullable public Map<String, String> params;
    @Json(name = "created_at")
    public String createdAt;
    @Json(name = "read_at")
    @Nullable public String readAt;

    public boolean isRead() {
        return readAt != null;
    }

    /** The resource path it opens (e.g. {@code /transactions/<id>}); null when it opens only its own detail. */
    @Nullable
    public String link() {
        return params == null ? null : params.get("link");
    }

    public static class Envelope {
        @Nullable public Page data;
    }

    public static class Page {
        @Nullable public Links links;
        @Nullable public List<BuyerNotification> rows;
    }

    /** {@code next} is the full URL of the next page; empty on the last one. */
    public static class Links {
        @Nullable public String next;
    }

    public static class Single {
        @Nullable public BuyerNotification data;
    }

    /** {@code PUT buyer/notifications/read}: how many it marked read. */
    public static class ReadAll {
        @Nullable public Count data;
    }

    public static class Count {
        public long read;
    }
}
