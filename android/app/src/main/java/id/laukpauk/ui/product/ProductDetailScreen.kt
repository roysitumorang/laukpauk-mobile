package id.laukpauk.ui.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.ChoiceChip
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.WeightNotice
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import java.util.Locale

/** One product: square photo, price and name, units, description and other products, with "Beli" in a bar at the bottom. */
@Composable
fun ProductDetailScreen(
    state: LoadState<BuyerProduct>,
    variantId: String?,
    isAdding: Boolean,
    onChoose: (BuyerProductVariant) -> Unit,
    onBuy: (BuyerProductVariant) -> Unit,
    onOpen: (BuyerProduct) -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    val product = state.data
    val variants = product?.variants.orEmpty().filterNotNull()
    val variant = variants.firstOrNull { it.id != null && it.id == variantId } ?: variants.firstOrNull()
    Column(Modifier.fillMaxSize().background(LaukpaukColors.Background)) {
        header()
        RefreshBox(state.isLoading && product == null, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            if (product != null) {
                Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    Photo(product.photo)
                    About(product, variant)
                    Units(variants, variant, onChoose)
                    Description(product.description)
                    OtherProducts(product, onOpen)
                }
            } else if (state.result != null) {
                RefreshableEmptyState(stringResource(R.string.product_detail_not_found))
            }
        }
        if (product?.readyStock == true) {
            HorizontalDivider()
            PrimaryButton(
                stringResource(R.string.product_buy),
                { variant?.let(onBuy) },
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                    .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 12.dp),
                enabled = !isAdding,
            )
        }
    }
}

@Composable
private fun Photo(url: String?) {
    val isDefault = url.isNullOrBlank() || url.lowercase(Locale.ROOT).endsWith("-default.png")
    NetworkImage(
        Images.product(url), null,
        Modifier.fillMaxWidth().aspectRatio(1f).background(LaukpaukColors.BrandTint),
        contentScale = if (isDefault) ContentScale.Fit else ContentScale.Crop,
    )
}

@Composable
private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

@Composable
private fun BlockTitle(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
}

/** The chosen unit's price and discount, the name, the category, and whether it is out of stock. */
@Composable
private fun About(product: BuyerProduct, variant: BuyerProductVariant?) = Block {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (variant != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                Currency.formatRupiah(variant.price(), 0),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            if (variant.showsStrikePrice) {
                Text(
                    Currency.formatRupiah(variant.sellingPrice, 0),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    textDecoration = TextDecoration.LineThrough,
                )
            }
        }
        discountText(variant)?.let {
            Text(
                it, Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    Text(
        product.name.orEmpty().uppercase(Locale.ROOT),
        Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
    )
    val hasCategory = !product.categoryName.isNullOrBlank()
    Text(
        (if (hasCategory) product.categoryName.orEmpty() else stringResource(R.string.product_category_unknown))
            .uppercase(Locale.ROOT),
        Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        fontStyle = if (hasCategory) FontStyle.Normal else FontStyle.Italic,
        color = muted,
    )
    if (!product.readyStock) {
        Text(
            stringResource(R.string.product_out_of_stock),
            Modifier.padding(top = 8.dp)
                .background(LaukpaukColors.DiscountTint, RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    WeightNotice(Modifier.padding(top = 15.dp))
}

/** "Pilihan Satuan": a chip per unit with its price, and the note of the chosen one. */
@Composable
private fun Units(
    variants: List<BuyerProductVariant>,
    selected: BuyerProductVariant?,
    onChoose: (BuyerProductVariant) -> Unit,
) = Block {
    val caption = MaterialTheme.typography.bodySmall
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    BlockTitle(R.string.product_unit_options)
    if (variants.isEmpty()) {
        Text(stringResource(R.string.product_without_price), Modifier.padding(top = 6.dp), style = caption, color = muted)
        return@Block
    }
    FlowRow(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        variants.forEach {
            val price = Currency.formatRupiah(it.price(), 0)
            ChoiceChip(
                stringResource(R.string.product_variant_option, it.stockUnit.orEmpty(), price),
                it == selected,
                { onChoose(it) },
                height = 36.dp,
                shape = MaterialTheme.shapes.small,
            )
        }
    }
    val note = selected?.description.orEmpty().trim()
    if (note.isNotEmpty()) {
        Text(note, Modifier.padding(top = 8.dp), style = caption, color = muted)
    }
}

@Composable
private fun Description(text: String?) = Block {
    val hasText = !text.isNullOrBlank()
    BlockTitle(R.string.product_product_description)
    Text(
        if (hasText) text.orEmpty() else stringResource(R.string.product_description_empty),
        Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.bodySmall,
        fontStyle = if (hasText) FontStyle.Normal else FontStyle.Italic,
        lineHeight = 22.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "Produk Serupa", and "Sering dibeli bersamaan" when there are any. */
@Composable
private fun OtherProducts(product: BuyerProduct, onOpen: (BuyerProduct) -> Unit) {
    val others = product.otherProducts.orEmpty().filterNotNull()
    val together = product.boughtTogether.orEmpty().filterNotNull()
    Block {
        BlockTitle(R.string.product_other_products)
        if (others.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 15.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
                AssetImage("empty.png", null, Modifier.width(75.dp), ContentScale.FillWidth)
                Text(
                    stringResource(R.string.product_other_products_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            ProductTiles(others, onOpen)
        }
    }
    if (together.isNotEmpty()) {
        Block {
            BlockTitle(R.string.product_bought_together)
            ProductTiles(together, onOpen)
        }
    }
}

@Composable
internal fun ProductTiles(products: List<BuyerProduct>, onOpen: (BuyerProduct) -> Unit) {
    LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        items(products) {
            Column(Modifier.width(131.dp).clickable { onOpen(it) }) {
                NetworkImage(
                    Images.product(it.photo), null,
                    Modifier.fillMaxWidth().height(82.dp).clip(MaterialTheme.shapes.medium), small = true,
                )
                Text(
                    it.name.orEmpty(),
                    Modifier.padding(top = 7.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun ProductDetailScreenPreview() = LaukpaukTheme {
    val product = previewProduct().apply { otherProducts = listOf(previewProduct()) }
    ProductDetailScreen(LoadState(Resource.success(product), isLoading = false), null, false, {}, {}, {}, {}) {}
}
