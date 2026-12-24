package id.laukpauk.ui.product

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.MenuText
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.SmallButton
import id.laukpauk.ui.common.showSheet
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

private const val MAX_QUANTITY = 10

/**
 * The "Pilihan Satuan" bottom sheet: pick a variant (unit) of a product and a quantity, and add it to the cart
 * (`POST buyer/cart`).
 */
internal object ProductUnitSheet {

    /** [product] is null when it could not be loaded. */
    fun show(fragment: Fragment, product: BuyerProduct?) {
        val cart = AppContainer.from(fragment.requireContext()).cartRepository
        fragment.showSheet { dismiss ->
            var isAdding by remember { mutableStateOf(false) }
            ProductUnitSheetContent(product, isAdding) { variant, quantity ->
                if (!AuthGate.isSignedIn(fragment)) {
                    dismiss()
                    fragment.findNavController().navigate(R.id.loginFragment)
                    return@ProductUnitSheetContent
                }
                isAdding = true
                cart.addVariant(variant.id, quantity) { result ->
                    dismiss()
                    if (fragment.isAdded) {
                        tell(fragment, result.isSuccess, result.message)
                    }
                }
            }
        }
    }

    private fun tell(fragment: Fragment, isAdded: Boolean, reason: String?) {
        if (isAdded) {
            Messages.cartSnack(fragment, fragment.getString(R.string.product_cart_success))
            return
        }
        val message = listOf(fragment.getString(R.string.product_cart_failed), reason.orEmpty().trim())
        val title = fragment.getString(R.string.product_cart)
        Messages.info(fragment, title, message.filter { it.isNotEmpty() }.joinToString("\n"), null)
    }
}

@Composable
private fun ProductUnitSheetContent(
    product: BuyerProduct?,
    isAdding: Boolean,
    onBuy: (BuyerProductVariant, Long) -> Unit,
) {
    val variants = remember(product) { product?.variants.orEmpty().filterNotNull().filter { it.id != null } }
    var selected by remember { mutableStateOf<BuyerProductVariant?>(null) }
    val quantities = remember { mutableStateMapOf<String?, Long>() }
    val quantity = { variant: BuyerProductVariant -> quantities[variant.id] ?: 1L }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 11.dp, vertical = 19.dp)) {
        Column(Modifier.padding(horizontal = 7.5.dp)) {
            Text(
                stringResource(R.string.product_unit_options),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(R.string.product_choose_unit_hint), style = MaterialTheme.typography.labelSmall)
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            About(product, Modifier.weight(1f))
            selected?.let { SmallButton(stringResource(R.string.product_buy), { onBuy(it, quantity(it)) }, enabled = !isAdding) }
        }
        when {
            product != null && !product.readyStock -> Text(
                stringResource(R.string.product_out_of_stock),
                Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.error,
            )
            variants.isEmpty() -> NoUnits()
            else -> Column(Modifier.padding(top = 5.dp)) {
                variants.forEach { variant ->
                    UnitRow(variant, variant == selected, quantity(variant), { selected = variant }) {
                        quantities[variant.id] = it
                        selected = variant
                    }
                }
            }
        }
    }
}

@Composable
private fun About(product: BuyerProduct?, modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 7.5.dp), Arrangement.spacedBy(15.dp), Alignment.CenterVertically) {
        if (product != null) {
            NetworkImage(Images.product(product.photo), null, Modifier.size(56.dp).clip(CircleShape))
            Column {
                Text(
                    product.name.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    product.categoryName.orEmpty().ifBlank { stringResource(R.string.product_category_unknown) },
                    Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A unit with its price (the selling price struck through when discounted), its discount, and a quantity of 1 to 10. */
@Composable
private fun UnitRow(
    variant: BuyerProductVariant,
    isSelected: Boolean,
    quantity: Long,
    onSelect: () -> Unit,
    onQuantity: (Long) -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).heightIn(min = 64.dp).padding(horizontal = 16.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
    ) {
        RadioButton(isSelected, onClick = null)
        Column(Modifier.weight(1f)) {
            Text(variant.stockUnit.orEmpty(), style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp)
            Text(
                buildAnnotatedString {
                    append(Currency.formatRupiah(variant.price(), 0))
                    if (variant.showsStrikePrice) {
                        append("  ")
                        withStyle(SpanStyle(muted, textDecoration = TextDecoration.LineThrough)) {
                            append(Currency.formatRupiah(variant.sellingPrice, 0))
                        }
                    }
                },
                Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            discountText(variant)?.let {
                Text(it, Modifier.padding(top = 2.5.dp), style = MaterialTheme.typography.bodySmall, color = muted)
            }
        }
        MenuText(quantity.toString(), (1L..MAX_QUANTITY).toList(), { it.toString() }, onQuantity)
    }
}

@Composable
private fun NoUnits() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AssetImage("empty.png", null, Modifier.width(94.dp), ContentScale.FillWidth)
        Text(
            stringResource(R.string.product_without_price),
            Modifier.padding(top = 5.dp, bottom = 15.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun previewProduct() = BuyerProduct().apply {
    id = "p1"
    name = "Ayam Kampung"
    categoryName = "Unggas"
    description = "Dipotong pagi ini"
    readyStock = true
    lowestSellingPrice = 36000
    orders30Days = 1200
    variants = listOf(previewVariant("ekor", 40000, 36000), previewVariant("kg", 50000))
}

@Preview(showBackground = true)
@Composable
private fun ProductUnitSheetPreview() = LaukpaukTheme { ProductUnitSheetContent(previewProduct(), false) { _, _ -> } }
