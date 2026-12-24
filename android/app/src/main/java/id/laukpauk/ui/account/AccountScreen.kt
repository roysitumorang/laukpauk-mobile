package id.laukpauk.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** What can be tapped on the Akun tab. */
enum class AccountItem {
    LOGIN, REGISTER, WALLET, VOUCHERS, POINTS, REFERRAL, TODAYS_ORDERS, ORDERS, PROFILE, PRIVACY, CONTACT
}

/** The Akun tab: [header], the user with wallet, vouchers and points, and what can be opened; or "Masuk" / "Daftar". */
@Composable
fun AccountScreen(
    isSignedIn: Boolean,
    user: LoadState<UserDetail>,
    vouchers: LoadState<Long>,
    setting: LoadState<BuyerSetting>,
    onOpen: (AccountItem) -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
        header()
        if (!isSignedIn) {
            SignedOut(onOpen)
            return@Column
        }
        RefreshBox(user.isLoading && user.data == null, user.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val detail = user.data
            if (detail != null) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp), Arrangement.spacedBy(8.dp),
                ) {
                    Profile(detail, vouchers, onOpen)
                    Transactions(onOpen)
                    Menu(setting, onOpen)
                }
            } else if (user.result != null) {
                RefreshableEmptyState(stringResource(R.string.account_data_not_found))
            }
        }
    }
}

@Composable
private fun SignedOut(onOpen: (AccountItem) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        AssetImage("empty.png", null, Modifier.width(112.dp), ContentScale.FillWidth)
        Text(
            stringResource(R.string.account_not_logged_in),
            Modifier.padding(top = 10.dp, bottom = 20.dp),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.account_login), { onOpen(AccountItem.LOGIN) })
            SecondaryButton(stringResource(R.string.account_register), { onOpen(AccountItem.REGISTER) })
        }
    }
}

@Composable
private fun Block(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp).then(modifier),
    content = content,
)

@Composable
private fun Profile(user: UserDetail, vouchers: LoadState<Long>, onOpen: (AccountItem) -> Unit) {
    val type = MaterialTheme.typography
    Block(Modifier.padding(top = 20.dp, bottom = 16.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NetworkImage(
                Images.user(user.photo), null,
                Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            )
            Text(user.name.orEmpty(), Modifier.padding(top = 10.dp), style = type.titleLarge, fontSize = 17.sp)
            Text(
                user.referralCode.orEmpty(),
                Modifier.padding(top = 2.dp, bottom = 15.dp),
                style = type.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp), Arrangement.SpaceEvenly) {
                WalletItem(
                    "icons/buyer/wallet.png", R.string.account_wallet_balance,
                    Currency.formatRupiah(user.walletOrZero(), 0), { onOpen(AccountItem.WALLET) },
                )
                val count = vouchers.data ?: 0L
                WalletItem(
                    "icons/buyer/voucher.png",
                    R.string.account_wallet_voucher,
                    when {
                        vouchers.result == null -> stringResource(R.string.account_fetching_data)
                        count >= 1 -> Currency.formatUnit(count.toLong(), "Voucher")
                        else -> stringResource(R.string.account_no_voucher_yet)
                    },
                    { onOpen(AccountItem.VOUCHERS) },
                )
                WalletItem(
                    "points.png", R.string.account_wallet_points, Currency.formatRupiah(user.pointsOrZero(), 0),
                    { onOpen(AccountItem.POINTS) },
                )
                Row(Modifier.clickable { onOpen(AccountItem.REFERRAL) }) {
                    AssetImage("referral.png", null, Modifier.size(19.dp))
                    Column(Modifier.padding(start = 5.dp)) {
                        WalletLabel(R.string.account_wallet_code)
                        WalletLabel(R.string.account_wallet_referral)
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletItem(icon: String, label: Int, value: String, onClick: () -> Unit) {
    Row(Modifier.clickable(onClick = onClick)) {
        AssetImage(icon, null, Modifier.size(19.dp))
        Column(Modifier.padding(start = 5.dp)) {
            WalletLabel(label)
            Text(
                value,
                Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WalletLabel(text: Int) =
    Text(stringResource(text), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)

@Composable
private fun BlockTitle(text: Int) = Text(
    stringResource(text),
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Transactions(onOpen: (AccountItem) -> Unit) = Block(Modifier.padding(vertical = 14.dp)) {
    BlockTitle(R.string.account_trx_title)
    Row(Modifier.fillMaxWidth().padding(top = 15.dp), Arrangement.SpaceBetween) {
        Shortcut("icons/buyer/todays-shopping.png", R.string.account_today_trx) { onOpen(AccountItem.TODAYS_ORDERS) }
        Shortcut("icons/buyer/shopping-history.png", R.string.account_trx_history) { onOpen(AccountItem.ORDERS) }
        Shortcut("user-icon.png", R.string.account_trx_account) { onOpen(AccountItem.PROFILE) }
    }
}

@Composable
private fun Shortcut(icon: String, label: Int, onClick: () -> Unit) {
    Column(Modifier.width(75.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        AssetImage(icon, null, Modifier.size(34.dp))
        Text(
            stringResource(label), Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Menu(setting: LoadState<BuyerSetting>, onOpen: (AccountItem) -> Unit) =
    Block(Modifier.padding(top = 14.dp, bottom = 8.dp)) {
        BlockTitle(R.string.account_menu_title)
        val points = setting.data?.takeIf { it.referralPointsEnabled }?.referrerPointsAmount?.coerceAtLeast(0) ?: 0
        MenuRow(
            R.string.account_menu_referral,
            if (setting.result == null) {
                null
            } else {
                stringResource(R.string.account_menu_referral_sub, Currency.formatRupiah(points, 0))
            },
        ) { onOpen(AccountItem.REFERRAL) }
        MenuRow(R.string.account_menu_privacy) { onOpen(AccountItem.PRIVACY) }
        MenuRow(R.string.account_menu_contact) { onOpen(AccountItem.CONTACT) }
    }

@Composable
private fun MenuRow(label: Int, note: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.clickable(onClick = onClick).padding(vertical = 6.dp),
        Arrangement.spacedBy(15.dp),
        Alignment.CenterVertically,
    ) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            if (note != null) {
                Text(note, style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }
        Icon(painterResource(R.drawable.ic_arrow_forward_ios), null, Modifier.size(20.dp), muted)
    }
}

internal fun previewUser() = UserDetail().apply {
    name = "Budi Santoso"
    referralCode = "BUDI99"
    wallet = 150000
    points = 2500
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun AccountScreenPreview() = LaukpaukTheme {
    AccountScreen(true, LoadState(Resource.success(previewUser()), isLoading = false), LoadState(), LoadState(), {}, {}) {}
}
