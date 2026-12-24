package id.laukpauk.data.model.delivery

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * The delivery plan of the current transaction window (`GET buyer/delivery_plans/now`, `data`). Only the
 * keys the app uses are declared.
 */
@JsonClass(generateAdapter = true)
class DeliveryPlan {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    /** Go duration of one delivery slot, e.g. "1h0m0s" (0s = a point in time). */
    @Json(name = "delivery_time_interval") @JvmField var deliveryTimeInterval: String? = null
    /** The slot start times (RFC 3339), the options; checkout must send one of them exactly. */
    @Json(name = "delivery_times") @JvmField var deliveryTimes: List<String?>? = null
}
