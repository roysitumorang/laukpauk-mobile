package id.laukpauk.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.OnSignedIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** "Diproses" of Pesanan Saya. */
private const val TAB_PROCESSED = 4

/** The "Akun" bottom-navigation tab. */
@Composable
fun ScreenHost.AccountRoute() {
    val viewModel = viewModel { UserAndDashboardViewModel(container.userRepository, container.settingRepository) }
    val hasAccount by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val user by viewModel.user.state.collectAsStateWithLifecycle()
    val vouchers by viewModel.vouchers.state.collectAsStateWithLifecycle()
    val setting by viewModel.setting.state.collectAsStateWithLifecycle()
    AccountScreen(
        hasAccount, user, vouchers, setting, { open(it, viewModel) }, viewModel::refresh, header = { BuyerHeader(this) },
    )
    OnEach(viewModel.privacyPolicies) { openUrlOrTell(it) }
    OnSignedIn { viewModel.enter(isSignedIn) }
    LaunchedEffect(Unit) { viewModel.enter(isSignedIn) }
}

private fun ScreenHost.open(item: AccountItem, viewModel: UserAndDashboardViewModel) {
    when (item) {
        AccountItem.LOGIN -> open(Screen.Login)
        AccountItem.REGISTER -> open(Screen.Register)
        AccountItem.WALLET -> open(Screen.WalletHistory())
        AccountItem.VOUCHERS -> open(Screen.Vouchers())
        AccountItem.POINTS -> open(Screen.PointsHistory)
        AccountItem.REFERRAL -> open(Screen.ReferralCode)
        AccountItem.TODAYS_ORDERS -> open(Screen.Orders())
        AccountItem.ORDERS -> open(Screen.Orders(TAB_PROCESSED))
        AccountItem.PROFILE -> open(Screen.Profile)
        AccountItem.PRIVACY -> viewModel.openPrivacyPolicy()
        AccountItem.CONTACT -> open(Screen.ContactUs)
    }
}

