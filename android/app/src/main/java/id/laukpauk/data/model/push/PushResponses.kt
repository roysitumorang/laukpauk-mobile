package id.laukpauk.data.model.push

import com.squareup.moshi.JsonClass

/** Responses of [id.laukpauk.data.remote.PushApi]. */
object PushResponses {
    @JsonClass(generateAdapter = true)
    class NotificationTargetEnvelope {
        @JvmField var data: NotificationTarget? = null
    }

    @JsonClass(generateAdapter = true)
    class NotificationTarget {
        @JvmField var id: String? = null
        @JvmField var fid: String? = null
    }
}
