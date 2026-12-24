package id.laukpauk.ui.orders

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.repository.TransactionRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** A message to show once; [detail] is its %1$s. */
data class OrderMessage(@StringRes val text: Int, val detail: String = "")

/** State of Detail Transaksi: the transaction (`GET buyer/transactions/:id`). */
class TransactionDetailViewModel(private val repository: TransactionRepository, private val transactionId: String) :
    ViewModel() {

    val order = Reloader(viewModelScope) { repository.getBuyerTransaction(transactionId) }.apply { start() }

    private val _isSimulating = MutableStateFlow(false)
    val isSimulating: StateFlow<Boolean> = _isSimulating.asStateFlow()

    private val _messages = Channel<OrderMessage>(Channel.BUFFERED)
    val messages: Flow<OrderMessage> = _messages.receiveAsFlow()

    /**
     * Development builds: asks the backend to pay the order by simulation. It turns paid once the gateway's
     * notification arrives (usually within seconds), which the buyer's event stream tells, reloading the order.
     */
    fun simulatePayment() {
        _isSimulating.value = true
        viewModelScope.launch {
            val result = repository.simulatePayment(transactionId)
            _isSimulating.value = false
            _messages.trySend(
                if (result.isSuccess) {
                    OrderMessage(R.string.orders_simulate_payment_sent)
                } else {
                    OrderMessage(R.string.orders_simulate_payment_failed, result.message.orEmpty())
                },
            )
        }
    }

    /** "Pesanan Diterima": confirms the order arrived, with a complaint or none (empty). */
    fun confirmReceived(complaint: String) {
        viewModelScope.launch {
            val result = repository.orderReceived(transactionId, complaint)
            if (result.isSuccess && result.data == true) {
                order.load()
            }
            _messages.trySend(OrderMessage(receivedMessage(result, complaint)))
        }
    }
}
