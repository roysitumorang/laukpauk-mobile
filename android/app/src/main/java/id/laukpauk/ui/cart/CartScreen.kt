package id.laukpauk.ui.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.gift.Gift
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.product.ProductTiles
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

class CartActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    /** Gets a product's ID. */
    val onOpen: (String?) -> Unit = {},
    val onOrder: (BuyerCartItem, Boolean) -> Unit = { _, _ -> },
    val onOrderAll: (Boolean) -> Unit = {},
    /** 0 removes the line. */
    val onQuantity: (BuyerCartItem, Long) -> Unit = { _, _ -> },
    /** "" removes the note. */
    val onNote: (BuyerCartItem, String) -> Unit = { _, _ -> },
    val onClear: () -> Unit = {},
    val onShop: () -> Unit = {},
    val onCheckout: () -> Unit = {},
)

private enum class CartDialog { QUANTITY, NOTE, DELETE, CLEAR }

/** The lines, the gift and products bought together, above the bar with the total and Checkout. */
@Composable
fun CartScreen(state: CartUiState, actions: CartActions) {
    var dialog by rememberSaveable { mutableStateOf<CartDialog?>(null) }
    var variantId by rememberSaveable { mutableStateOf<String?>(null) } // the line the dialog is about
    fun ask(about: CartDialog, item: BuyerCartItem? = null) {
        variantId = item?.productVariantId
        dialog = about
    }
    val lines = state.lines
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
        TopBar(stringResource(R.string.cart_title), actions.onBack)
        RefreshBox(lines == null, state.isRefreshing, actions.onRefresh, Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (lines != null && lines.isEmpty()) {
                    item { Empty(actions.onShop, Modifier.fillParentMaxSize()) }
                }
                if (!lines.isNullOrEmpty()) {
                    item { LinesHeader(state, actions.onOrderAll) { ask(CartDialog.CLEAR) } }
                    items(lines, key = { it.item.productVariantId.orEmpty() }) { line ->
                        val item = line.item
                        Line(
                            line,
                            onOpen = { actions.onOpen(item.productId) },
                            onOrder = { actions.onOrder(item, it) },
                            onStep = { if (it < 1) ask(CartDialog.DELETE, item) else actions.onQuantity(item, it) },
                            onAsk = { ask(it, item) },
                        )
                    }
                }
                state.gift?.let { item { GiftRow(it) } }
                if (state.together.isNotEmpty()) {
                    item { Together(state.together) { actions.onOpen(it.id) } }
                }
            }
        }
        if (!lines.isNullOrEmpty()) {
            TotalBar(state, actions.onCheckout)
        }
    }
    val item = lines.orEmpty().firstOrNull { it.item.productVariantId == variantId }?.item
    val close = { dialog = null }
    when (dialog) {
        CartDialog.CLEAR -> ClearDialog(actions.onClear, close)
        CartDialog.DELETE -> item?.let { DeleteDialog(it, { actions.onQuantity(it, 0) }, close) }
        CartDialog.NOTE -> item?.let { NoteDialog(it, { note -> actions.onNote(it, note) }, close) }
        CartDialog.QUANTITY -> item?.let {
            QuantityDialog(it, { quantity -> actions.onQuantity(it, quantity) }, { dialog = CartDialog.DELETE }, close)
        }
        null -> Unit
    }
}

@Composable
private fun Empty(onShop: () -> Unit, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(56.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        AssetImage("empty-cart.png", null, Modifier.width(280.dp), ContentScale.FillWidth)
        PrimaryButton(stringResource(R.string.cart_shop), onShop)
    }

@Composable
private fun LinesHeader(state: CartUiState, onOrderAll: (Boolean) -> Unit, onClear: () -> Unit) = Surface {
    Column {
        Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).toggleable(state.isAllOrdered, enabled = state.canOrder, role = Role.Checkbox, onValueChange = onOrderAll)
                    .height(48.dp),
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically,
            ) {
                Checkbox(state.isAllOrdered, null, enabled = state.canOrder)
                Text(
                    stringResource(R.string.cart_select_all, state.lines.orEmpty().size),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                )
            }
            TextButton(onClear) {
                Text(
                    stringResource(R.string.cart_clear), fontSize = 13.sp, color = MaterialTheme.colorScheme.error,
                )
            }
        }
        HorizontalDivider()
    }
}

/**
 * Checkbox (ordered or not; out of stock can't be), photo, name, line total, unit price, note, delete and the -/+
 * stepper (tap the number to type it).
 */
@Composable
private fun Line(
    line: CartLine,
    onOpen: () -> Unit,
    onOrder: (Boolean) -> Unit,
    onStep: (Long) -> Unit,
    onAsk: (CartDialog) -> Unit,
) = Surface {
    val item = line.item
    val name = item.productName.orEmpty()
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column {
        Row(Modifier.padding(start = 6.dp, top = 14.dp, end = 8.dp)) {
            Checkbox(
                line.isOrdered, onOrder, Modifier.semantics { contentDescription = name },
                enabled = item.productReadyStock,
            )
            NetworkImage(
                Images.product(item.productPhoto), null,
                Modifier.size(64.dp).clip(MaterialTheme.shapes.small).background(colors.primaryContainer)
                    .clickable(onClick = onOpen),
                small = true,
            )
            Column(Modifier.weight(1f).padding(start = 12.dp), Arrangement.spacedBy(2.dp)) {
                Text(name, Modifier.clickable(onClick = onOpen), style = type.bodyMedium)
                Text(Currency.formatRupiah(item.lineTotal(), 0), style = type.titleSmall)
                Text(
                    stringResource(
                        R.string.cart_unit_price, item.stockUnit.orEmpty(), Currency.formatRupiah(item.unitPrice(), 0),
                    ),
                    style = type.labelSmall, color = colors.onSurfaceVariant,
                )
                if (item.discounted()) {
                    Text(
                        Currency.formatRupiah(item.sellingPrice, 0),
                        style = type.labelSmall, color = colors.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough,
                    )
                }
                if (!item.productReadyStock) {
                    Text(
                        stringResource(R.string.cart_out_of_stock),
                        Modifier.background(colors.errorContainer, MaterialTheme.shapes.extraSmall).padding(horizontal = 6.dp),
                        style = type.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.error,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (item.note.isNullOrBlank()) {
                            Text(
                                stringResource(R.string.cart_add_note),
                                Modifier.clickable(role = Role.Button) { onAsk(CartDialog.NOTE) }.padding(vertical = 8.dp),
                                style = type.bodySmall, fontWeight = FontWeight.Medium, color = colors.primary,
                            )
                        }
                    }
                    IconButton({ onAsk(CartDialog.DELETE) }) {
                        Icon(
                            painterResource(R.drawable.ic_delete), stringResource(R.string.cart_delete_title),
                            Modifier.size(18.dp), colors.onSurfaceVariant,
                        )
                    }
                    Stepper(item.quantity, onStep) { onAsk(CartDialog.QUANTITY) }
                }
            }
        }
        if (!item.note.isNullOrBlank()) {
            Note(item.note.orEmpty().trim()) { onAsk(CartDialog.NOTE) }
        }
        HorizontalDivider(Modifier.padding(top = 14.dp))
    }
}

@Composable
private fun Stepper(quantity: Long, onStep: (Long) -> Unit, onType: () -> Unit) = Surface(
    shape = MaterialTheme.shapes.small, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
) {
    Row(Modifier.height(32.dp)) {
        val type = MaterialTheme.typography
        Step("−", stringResource(R.string.cart_decrease)) { onStep(quantity - 1) }
        Box(
            Modifier.widthIn(min = 28.dp).fillMaxHeight().clickable(
                onClickLabel = stringResource(R.string.cart_quantity), role = Role.Button, onClick = onType,
            ),
            Alignment.Center,
        ) { Text(quantity.toString(), style = type.bodyMedium) }
        Step("+", stringResource(R.string.cart_increase)) { onStep(quantity + 1) }
    }
}

@Composable
private fun Step(sign: String, label: String, onClick: () -> Unit) = Box(
    Modifier.width(32.dp).fillMaxHeight().clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
    Alignment.Center,
) { Text(sign, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary) }

@Composable
private fun Note(note: String, onEdit: () -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.padding(start = 54.dp, top = 10.dp, end = 16.dp).fillMaxWidth()
            .background(colors.surfaceVariant, MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onEdit)
            .padding(horizontal = 15.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.cart_note_title), Modifier.weight(1f), style = type.labelMedium)
            Icon(
                painterResource(R.drawable.ic_edit), stringResource(R.string.cart_edit_title), Modifier.size(13.dp),
                colors.primary,
            )
        }
        Text(note, Modifier.padding(top = 4.dp), style = type.bodySmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun GiftRow(gift: Gift) = Surface(Modifier.padding(top = 8.dp).fillMaxWidth()) {
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        if (gift.photo.isNullOrEmpty()) {
            Image(painterResource(R.drawable.ic_gift), null, Modifier.size(48.dp))
        } else {
            NetworkImage(gift.photo, null, Modifier.size(48.dp))
        }
        Column {
            val type = MaterialTheme.typography
            Text(stringResource(R.string.cart_gift_title), style = type.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(gift.name.orEmpty(), style = type.bodyMedium, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (!gift.description.isNullOrEmpty()) {
                Text(gift.description.orEmpty(), style = type.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Together(products: List<BuyerProduct>, onOpen: (BuyerProduct) -> Unit) =
    Surface(Modifier.padding(vertical = 8.dp).fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(stringResource(R.string.product_bought_together), style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
            ProductTiles(products, onOpen)
        }
    }

/** The ordered lines' total and Checkout, always at hand. */
@Composable
private fun TotalBar(state: CartUiState, onCheckout: () -> Unit) = Surface {
    Column {
        HorizontalDivider()
        Row(
            Modifier.padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.cart_selected_total, state.quantity.toInt()),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    Currency.formatRupiah(state.total, 0),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
            }
            PrimaryButton(
                stringResource(R.string.cart_checkout), onCheckout,
                enabled = state.lines.orEmpty().any { it.isOrdered },
            )
        }
    }
}

internal fun previewCartItem() = BuyerCartItem().apply {
    productVariantId = "v1"
    productName = "Bayam"
    stockUnit = "ikat"
    quantity = 2
    sellingPrice = 5000
    note = "Yang segar"
}

@Preview(showBackground = true, heightDp = 560)
@Composable
private fun CartScreenPreview() = LaukpaukTheme {
    CartScreen(CartUiState(listOf(CartLine(previewCartItem(), true)), Gift().apply { name = "Piring" }), CartActions())
}
