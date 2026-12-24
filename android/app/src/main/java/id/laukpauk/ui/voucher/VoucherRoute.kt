package id.laukpauk.ui.voucher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** "Voucher Saya" (signed-in users only), loaded each time it is shown. */
@Composable
fun ScreenHost.VoucherRoute(screen: Screen.Vouchers) {
    val viewModel = viewModel { VoucherViewModel(container.voucherRepository) }
    val state by viewModel.vouchers.state.collectAsStateWithLifecycle()
    VoucherScreen(
        screen.title ?: stringResource(R.string.voucher_title_default),
        state,
        onOpen = { open(Screen.VoucherDetail(it.id.orEmpty())) },
        onRefresh = viewModel.vouchers::refresh,
        onBack = this::back,
    )
    RequireSignIn { viewModel.vouchers.load() }
}

