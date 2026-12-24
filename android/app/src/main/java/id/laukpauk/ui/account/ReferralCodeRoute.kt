package id.laukpauk.ui.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.util.Currency

/** The user's referral code, copy and share. */
@Composable
fun ScreenHost.ReferralCodeRoute() {
    val viewModel = viewModel { ReferralCodeViewModel(container.userRepository, container.settingRepository) }
    val setting by viewModel.setting.state.collectAsStateWithLifecycle()
    val user by viewModel.user.state.collectAsStateWithLifecycle()
    ReferralCodeScreen(
        setting,
        user,
        onCopy = this::copy,
        onShare = { share(it, setting.data?.refereePoints ?: 0) },
        onRefresh = viewModel::refresh,
        onBack = this::back,
    )
    RequireSignIn { viewModel.start() }
}

private fun ScreenHost.copy(code: String) {
    activity.getSystemService<ClipboardManager>()?.setPrimaryClip(ClipData.newPlainText("Kode Referal", code))
    snack(getString(R.string.account_referral_copied))
}

/** [refereePoints]: for the friend who uses the code; promised only when there are any. */
private fun ScreenHost.share(user: UserDetail, refereePoints: Long) {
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
    activity.startActivity(Intent.createChooser(send, null))
}

