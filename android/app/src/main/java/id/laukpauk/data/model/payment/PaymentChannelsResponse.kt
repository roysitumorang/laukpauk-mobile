package id.laukpauk.data.model.payment

import com.squareup.moshi.JsonClass

/** `GET buyer/payment_channels`: the backend envelope; the channels are in `data` (null when none). */
@JsonClass(generateAdapter = true)
class PaymentChannelsResponse {
    @JvmField var data: List<PaymentChannel?>? = null
}
