package id.laukpauk.data.remote

import id.laukpauk.data.model.push.PushResponses
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path

/** Device registration for Firebase Cloud Messaging (JSON; ApiClient adds the auth and version headers). */
interface PushApi {

    /**
     * Links this app instance's Firebase Installation ID to the signed-in buyer: `{"fid": "..."}`.
     * Re-sending the same FID is fine; a FID registered to another user moves to this one.
     */
    @POST("buyer/notification_targets")
    fun saveNotificationTarget(
        @Body body: Map<String, @JvmSuppressWildcards Any?>,
    ): Call<PushResponses.NotificationTargetEnvelope>

    /** Removes this app instance's FID from the signed-in buyer's notification targets (sign-out); answers 204. */
    @DELETE("buyer/notification_targets/{fid}")
    fun deleteNotificationTarget(@Path("fid") fid: String): Call<Void>
}
