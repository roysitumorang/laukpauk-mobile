package id.laukpauk.data.model.product

/** Cheapest price of a product in the grid: `lowest_selling_price` of `GET buyer/products`. */
class LowestPrice {
    @JvmField var price: Int = 0
    @JvmField var discount: Int = 0
    @JvmField var netPrice: Int = 0

    /** Discount percentage of the gross price (0 when none). */
    fun discountPercentage(): Double = if (price == 0) 0.0 else discount.toDouble() / price * 100

    companion object {
        /** Marker for "this product has no price list". */
        @JvmField
        val NONE = LowestPrice()
    }
}
