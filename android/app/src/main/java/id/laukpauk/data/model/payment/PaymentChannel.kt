package id.laukpauk.data.model.payment

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A payment channel of `GET buyer/payment_channels` (`data[]`). */
@JsonClass(generateAdapter = true)
class PaymentChannel {
    @JvmField var id: String? = null
    /** e.g. "BCA Virtual Account". */
    @JvmField var name: String? = null
    /** e.g. "BCA_VIRTUAL_ACCOUNT". */
    @Json(name = "channel_code") @JvmField var channelCode: String? = null
}
