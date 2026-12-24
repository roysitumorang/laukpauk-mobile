package id.laukpauk.ui.voucher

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
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.composeScreen

/** One voucher's detail, with "Gunakan" / "Batalkan". Argument: `voucherId`. */
class DetailVoucherFragment : Fragment() {

    private val viewModel: DetailVoucherViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val id = requireArguments().getString("voucherId", "")
        ViewModelFactory.of { DetailVoucherViewModel(c.voucherRepository, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.voucher.state.collectAsStateWithLifecycle()
            val isUsed by viewModel.isUsed.collectAsStateWithLifecycle()
            DetailVoucherScreen(
                state,
                isUsed,
                onToggle = ::toggle,
                onRefresh = viewModel.voucher::refresh,
                onBack = { findNavController().navigateUp() },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) = viewModel.voucher.load()

    private fun toggle(voucher: Voucher) {
        val message = if (viewModel.toggle()) R.string.voucher_used_message else R.string.voucher_cancelled_message
        Messages.snack(this, getString(message, voucher.name.orEmpty()))
    }
}
