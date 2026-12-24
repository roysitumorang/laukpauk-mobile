package id.laukpauk.data.model.checkout

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** The saved delivery schedule (SessionStore.KEY_SAVED_SCHEDULE, written by DeliverySchedule's raw map). */
@JsonClass(generateAdapter = true)
class ShippingSchedule {
    @JvmField var code: String? = null
    @JvmField var day: String? = null
    @JvmField var session: String? = null
    @Json(name = "time_range") @JvmField var timeRange: String? = null
    /** The plan's delivery time, exactly as `GET buyer/delivery_plans/now` sent it. */
    @Json(name = "delivery_time") @JvmField var deliveryTime: String? = null
}
