package id.laukpauk.data.model.push

import com.squareup.moshi.JsonClass

/** Responses of [id.laukpauk.data.remote.PushApi]. */
object PushResponses {
    @JsonClass(generateAdapter = true)
    class NotificationTargetEnvelope {
        var data: NotificationTarget? = null
    }

    @JsonClass(generateAdapter = true)
    class NotificationTarget {
        var id: String? = null
        var fid: String? = null
    }
}
