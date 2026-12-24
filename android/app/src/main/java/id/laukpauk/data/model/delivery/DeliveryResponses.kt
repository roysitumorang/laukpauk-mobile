package id.laukpauk.data.model.delivery

import com.squareup.moshi.JsonClass

/** Response wrappers of the delivery endpoints, including the backend's geocoding / place search. */
object DeliveryResponses {
    /** `GET buyer/delivery_plans/now`: the backend envelope; the plan is in `data`. */
    @JsonClass(generateAdapter = true)
    class PlanNow {
        @JvmField var data: DeliveryPlan? = null
    }

    /** `GET buyer/geocode`: the address at a point, "" when unknown. */
    @JsonClass(generateAdapter = true)
    class Geocode {
        @JvmField var data: GeocodeData? = null
    }

    @JsonClass(generateAdapter = true)
    class GeocodeData {
        @JvmField var address: String? = null
    }

    /** `GET buyer/places`: up to 10 places matching the query. */
    @JsonClass(generateAdapter = true)
    class PlaceSearch {
        @JvmField var data: List<PlaceResult?>? = null
    }

    /** Coordinates are decimal strings (`"-6.1659849"`), like a delivery address's. */
    @JsonClass(generateAdapter = true)
    class PlaceResult {
        @JvmField var name: String? = null
        @JvmField var address: String? = null
        @JvmField var latitude: String? = null
        @JvmField var longitude: String? = null
    }
}
