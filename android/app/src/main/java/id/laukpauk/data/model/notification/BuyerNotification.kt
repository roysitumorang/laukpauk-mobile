package id.laukpauk.data.model.notification

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * One of the buyer's notifications (`GET buyer/notifications`, `GET buyer/notifications/:id`): an order
 * update, or a message a seller wrote to the buyer. [link] is the backend's app-neutral resource path of
 * what it is about, e.g. `/transactions/<id>`.
 */
@JsonClass(generateAdapter = true)
class BuyerNotification {
    @JvmField var id: String? = null
    @Json(name = "notification_type") @JvmField var notificationType: String? = null
    @JvmField var subject: String? = null
    @JvmField var body: String? = null
    /** Full URL of its picture (`photo_url`); null when it has none. */
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @JvmField var params: Map<String, String?>? = null
    @Json(name = "created_at") @JvmField var createdAt: String? = null
    @Json(name = "read_at") @JvmField var readAt: String? = null

    val isRead: Boolean
        get() = readAt != null

    /** The resource path it opens (e.g. `/transactions/<id>`); null when it opens only its own detail. */
    fun link(): String? = params?.get("link")

    @JsonClass(generateAdapter = true)
    class Envelope {
        @JvmField var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var links: Links? = null
        @JvmField var rows: List<BuyerNotification?>? = null
    }

    /** `next` is the full URL of the next page; empty on the last one. */
    @JsonClass(generateAdapter = true)
    class Links {
        @JvmField var next: String? = null
    }

    @JsonClass(generateAdapter = true)
    class Single {
        @JvmField var data: BuyerNotification? = null
    }

    /** `PUT buyer/notifications/read`: how many it marked read. */
    @JsonClass(generateAdapter = true)
    class ReadAll {
        @JvmField var data: Count? = null
    }

    @JsonClass(generateAdapter = true)
    class Count {
        @JvmField var read: Long = 0
    }
}
