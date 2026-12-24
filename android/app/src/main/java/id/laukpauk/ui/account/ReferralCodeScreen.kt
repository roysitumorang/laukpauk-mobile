package id.laukpauk.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** The user's code and what it is worth, unless the referral points are off. */
@Composable
fun ReferralCodeScreen(
    setting: LoadState<BuyerSetting>,
    user: LoadState<UserDetail>,
    onCopy: (String) -> Unit,
    onShare: (UserDetail) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.account_referral_title), onBack)
        RefreshBox(setting.isLoading, setting.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val points = setting.data?.takeIf { it.referralPointsEnabled }
            if (points != null) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 19.dp, vertical = 5.dp)) {
                    Code(user, onCopy, onShare)
                    val worth = Currency.formatRupiah(points.referrerPointsAmount, 0)
                    Explanation(stringResource(R.string.account_referral_explanation1, worth))
                    Explanation(stringResource(R.string.account_referral_explanation2), Modifier.padding(top = 15.dp))
                }
            } else if (setting.result != null) {
                RefreshableEmptyState(stringResource(R.string.account_referral_not_created))
            }
        }
    }
}

@Composable
private fun Code(state: LoadState<UserDetail>, onCopy: (String) -> Unit, onShare: (UserDetail) -> Unit) {
    val type = MaterialTheme.typography
    Column(
        Modifier.fillMaxWidth().padding(vertical = 35.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.account_referral_your_code),
            style = type.headlineSmall, fontSize = 19.sp, fontWeight = FontWeight.Bold,
        )
        val user = state.data
        val codeStyle = type.titleLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em)
        if (user != null) {
            val code = user.referralCode.orEmpty()
            Text(code, style = codeStyle, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
                SecondaryButton(stringResource(R.string.account_referral_copy), { onCopy(code) })
                PrimaryButton(stringResource(R.string.account_referral_share_button), { onShare(user) })
            }
        } else if (state.isLoading) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Text(
                stringResource(R.string.account_referral_unknown),
                style = codeStyle, color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun Explanation(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp)

@Preview(showBackground = true, heightDp = 560)
@Composable
private fun ReferralCodeScreenPreview() = LaukpaukTheme {
    val setting = BuyerSetting().apply {
        referralPointsEnabled = true
        referrerPointsAmount = 20000
    }
    ReferralCodeScreen(
        LoadState(Resource.success(setting), isLoading = false),
        LoadState(Resource.success(previewUser()), isLoading = false),
        {}, {}, {}, {},
    )
}
