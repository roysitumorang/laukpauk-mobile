package id.laukpauk.data.model.gift

import com.squareup.moshi.JsonClass

/** The backend envelopes of the gift endpoints. */
object GiftResponses {
    /** `GET buyer/gifts`: the gifts valid now in `data` ([] while gifts are off). */
    @JsonClass(generateAdapter = true)
    class Gifts {
        @JvmField var data: List<Gift?>? = null
    }
}
