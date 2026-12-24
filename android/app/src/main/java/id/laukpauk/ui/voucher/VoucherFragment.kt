package id.laukpauk.ui.voucher

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.composeScreen

/** "Voucher Saya" (signed-in users only), loaded each time it is shown. Argument: `appBarTitle` (optional). */
class VoucherFragment : Fragment() {

    private val viewModel: VoucherViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { VoucherViewModel(c.voucherRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.vouchers.state.collectAsStateWithLifecycle()
            VoucherScreen(
                requireArguments().getString("appBarTitle") ?: stringResource(R.string.voucher_title_default),
                state,
                onOpen = { voucher ->
                    val args = Bundle().apply { putString("voucherId", voucher.id) }
                    findNavController().navigate(R.id.detailVoucherFragment, args)
                },
                onRefresh = viewModel.vouchers::refresh,
                onBack = { findNavController().navigateUp() },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AuthGate.require(this) { viewModel.vouchers.load() }
    }
}
