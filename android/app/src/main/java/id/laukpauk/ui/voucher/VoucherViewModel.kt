package id.laukpauk.ui.voucher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.VoucherRepository
import id.laukpauk.ui.common.Reloader

/** The buyer's voucher list. */
class VoucherViewModel(repository: VoucherRepository) : ViewModel() {
    val vouchers = Reloader(viewModelScope) { repository.getVouchers() }
}
