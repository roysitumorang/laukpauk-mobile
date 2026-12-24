package id.laukpauk.ui.voucher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.VoucherRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One voucher and whether it is the voucher currently chosen for checkout. */
class DetailVoucherViewModel(private val repository: VoucherRepository, private val voucherId: String) : ViewModel() {

    private val _isUsed = MutableStateFlow(false)
    val isUsed: StateFlow<Boolean> = _isUsed.asStateFlow()

    val voucher = Reloader(viewModelScope) {
        _isUsed.value = repository.usedVoucherId() == voucherId
        repository.getVoucherDetail(voucherId)
    }

    /** "Gunakan Voucher" / "Batal Gunakan Voucher". Returns true when the voucher is now in use. */
    fun toggle(): Boolean {
        val nowUsed = !isUsed.value
        if (nowUsed) {
            repository.useVoucher(voucherId)
        } else {
            repository.clearUsedVoucher()
        }
        voucher.load()
        return nowUsed
    }
}
