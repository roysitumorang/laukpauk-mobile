package id.laukpauk.ui.recipe

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.MenuText
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import java.util.Locale

/** One recipe: photo, links, description, cooking steps, and its ingredients to put in the cart. */
@Composable
fun RecipeDetailScreen(
    detail: LoadState<BuyerRecipe>,
    shopping: ShoppingState,
    onLink: (String?) -> Unit,
    onShare: (BuyerRecipe) -> Unit,
    onPickVariant: (IngredientRow, BuyerProductVariant) -> Unit,
    onPickQuantity: (IngredientRow, Long) -> Unit,
    onToggle: (IngredientRow) -> Unit,
    onShop: () -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        header()
        RefreshBox(detail.isLoading, detail.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val recipe = detail.data
            if (recipe != null) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Photo(recipe, onLink)
                    Column(Modifier.padding(horizontal = 15.dp)) {
                        About(recipe, onLink, onShare)
                        Ingredients(recipe, shopping.rows, onPickVariant, onPickQuantity, onToggle)
                        shopping.total?.let { Total(it, shopping.isSaving, onShop) }
                    }
                }
            } else if (detail.result != null) {
                RefreshableEmptyState(stringResource(R.string.recipe_detail_not_found))
            }
        }
    }
}

@Composable
private fun Photo(recipe: BuyerRecipe, onLink: (String?) -> Unit) {
    Box {
        NetworkImage(Images.recipe(recipe.photo), null, Modifier.fillMaxWidth().height(240.dp))
        Row(Modifier.align(Alignment.BottomStart).padding(15.dp), Arrangement.spacedBy(10.dp)) {
            RoundLink(R.drawable.ic_send, stringResource(R.string.recipe_facebook)) { onLink(recipe.facebookLink) }
            RoundLink(R.drawable.ic_instagram, stringResource(R.string.recipe_instagram)) { onLink(recipe.instagramLink) }
        }
    }
}

@Composable
private fun RoundLink(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Surface(shape = CircleShape, shadowElevation = 10.dp) {
        Box(Modifier.clickable(onClick = onClick).size(30.dp).padding(5.dp)) {
            Icon(painterResource(icon), label, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun About(recipe: BuyerRecipe, onLink: (String?) -> Unit, onShare: (BuyerRecipe) -> Unit) {
    Row(Modifier.padding(vertical = 15.dp), Arrangement.spacedBy(7.5.dp)) {
        SecondaryButton(
            stringResource(R.string.recipe_cooking_method), { onLink(recipe.instagramLink) }, Modifier.weight(1f),
            shape = CircleShape,
        )
        PrimaryButton(stringResource(R.string.recipe_share), { onShare(recipe) }, Modifier.weight(1f), shape = CircleShape)
    }
    Text(
        recipe.name.orEmpty(),
        style = MaterialTheme.typography.bodyLarge,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        recipe.description.orEmpty(),
        Modifier.padding(top = 8.dp, end = 10.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val guides = RecipeDetailViewModel.guidesText(recipe.guides)
    if (guides.isNotEmpty()) {
        Label(R.string.recipe_guides, Modifier.padding(top = 15.dp))
        Text(guides, Modifier.padding(top = 8.dp, end = 10.dp), style = MaterialTheme.typography.bodySmall, lineHeight = 22.sp)
    }
    HorizontalDivider(Modifier.padding(vertical = 15.dp), 0.5.dp, MaterialTheme.colorScheme.primary)
}

@Composable
private fun Label(text: Int, modifier: Modifier = Modifier) {
    Text(stringResource(text), modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun Ingredients(
    recipe: BuyerRecipe,
    rows: List<IngredientRow>,
    onPickVariant: (IngredientRow, BuyerProductVariant) -> Unit,
    onPickQuantity: (IngredientRow, Long) -> Unit,
    onToggle: (IngredientRow) -> Unit,
) {
    Label(R.string.recipe_ingredient)
    if (recipe.items.isNullOrEmpty()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AssetImage("empty.png", null, Modifier.width(112.dp), ContentScale.FillWidth)
            Text(
                stringResource(R.string.recipe_ingredient_empty),
                Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
    Column(Modifier.padding(start = 15.dp, top = 19.dp, end = 15.dp)) {
        val measurer = rememberTextMeasurer()
        val style = itemStyle()
        val widest = rows.maxOfOrNull { measurer.measure("${it.index}.", style).size.width } ?: 0
        val numberWidth = with(LocalDensity.current) { widest.toDp() } + 5.dp // every name starts at the same place
        rows.forEach { row ->
            Ingredient(row, numberWidth, { onPickVariant(row, it) }, { onPickQuantity(row, it) }, { onToggle(row) })
        }
    }
}

/** An ingredient's number and name. */
@Composable
private fun itemStyle() = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)

/** What the recipe needs, then the unit, quantity and cart button; a green box with its price once it is picked. */
@Composable
private fun Ingredient(
    row: IngredientRow,
    numberWidth: Dp,
    onPickVariant: (BuyerProductVariant) -> Unit,
    onPickQuantity: (Long) -> Unit,
    onToggle: () -> Unit,
) {
    val small = MaterialTheme.typography.labelSmall
    val picked = Modifier.background(colorResource(R.color.recipe_item_selected), MaterialTheme.shapes.medium).padding(10.dp)
    Column(Modifier.padding(bottom = 10.dp).then(if (row.isSelected) picked else Modifier)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f)) {
                Text("${row.index}.", Modifier.width(numberWidth), style = itemStyle())
                Text(row.item.productName.orEmpty().uppercase(Locale.ROOT), style = itemStyle())
            }
            Controls(row, onPickVariant, onPickQuantity, onToggle)
        }
        Column(Modifier.padding(start = numberWidth)) {
            Text(required(row.item), style = small)
            if (row.isSelected) {
                val unitPrice = "x ${row.selectedVariant?.stockUnit.orEmpty()} @ ${Currency.formatRupiah(row.price, 0)}"
                Text(
                    stringResource(R.string.recipe_ordered, Currency.formatUnit(row.quantity, unitPrice)),
                    Modifier.padding(top = 5.dp),
                    style = small,
                )
                Text(
                    stringResource(R.string.recipe_sub_total, Currency.formatRupiah(row.subTotal, 0)),
                    Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun Controls(
    row: IngredientRow,
    onPickVariant: (BuyerProductVariant) -> Unit,
    onPickQuantity: (Long) -> Unit,
    onToggle: () -> Unit,
) {
    val variants = row.variants
    when {
        variants == null -> CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp)
        variants.isEmpty() -> Text(
            stringResource(if (row.item.productReadyStock) R.string.recipe_no_unit else R.string.recipe_out_of_stock),
            style = MaterialTheme.typography.labelSmall,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> {
            MenuText(
                row.selectedVariant?.stockUnit.orEmpty(),
                variants,
                { "${it.stockUnit.orEmpty()} - ${Currency.formatRupiah(it.price(), 0)}" },
                onPickVariant,
                title = stringResource(R.string.recipe_choose_unit),
            )
            MenuText(
                stringResource(R.string.recipe_item_count, row.quantity),
                (1..row.item.quantity.coerceAtLeast(10)).toList(),
                { stringResource(R.string.recipe_item_count, it) },
                onPickQuantity,
            )
            val name = row.item.productName.orEmpty()
            Icon(
                painterResource(if (row.isSelected) R.drawable.ic_delete else R.drawable.ic_add_shopping_cart),
                stringResource(if (row.isSelected) R.string.recipe_remove else R.string.recipe_add, name),
                Modifier.clickable(onClick = onToggle).padding(start = 15.dp, top = 5.dp, bottom = 5.dp).size(15.dp),
                tint = with(MaterialTheme.colorScheme) { if (row.isSelected) error else primary },
            )
        }
    }
}

/** "Diperlukan 2 kg" plus the item's note, when it has one. */
@Composable
private fun required(item: BuyerRecipe.Item): String {
    val quantity = Currency.formatUnit(item.quantity, item.productVariantStockUnit.orEmpty()).trim()
    val note = item.note.orEmpty().trim()
    return stringResource(R.string.recipe_required, quantity) + if (note.isEmpty()) "" else " ($note)"
}

@Composable
private fun Total(total: Long, isSaving: Boolean, onShop: () -> Unit) {
    Column(Modifier.padding(start = 15.dp, top = 10.dp, end = 15.dp, bottom = 15.dp)) {
        Row(Modifier.padding(bottom = 15.dp)) {
            Text(stringResource(R.string.recipe_shopping_total), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontSize = 15.sp)
            Text(
                Currency.formatRupiah(total, 0),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        PrimaryButton(stringResource(R.string.recipe_shopping), onShop, Modifier.fillMaxWidth(), enabled = !isSaving)
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun RecipeDetailScreenPreview() = LaukpaukTheme {
    val item = BuyerRecipe.Item().apply {
        productName = "Jagung"
        productReadyStock = true
        productVariantStockUnit = "kg"
        quantity = 2
    }
    val variant = BuyerProductVariant().apply {
        stockUnit = "kg"
        sellingPrice = 12000
    }
    val rows = listOf(
        IngredientRow(1, item, listOf(variant), variant, isSelected = true),
        IngredientRow(2, item, listOf(variant), variant),
    )
    val recipe = previewRecipe().apply { items = listOf(item) }
    RecipeDetailScreen(
        LoadState(Resource.success(recipe), isLoading = false), ShoppingState(rows),
        {}, {}, { _, _ -> }, { _, _ -> }, {}, {}, {},
    ) {}
}
