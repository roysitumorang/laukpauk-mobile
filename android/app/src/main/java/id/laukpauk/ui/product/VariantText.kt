package id.laukpauk.ui.product

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import id.laukpauk.R
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.util.Currency

/** The selling price is struck through beside the price. */
internal val BuyerProductVariant.showsStrikePrice: Boolean
    get() = hasDiscount() && price() < sellingPrice

/** "Diskon 10 %" / "Diskon Rp. 2.000", plus "untuk pembelian min. 3" when it starts from a quantity; null without one. */
@Composable
internal fun discountText(variant: BuyerProductVariant): String? {
    if (!variant.hasDiscount()) {
        return null
    }
    val text = if (variant.discountType == BuyerProductVariant.DISCOUNT_PERCENTAGE) {
        stringResource(R.string.product_discount, variant.discountRate.toString())
    } else {
        stringResource(R.string.product_discount_amount, Currency.formatRupiah(variant.discountAmount, 0))
    }
    val minimum = variant.discountMinimumQuantity
    return if (minimum > 1) stringResource(R.string.product_discount_from_quantity, text, minimum) else text
}

internal fun previewVariant(unit: String, price: Long, sale: Long = price) = BuyerProductVariant().apply {
    id = unit
    stockUnit = unit
    sellingPrice = price
    salePrice = sale
    discountType = BuyerProductVariant.DISCOUNT_PERCENTAGE
    discountRate = if (sale < price) 10 else 0
    discountAmount = price - sale
}
