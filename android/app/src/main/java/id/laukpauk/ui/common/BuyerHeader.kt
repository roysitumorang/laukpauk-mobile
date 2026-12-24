package id.laukpauk.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.delivery.DeliveryFlow
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme

/** Longer delivery addresses are cut in the header. */
internal const val ADDRESS_MAX = 30

/** The header of a tab screen, with the app's delivery address and counters ([HeaderView] in XML screens). */
@Composable
fun BuyerHeader(screen: Fragment, modifier: Modifier = Modifier) {
    val container = AppContainer.from(screen.requireContext())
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
        onAddress = { DeliveryFlow.change(screen, null) },
        onSearch = { screen.findNavController().navigate(R.id.searchFragment) },
        onCart = { screen.findNavController().navigate(R.id.cartFragment) },
        onNotifications = { screen.findNavController().navigate(R.id.notificationFragment) },
        modifier = modifier,
    )
}

/** Delivery [address] (null: none chosen yet, no row), a search field, and cart and bell buttons with counters. */
@Composable
fun BuyerHeader(
    address: String?,
    cartCount: Int,
    unreadCount: Int,
    onAddress: () -> Unit,
    onSearch: () -> Unit,
    onCart: () -> Unit,
    onNotifications: () -> Unit,
    modifier: Modifier = Modifier,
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
            Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button, onClick = onSearch)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_top_search),
                    null,
                    Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.home_header_search_hint),
                    Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BadgedButton(
                R.drawable.ic_top_cart, stringResource(R.string.home_header_cart), cartCount, onCart,
                Modifier.padding(start = 4.dp),
            )
            BadgedButton(
                R.drawable.ic_top_bell, stringResource(R.string.home_header_notification), unreadCount, onNotifications,
            )
        }
        HorizontalDivider()
    }
}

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
    BuyerHeader("Jl. Kebon Jeruk Raya No. 27, Jakarta Barat", 3, 12, {}, {}, {}, {})
}
