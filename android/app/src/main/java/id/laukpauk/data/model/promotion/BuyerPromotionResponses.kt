package id.laukpauk.data.model.promotion

import com.squareup.moshi.JsonClass

/** Envelope of `GET buyer/promotions/:promo_code`. */
object BuyerPromotionResponses {
    /** The promotion in `data`. */
    @JsonClass(generateAdapter = true)
    class One {
        @JvmField var data: BuyerPromotion? = null
    }

    /** `GET buyer/promotions`: the product promotions running now, in `data`. */
    @JsonClass(generateAdapter = true)
    class Many {
        @JvmField var data: List<BuyerPromotion?>? = null
    }
}
