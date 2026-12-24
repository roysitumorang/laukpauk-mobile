package id.laukpauk.ui.account

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.startup.MainRouter

/** Wallet history. Argument: `walletType` ([MainRouter.WALLET_TYPE_DISCOUNT] opens the discounts). */
class WalletHistoryFragment : Fragment() {

    private val viewModel: WalletHistoryViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        // referral points are in the points history now: a referral link opens all
        val isDiscount = requireArguments().getString("walletType").equals(MainRouter.WALLET_TYPE_DISCOUNT, ignoreCase = true)
        val tab = if (isDiscount) WalletHistoryViewModel.TAB_DEDUCTIONS else 0
        ViewModelFactory.of { WalletHistoryViewModel(c.userRepository, c.settingRepository, tab) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val history = viewModel.history
            val tab by history.tab.collectAsStateWithLifecycle()
            val state by history.rows.state.collectAsStateWithLifecycle()
            val payout by viewModel.payout.collectAsStateWithLifecycle()
            WalletHistoryScreen(
                tab, state, payout, history::select, viewModel::openForm, history.rows::refresh, history::loadMore,
                onBack = { findNavController().navigateUp() },
            )
            payout.form?.let { PayoutDialog(it, payout.minimum, viewModel::send, viewModel::closeForm) }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.messages.collectWhileStarted(viewLifecycleOwner) { Messages.snack(this, getString(it)) }
        AuthGate.require(this) { viewModel.history.rows.start() }
    }
}
