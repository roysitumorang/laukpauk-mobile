package id.laukpauk.ui.recipe

import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.model.recipe.BuyerRecipe

/** One ingredient: the recipe item, its product's variants (null while they load) and what the buyer picked. */
data class IngredientRow(
    val index: Int,
    val item: BuyerRecipe.Item,
    val variants: List<BuyerProductVariant>?,
    val selectedVariant: BuyerProductVariant? = null,
    val quantity: Long = item.quantity.coerceAtLeast(1),
    val isSelected: Boolean = false,
) {
    val price: Long
        get() = selectedVariant?.price() ?: 0

    val subTotal: Long
        get() = price * quantity
}
