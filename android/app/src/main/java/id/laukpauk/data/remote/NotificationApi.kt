package id.laukpauk.data.remote

import id.laukpauk.data.model.notification.BuyerNotification
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/**
 * The buyer's notifications (JSON; ApiClient adds the auth and version headers). The unread count is the profile's
 * `unread_notifications` (`GET buyer/users/me`).
 */
interface NotificationApi {

    /** The buyer's notifications, newest first, `limit` per page. */
    @GET("buyer/notifications")
    suspend fun notifications(@Query("limit") limit: Int): Response<BuyerNotification.Envelope>

    /** A next page: `data.links.next` of the previous page, a full URL. */
    @GET
    suspend fun notificationsPage(@Url next: String): Response<BuyerNotification.Envelope>

    /** One notification; the backend marks it read. */
    @GET("buyer/notifications/{id}")
    suspend fun notification(@Path("id") id: String): Response<BuyerNotification.Single>

    /** Marks all of the buyer's notifications read. */
    @PUT("buyer/notifications/read")
    suspend fun readAll(): Response<BuyerNotification.ReadAll>
}
