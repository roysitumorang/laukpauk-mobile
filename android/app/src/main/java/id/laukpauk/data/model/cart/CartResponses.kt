package id.laukpauk.data.model.cart

import com.squareup.moshi.JsonClass

/** Response wrappers of the cart endpoints. */
object CartResponses {
    /** `GET/POST buyer/cart`: the backend envelope; the cart is in `data`. */
    @JsonClass(generateAdapter = true)
    class BuyerCartEnvelope {
        @JvmField var data: BuyerCart? = null
    }
}
