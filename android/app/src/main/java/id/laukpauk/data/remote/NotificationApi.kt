package id.laukpauk.data.remote

import id.laukpauk.data.model.notification.BuyerNotification
import retrofit2.Call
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
    fun notifications(@Query("limit") limit: Int): Call<BuyerNotification.Envelope>

    /** A next page: `data.links.next` of the previous page, a full URL. */
    @GET
    fun notificationsPage(@Url next: String): Call<BuyerNotification.Envelope>

    /** One notification; the backend marks it read. */
    @GET("buyer/notifications/{id}")
    fun notification(@Path("id") id: String): Call<BuyerNotification.Single>

    /** Marks all of the buyer's notifications read. */
    @PUT("buyer/notifications/read")
    fun readAll(): Call<BuyerNotification.ReadAll>
}
