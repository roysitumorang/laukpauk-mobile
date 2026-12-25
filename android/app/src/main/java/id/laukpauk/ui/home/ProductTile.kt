package id.laukpauk.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.LowestPrice
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import kotlin.math.ceil

/** The lowest price of a product once it is loaded; `Resource` with null data when it has none. */
@Composable
internal fun rememberLowestPrice(productId: String?, prices: PriceSource): Resource<LowestPrice>? {
    var price by remember(productId) { mutableStateOf<Resource<LowestPrice>?>(null) }
    LaunchedEffect(productId) { price = prices.load(productId) }
    return price
}

/** A product with its lowest price from [prices]. */
@Composable
fun ProductTile(product: HomeProduct, prices: PriceSource, onOpen: () -> Unit, modifier: Modifier = Modifier) =
    ProductTile(product, rememberLowestPrice(product.id, prices), onOpen, modifier)

/**
 * The card of a product wherever products are listed, in a row ([ProductRow]) or a grid (`cardRows`): photo, name and
 * [price] (null while it loads). It opens the product, which has "Beli".
 */
@Composable
fun ProductTile(product: HomeProduct, price: Resource<LowestPrice>?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onOpen,
        modifier.padding(horizontal = 2.5.dp, vertical = 5.dp),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.95f).background(LaukpaukColors.BrandTint)) {
            NetworkImage(
                Images.product(product.photo), null, Modifier.fillMaxSize(),
                small = true, contentScale = ContentScale.FillBounds,
            )
            if (product.isInActivePromo) {
                Tag(
                    stringResource(R.string.home_promo),
                    Modifier.align(Alignment.TopStart).padding(5.dp)
                        .background(LaukpaukColors.DiscountTint, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    isImportant = true,
                )
            }
            val percent = price?.data?.discountPercentage() ?: 0.0
            if (percent > 0) {
                Tag(
                    stringResource(R.string.home_saving, Currency.formatUnit(ceil(percent).toLong(), "%")),
                    Modifier.align(Alignment.TopEnd).padding(5.dp)
                        .background(colorResource(R.color.home_amber), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 2.5.dp),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (price == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center).size(30.dp), strokeWidth = 3.dp)
            } else {
                Details(product, price.data)
            }
        }
    }
}

@Composable
private fun Tag(text: String, modifier: Modifier, isImportant: Boolean = false) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        fontWeight = if (isImportant) FontWeight.SemiBold else FontWeight.Normal,
        color = if (isImportant) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun Details(product: HomeProduct, price: LowestPrice?) {
    val small = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 8.dp, top = 6.dp, end = 8.dp, bottom = 8.dp)) {
        Text(
            product.name.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (price != null) {
            Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.product_price_from, Currency.formatRupiah(price.netPrice, 0)),
                    // on one line: this size fits a price below a million in the narrowest tile, a higher one is smaller
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.5.sp, stepSize = 0.5.sp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (price.discountPercentage() > 0) {
                    Text(
                        Currency.formatRupiah(price.price, 0),
                        style = small,
                        color = muted,
                        textDecoration = TextDecoration.LineThrough,
                    )
                }
            }
        }
        if (!product.isStockAvailable || price == null) {
            Text(
                stringResource(if (product.isStockAvailable) R.string.home_without_price else R.string.home_out_of_stock),
                Modifier.padding(top = 2.dp),
                style = small,
                color = with(MaterialTheme.colorScheme) { if (product.isStockAvailable) onSurface else error },
            )
        }
    }
}

internal val PreviewPrices = PriceSource {
    Resource.success(
        LowestPrice().apply {
            price = 50000
            discount = 5000
            netPrice = 45000
        },
    )
}

internal fun previewHomeProduct(name: String = "Ayam Kampung") = HomeProduct().apply {
    id = name
    this.name = name
}

@Preview(showBackground = true)
@Composable
private fun ProductTilePreview() = LaukpaukTheme {
    ProductTile(previewHomeProduct(), PreviewPrices, {}, Modifier.width(131.dp).height(235.dp))
}
