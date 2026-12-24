package id.laukpauk.push

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import coil3.imageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import id.laukpauk.di.AppContainer
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Receives Firebase Cloud Messaging events.
 * - Messages with a `notification` payload are shown by the system while the app is in the background; tapping one opens
 *   MainActivity with the `data` payload as extras.
 * - Everything else (data-only messages, and any message while the app is in the foreground) is shown here with the same
 *   tap behaviour.
 *
 * Either way the bell badge is set from the push's `unread_notifications` (refreshed from the profile when a push has
 * none). A data-only `"type": "badge"` push (a notification read on another device) only sets the badge.
 */
class PushMessagingService : FirebaseMessagingService() {

    override fun onRegistered(installationId: String) =
        AppContainer.from(this).pushRepository.onRegistered(installationId)

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data.toMap()
        val badge = AppContainer.from(this).notificationRepository
        val unread = PushNotifications.unreadNotifications(data)
        if (unread != null) {
            badge.setUnreadCount(unread)
        } else {
            Handler(Looper.getMainLooper()).post { badge.refreshUnreadCount() }
        }
        if (PushNotifications.isBadgeOnly(data)) {
            return
        }
        val shown = message.notification
        val image = shown?.imageUrl?.toString() ?: data["image"]
        PushNotifications.show(
            this, message.messageId?.hashCode() ?: System.currentTimeMillis().toInt(),
            shown?.title ?: data["title"], shown?.body ?: data["body"], loadImage(image), data,
        )
    }

    /** Waits: onMessageReceived runs on a background thread and may take a few seconds. */
    private fun loadImage(url: String?): Bitmap? {
        if (url.isNullOrEmpty()) {
            return null
        }
        val request = ImageRequest.Builder(this).data(url).allowHardware(false).build()
        val result = runBlocking { withTimeoutOrNull(IMAGE_TIMEOUT_MILLIS) { imageLoader.execute(request) } }
        if (result is ErrorResult) {
            Log.w(TAG, "notification image $url", result.throwable)
        }
        return result?.image?.takeIf { result !is ErrorResult }?.toBitmap()
    }

    private companion object {
        const val TAG = "PushMessagingService"
        const val IMAGE_TIMEOUT_MILLIS = 8000L
    }
}
