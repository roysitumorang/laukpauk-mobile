package id.laukpauk.ui.voucher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** One voucher's detail, with "Gunakan" / "Batalkan". */
@Composable
fun ScreenHost.DetailVoucherRoute(screen: Screen.VoucherDetail) {
    val viewModel = viewModel { DetailVoucherViewModel(container.voucherRepository, screen.id) }
    val state by viewModel.voucher.state.collectAsStateWithLifecycle()
    val isUsed by viewModel.isUsed.collectAsStateWithLifecycle()
    DetailVoucherScreen(
        state,
        isUsed,
        onToggle = { voucher ->
            val message = if (viewModel.toggle()) R.string.voucher_used_message else R.string.voucher_cancelled_message
            snack(getString(message, voucher.name.orEmpty()))
        },
        onRefresh = viewModel.voucher::refresh,
        onBack = this::back,
    )
    LaunchedEffect(Unit) { viewModel.voucher.load() }
}
