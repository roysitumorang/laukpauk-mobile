package id.laukpauk.ui.nav

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import id.laukpauk.R
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme

/** The first screens of the bottom navigation. */
private enum class Tab(val screen: Screen, @DrawableRes val icon: Int, @StringRes val label: Int) {
    HOME(Screen.Home, R.drawable.ic_nav_home, R.string.nav_home),
    ORDERS(Screen.Orders(), R.drawable.ic_nav_orders, R.string.nav_order),
    RECIPES(Screen.Recipes, R.drawable.ic_nav_recipes, R.string.nav_recipe),
    PROMOTIONS(Screen.Promotions, R.drawable.ic_nav_promo, R.string.nav_promo),
    ACCOUNT(Screen.Account, R.drawable.ic_nav_account, R.string.nav_account),
}

/** The bottom navigation, on the screens that have it. The tab opened last stays marked on the screens opened from it. */
@Composable
fun BottomBar(nav: NavController) {
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    var last by rememberSaveable { mutableStateOf(Tab.HOME) }
    val selected = Tab.entries.firstOrNull { destination?.hasRoute(it.screen::class) == true } ?: last
    SideEffect { last = selected }
    if (destination?.hasBottomBar == true) {
        BottomBar(selected) { nav.navigate(it.screen) { launchSingleTop = true } }
    }
}

@Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) = Surface(shadowElevation = 8.dp) {
    Row(Modifier.fillMaxWidth().height(56.dp).selectableGroup()) {
        for (tab in Tab.entries) {
            val isSelected = tab == selected
            val colors = MaterialTheme.colorScheme
            Column(
                Modifier.weight(1f).fillMaxHeight().selectable(isSelected, role = Role.Tab) { onSelect(tab) },
                Arrangement.Center,
                Alignment.CenterHorizontally,
            ) {
                val tint = if (isSelected) LaukpaukColors.Brand else colors.onSurfaceVariant
                Icon(painterResource(tab.icon), null, Modifier.size(24.dp), tint)
                Text(
                    stringResource(tab.label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
private fun BottomBarPreview() = LaukpaukTheme { BottomBar(Tab.HOME) {} }
