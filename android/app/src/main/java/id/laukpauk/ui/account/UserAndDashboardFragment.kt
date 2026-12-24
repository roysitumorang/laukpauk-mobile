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
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.NavResults
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen

/** The "Akun" bottom-navigation tab. */
class UserAndDashboardFragment : Fragment() {

    private val viewModel: UserAndDashboardViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { UserAndDashboardViewModel(c.userRepository, c.settingRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
            val user by viewModel.user.state.collectAsStateWithLifecycle()
            val vouchers by viewModel.vouchers.state.collectAsStateWithLifecycle()
            val setting by viewModel.setting.state.collectAsStateWithLifecycle()
            AccountScreen(
                isSignedIn, user, vouchers, setting, ::open, viewModel::refresh, header = { BuyerHeader(this) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.privacyPolicies.collectWhileStarted(viewLifecycleOwner) { openUrlOrTell(it) }
        NavResults.observe<Boolean>(this, AuthGate.LOGIN_RESULT) { if (it) enter() }
        enter()
    }

    private fun enter() = viewModel.enter(AuthGate.isSignedIn(this))

    private fun open(item: AccountItem) {
        val nav = findNavController()
        when (item) {
            AccountItem.LOGIN -> nav.navigate(R.id.loginFragment)
            AccountItem.REGISTER -> nav.navigate(R.id.registerFragment)
            AccountItem.WALLET -> nav.navigate(R.id.walletHistoryFragment)
            AccountItem.VOUCHERS -> nav.navigate(R.id.voucherFragment)
            AccountItem.POINTS -> nav.navigate(R.id.pointsHistoryFragment)
            AccountItem.REFERRAL -> nav.navigate(R.id.referralCodeFragment)
            AccountItem.TODAYS_ORDERS -> nav.navigate(R.id.myOrdersFragment)
            AccountItem.ORDERS ->
                nav.navigate(R.id.myOrdersFragment, Bundle().apply { putInt("transactionStatus", STATUS_PROCESSED) })
            AccountItem.PROFILE -> nav.navigate(R.id.myProfileFragment)
            AccountItem.PRIVACY -> viewModel.openPrivacyPolicy()
            AccountItem.CONTACT -> nav.navigate(R.id.contactUsFragment)
        }
    }

    private companion object {
        /** "Diproses" of Pesanan Saya. */
        const val STATUS_PROCESSED = 4
    }
}
