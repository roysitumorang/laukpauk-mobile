package id.laukpauk.data.model.checkout

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** The saved delivery schedule (SessionStore.KEY_SAVED_SCHEDULE, written by DeliverySchedule's raw map). */
@JsonClass(generateAdapter = true)
class ShippingSchedule {
    var code: String? = null
    var day: String? = null
    var session: String? = null
    @Json(name = "time_range") var timeRange: String? = null
    /** The plan's delivery time, exactly as `GET buyer/delivery_plans/now` sent it. */
    @Json(name = "delivery_time") var deliveryTime: String? = null
}
