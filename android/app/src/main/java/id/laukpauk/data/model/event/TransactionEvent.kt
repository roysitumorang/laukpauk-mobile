package id.laukpauk.data.model.event

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Event `transaction` of `GET buyer/events`: one of the buyer's orders changed. `event` is what
 * happened (`paid`, `processed`, `shipped`, `completed`, `cancelled`, ...).
 */
@JsonClass(generateAdapter = true)
class TransactionEvent {
    var id: String? = null
    var event: String? = null
    @Json(name = "unread_notifications") var unreadNotifications: Long = 0
}
