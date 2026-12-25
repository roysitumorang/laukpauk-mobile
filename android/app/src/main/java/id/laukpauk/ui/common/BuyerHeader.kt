package id.laukpauk.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.ui.delivery.changeDelivery
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme

/** Longer delivery addresses are cut in the header. */
internal const val ADDRESS_MAX = 30

/**
 * The header of a tab screen, with the app's delivery address and counters. [search] is its search box: one that opens
 * the product search, or the screen's own [HeaderSearchField].
 */
@Composable
fun BuyerHeader(
    host: ScreenHost,
    modifier: Modifier = Modifier,
    hasButtons: Boolean = true,
    search: @Composable (Modifier) -> Unit = { HeaderSearchButton({ host.open(Screen.Search) }, it) },
) {
    val container = host.container
    val selection by container.deliveryRepository.selection().observeAsState()
    val cartCount by container.cartRepository.cartCount().observeAsState(0)
    val unreadCount by container.notificationRepository.unreadCount().observeAsState(0)
    LaunchedEffect(Unit) {
        container.cartRepository.refreshCartCount()
        container.notificationRepository.refreshUnreadCount()
    }
    BuyerHeader(
        address = selection?.takeIf { it.isSet }?.let { it.address.orEmpty() },
        cartCount = cartCount,
        unreadCount = unreadCount,
        onAddress = { host.changeDelivery() },
        onCart = { host.open(Screen.Cart) },
        onNotifications = { host.open(Screen.Notifications) },
        modifier = modifier,
        hasButtons = hasButtons,
        search = search,
    )
}

/**
 * Delivery [address] (null: none chosen yet, no row), the [search] box, and with [hasButtons] the cart and bell buttons
 * with their counters.
 */
@Composable
fun BuyerHeader(
    address: String?,
    cartCount: Int,
    unreadCount: Int,
    onAddress: () -> Unit,
    onCart: () -> Unit,
    onNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    hasButtons: Boolean = true,
    search: @Composable (Modifier) -> Unit = { HeaderSearchButton({}, it) },
) {
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        if (address != null) {
            Row(
                Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.home_header_deliver_to),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (address.length >= ADDRESS_MAX) {
                        stringResource(R.string.home_address_continue, address.take(ADDRESS_MAX))
                    } else {
                        address
                    },
                    Modifier.weight(1f).padding(start = 4.dp).clickable(role = Role.Button, onClick = onAddress),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            Modifier
                .padding(start = 16.dp, top = 12.dp, end = if (hasButtons) 8.dp else 16.dp, bottom = 12.dp)
                .heightIn(min = 44.dp), // as high as the buttons, also without them
            verticalAlignment = Alignment.CenterVertically,
        ) {
            search(Modifier.weight(1f))
            if (hasButtons) {
                BadgedButton(
                    R.drawable.ic_top_cart, stringResource(R.string.home_header_cart), cartCount, onCart,
                    Modifier.padding(start = 4.dp),
                )
                BadgedButton(
                    R.drawable.ic_top_bell, stringResource(R.string.home_header_notification), unreadCount, onNotifications,
                )
            }
        }
        HorizontalDivider()
    }
}

/** Looks like a search field and opens the product search. */
@Composable
internal fun HeaderSearchButton(onClick: () -> Unit, modifier: Modifier) {
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier.height(40.dp).clip(shape).border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderSearchIcon(null)
        HeaderSearchHint(stringResource(R.string.home_header_search_hint))
    }
}

/**
 * A search field that looks the same, for a screen that searches its own list. The keyboard's search key and the icon
 * close the keyboard and call [onSearch]; the clear button calls it with "".
 */
@Composable
fun HeaderSearchField(state: TextFieldState, hint: String, onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.medium
    val focus = LocalFocusManager.current
    val search = {
        focus.clearFocus()
        onSearch(state.text.toString())
    }
    BasicTextField(
        state,
        modifier,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { search() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = { field ->
            Row(
                Modifier.height(40.dp).clip(shape).border(1.dp, MaterialTheme.colorScheme.outline, shape),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderSearchIcon(stringResource(R.string.search), Modifier.clickable(role = Role.Button, onClick = search))
                Box(Modifier.weight(1f).padding(end = 12.dp), Alignment.CenterStart) {
                    if (state.text.isEmpty()) {
                        HeaderSearchHint(hint)
                    }
                    field()
                }
                if (state.text.isNotEmpty()) {
                    IconButton({ state.clearText(); onSearch("") }, Modifier.size(40.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close), stringResource(R.string.search_clear), Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun HeaderSearchIcon(label: String?, modifier: Modifier = Modifier) = Icon(
    painterResource(R.drawable.ic_top_search),
    label,
    modifier.fillMaxHeight().padding(start = 12.dp, end = 8.dp).size(18.dp),
    tint = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun HeaderSearchHint(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

/** An icon with a red counter in its corner; none when there is nothing to count. */
@Composable
private fun BadgedButton(
    @DrawableRes icon: Int,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(44.dp)) {
        IconButton(onClick, Modifier.size(44.dp)) {
            Icon(painterResource(icon), label, Modifier.size(24.dp))
        }
        if (count > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp)
                    .defaultMinSize(minWidth = 18.dp)
                    .height(18.dp)
                    .background(LaukpaukColors.Badge, RoundedCornerShape(9.dp))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (count >= 10) stringResource(R.string.home_badge_9plus) else count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BuyerHeaderPreview() = LaukpaukTheme {
    BuyerHeader("Jl. Kebon Jeruk Raya No. 27, Jakarta Barat", 3, 12, {}, {}, {})
}
