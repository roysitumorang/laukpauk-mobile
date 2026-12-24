package id.laukpauk.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import id.laukpauk.MainActivity
import id.laukpauk.R

/**
 * Shows push notifications and builds the intent that opens them. The data keys (see MainRouter): the backend's `link`,
 * a resource path such as `/transactions/<id>` (with `id` and `event`); plus `title`, `body` and an optional `image` URL
 * for data-only messages. Every backend push also carries the user's `unread_notifications` (the bell badge); a
 * data-only `"type": "badge"` push carries only that and shows nothing.
 */
object PushNotifications {

    /** A data-only push that only updates the bell badge (a notification read on another device). */
    fun isBadgeOnly(data: Map<String, String>): Boolean = data["type"] == "badge"

    /** The push's `unread_notifications`; null when it has none or it is unreadable. */
    fun unreadNotifications(data: Map<String, String>): Int? =
        data["unread_notifications"]?.trim()?.toIntOrNull()?.coerceAtLeast(0)

    /** Creates the notification channel (API 26+). Safe to call repeatedly. */
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                context.getString(R.string.push_channel_id), context.getString(R.string.push_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            )
            channel.description = context.getString(R.string.push_channel_description)
            context.getSystemService<NotificationManager>()?.createNotificationChannel(channel)
        }
    }

    /** The intent MainRouter routes: MainActivity with the message data as String extras. */
    fun openIntent(context: Context, data: Map<String, String>): Intent =
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .apply { data.forEach { (key, value) -> putExtra(key, value) } }

    /** Posts a notification (no-op when the user disabled notifications or denied POST_NOTIFICATIONS). */
    fun show(context: Context, id: Int, title: String?, body: String?, image: Bitmap?, data: Map<String, String>) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) {
            return
        }
        val open = PendingIntent.getActivity(
            context, id, openIntent(context, data), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val style = if (image == null) {
            NotificationCompat.BigTextStyle().bigText(body)
        } else {
            NotificationCompat.BigPictureStyle().bigPicture(image).setSummaryText(body)
        }
        val notification = NotificationCompat.Builder(context, context.getString(R.string.push_channel_id))
            .setSmallIcon(R.drawable.ic_stat_icon_apps)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(title.orEmpty().ifEmpty { context.getString(R.string.app_name) })
            .setContentText(body)
            .setLargeIcon(image)
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            manager.notify(id, notification)
        } catch (e: SecurityException) {
            Log.w("PushNotifications", "POST_NOTIFICATIONS was taken back meanwhile", e)
        }
    }
}
