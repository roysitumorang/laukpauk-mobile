package id.laukpauk.data.model.event;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

/**
 * Event {@code transaction} of {@code GET buyer/events}: one of the buyer's orders changed. {@code event} is what
 * happened ({@code paid}, {@code processed}, {@code shipped}, {@code completed}, {@code cancelled}, ...).
 */
public final class TransactionEvent {

    @Nullable public String id;
    @Nullable public String event;
    @Json(name = "unread_notifications") public long unreadNotifications;
}
