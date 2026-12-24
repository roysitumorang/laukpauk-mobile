package id.laukpauk.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** The history of the wallet; a referral link opens all of it, as the referral points are in the points history now. */
@Composable
fun ScreenHost.WalletHistoryRoute(screen: Screen.WalletHistory) {
    val viewModel = viewModel {
        val tab = if (screen.isDiscounts) WalletHistoryViewModel.TAB_DEDUCTIONS else 0
        WalletHistoryViewModel(container.userRepository, container.settingRepository, tab)
    }
    val history = viewModel.history
    val tab by history.tab.collectAsStateWithLifecycle()
    val state by history.rows.state.collectAsStateWithLifecycle()
    val payout by viewModel.payout.collectAsStateWithLifecycle()
    WalletHistoryScreen(
        tab, state, payout, history::select, viewModel::openForm, history.rows::refresh, history::loadMore,
        onBack = this::back,
    )
    payout.form?.let { PayoutDialog(it, payout.minimum, viewModel::send, viewModel::closeForm) }
    OnEach(viewModel.messages) { snack(getString(it)) }
    RequireSignIn { viewModel.history.rows.start() }
}

