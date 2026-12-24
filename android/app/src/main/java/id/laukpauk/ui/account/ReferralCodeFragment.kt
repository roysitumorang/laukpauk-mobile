package id.laukpauk.ui.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.core.content.getSystemService
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.util.Currency

/** The user's referral code, copy and share. */
class ReferralCodeFragment : Fragment() {

    private val viewModel: ReferralCodeViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { ReferralCodeViewModel(c.userRepository, c.settingRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val setting by viewModel.setting.state.collectAsStateWithLifecycle()
            val user by viewModel.user.state.collectAsStateWithLifecycle()
            ReferralCodeScreen(
                setting,
                user,
                onCopy = ::copy,
                onShare = { share(it, setting.data?.refereePoints ?: 0) },
                onRefresh = viewModel::refresh,
                onBack = { findNavController().navigateUp() },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AuthGate.require(this) { viewModel.start() }
    }

    private fun copy(code: String) {
        requireContext().getSystemService<ClipboardManager>()?.setPrimaryClip(ClipData.newPlainText("Kode Referal", code))
        Messages.snack(this, getString(R.string.account_referral_copied))
    }

    /** [refereePoints]: for the friend who uses the code; promised only when there are any. */
    private fun share(user: UserDetail, refereePoints: Long) {
        val text = if (refereePoints > 0) {
            val points = Currency.formatRupiah(refereePoints, 0)
            getString(R.string.account_referral_share, user.name, user.referralCode, points)
        } else {
            getString(R.string.account_referral_share_without_points, user.name, user.referralCode)
        }
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "Kode Referal ${user.referralCode}")
            .putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, null))
    }
}
