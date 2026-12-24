package id.laukpauk.data.model.home

/** Cheapest price of a product tile: `lowest_selling_price` of `GET buyer/products`. */
class LowestPrice {
    @JvmField var discount: Long = 0
    @JvmField var price: Long = 0
    @JvmField var netPrice: Long = 0

    /** Discount in percent of the gross price (0 when none). */
    fun discountPercentage(): Double = if (price <= 0) 0.0 else discount.toDouble() / price * 100
}
