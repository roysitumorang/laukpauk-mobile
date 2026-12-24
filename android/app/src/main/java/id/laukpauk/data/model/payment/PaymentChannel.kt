package id.laukpauk.data.model.payment

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A payment channel of `GET buyer/payment_channels` (`data[]`). */
@JsonClass(generateAdapter = true)
class PaymentChannel {
    var id: String? = null
    /** e.g. "BCA Virtual Account". */
    var name: String? = null
    /** e.g. "BCA_VIRTUAL_ACCOUNT". */
    @Json(name = "channel_code") var channelCode: String? = null
}
