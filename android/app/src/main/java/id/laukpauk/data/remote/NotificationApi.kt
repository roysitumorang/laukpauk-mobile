package id.laukpauk.data.remote;

import id.laukpauk.data.model.notification.BuyerNotification;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/**
 * The buyer's notifications (JSON; ApiClient adds the auth and version headers). The unread count is the profile's
 * {@code unread_notifications} ({@code GET buyer/users/me}).
 */
public interface NotificationApi {

    /** The buyer's notifications, newest first, {@code limit} per page. */
    @GET("buyer/notifications")
    Call<BuyerNotification.Envelope> notifications(@Query("limit") int limit);

    /** A next page: {@code data.links.next} of the previous page, a full URL. */
    @GET
    Call<BuyerNotification.Envelope> notificationsPage(@Url String next);

    /** One notification; the backend marks it read. */
    @GET("buyer/notifications/{id}")
    Call<BuyerNotification.Single> notification(@Path("id") String id);

    /** Marks all of the buyer's notifications read. */
    @PUT("buyer/notifications/read")
    Call<BuyerNotification.ReadAll> readAll();
}
