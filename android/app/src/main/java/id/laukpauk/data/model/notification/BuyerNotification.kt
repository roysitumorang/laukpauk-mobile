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
    var id: String? = null
    @Json(name = "notification_type") var notificationType: String? = null
    var subject: String? = null
    var body: String? = null
    /** Full URL of its picture (`photo_url`); null when it has none. */
    @Json(name = "photo_url") var photo: String? = null
    var params: Map<String, String?>? = null
    @Json(name = "created_at") var createdAt: String? = null
    @Json(name = "read_at") var readAt: String? = null

    val isRead: Boolean
        get() = readAt != null

    /** The resource path it opens (e.g. `/transactions/<id>`); null when it opens only its own detail. */
    fun link(): String? = params?.get("link")

    @JsonClass(generateAdapter = true)
    class Envelope {
        var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        var links: Links? = null
        var rows: List<BuyerNotification?>? = null
    }

    /** `next` is the full URL of the next page; empty on the last one. */
    @JsonClass(generateAdapter = true)
    class Links {
        var next: String? = null
    }

    @JsonClass(generateAdapter = true)
    class Single {
        var data: BuyerNotification? = null
    }

    /** `PUT buyer/notifications/read`: how many it marked read. */
    @JsonClass(generateAdapter = true)
    class ReadAll {
        var data: Count? = null
    }

    @JsonClass(generateAdapter = true)
    class Count {
        var read: Long = 0
    }
}
