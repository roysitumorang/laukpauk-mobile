package id.laukpauk.ui.account

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.BuyerPayout
import id.laukpauk.data.model.account.BuyerWallet
import id.laukpauk.data.repository.SettingRepository
import id.laukpauk.data.repository.UserRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What is typed in "Tarik Dana". */
data class PayoutRequest(
    val amount: Long,
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String,
    val note: String,
)

/** What is wrong with the amount of a payout. */
sealed interface AmountError {
    data object BelowMinimum : AmountError
    data object ExceedsWallet : AmountError

    /** The backend's message. */
    data class Other(val message: String) : AmountError
}

/** The open "Tarik Dana" form. */
data class PayoutForm(
    val amountError: AmountError? = null,
    val isBankMissing: Boolean = false,
    val isNumberWrong: Boolean = false,
    val isHolderMissing: Boolean = false,
    val isSending: Boolean = false,
) {
    val isValid: Boolean
        get() = amountError == null && !isBankMissing && !isNumberWrong && !isHolderMissing
}

data class PayoutState(
    /** The latest payout, for the card above the history; null without one. */
    val latest: BuyerPayout? = null,
    /** The setting's `minimum_payout_amount`; 0 until it is read. */
    val minimum: Long = 0,
    /** Null: not open. */
    val form: PayoutForm? = null,
)

/** Histori Dompet: the wallet history in tabs, and "Tarik Dana". */
class WalletHistoryViewModel(
    private val repository: UserRepository,
    private val settings: SettingRepository,
    initialTab: Int,
) : ViewModel() {

    val history = History(viewModelScope, initialTab) { tab, next ->
        if (next == null) {
            loadPayout()
        }
        repository.getWallets(TAB_TYPES[tab], next)
    }

    private val _payout = MutableStateFlow(PayoutState())
    val payout: StateFlow<PayoutState> = _payout.asStateFlow()

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** String resources, each told once. */
    val messages: Flow<Int> = _messages.receiveAsFlow()

    /** The latest payout and the minimum, with each load of the history. */
    private fun loadPayout() {
        viewModelScope.launch {
            val answer = repository.latestPayout()
            if (answer.isSuccess) {
                _payout.update { it.copy(latest = answer.data) }
            }
        }
        viewModelScope.launch {
            val setting = settings.buyerSetting().data ?: return@launch
            _payout.update { it.copy(minimum = setting.minimumPayoutAmount) }
        }
    }

    fun openForm() = _payout.update { it.copy(form = PayoutForm()) }

    fun closeForm() = _payout.update { it.copy(form = null) }

    fun send(request: PayoutRequest) {
        val form = PayoutForm(
            AmountError.BelowMinimum.takeIf { request.amount < payout.value.minimum.coerceAtLeast(1) },
            isBankMissing = request.bankName.isEmpty(),
            isNumberWrong = !DIGITS.matches(request.accountNumber.replace(" ", "")),
            isHolderMissing = request.accountHolder.isEmpty(),
        )
        _payout.update { it.copy(form = form.copy(isSending = form.isValid)) }
        if (form.isValid) {
            viewModelScope.launch {
                take(with(request) { repository.requestPayout(amount, bankName, accountNumber, accountHolder, note) })
            }
        }
    }

    /** On success the history, the wallet and the payout card are reloaded. */
    private fun take(answer: Resource<BuyerPayout>) {
        val message = answer.message.orEmpty()
        when {
            answer.isSuccess -> {
                history.rows.load()
                close(R.string.account_payout_sent)
            }
            message == UserRepository.PAYOUT_PENDING -> close(R.string.account_payout_pending_exists)
            message == UserRepository.PAYOUT_EXCEEDS_WALLET -> refuse(AmountError.ExceedsWallet)
            message.startsWith("amount:") -> refuse(AmountError.Other(message))
            else -> {
                refuse(null)
                _messages.trySend(R.string.account_payout_failed)
            }
        }
    }

    private fun close(@StringRes message: Int) {
        closeForm()
        _messages.trySend(message)
    }

    private fun refuse(error: AmountError?) =
        _payout.update { it.copy(form = it.form?.copy(amountError = error, isSending = false)) }

    companion object {
        /** The tab of what transactions took from the wallet. */
        const val TAB_DEDUCTIONS = 1

        /** The tabs' `wallet_transfer_type`s, in order: all, spent on transactions, refunds. */
        private val TAB_TYPES = listOf(
            null,
            listOf(BuyerWallet.TYPE_PAYMENT),
            listOf(BuyerWallet.TYPE_CANCELLATION_REFUND, BuyerWallet.TYPE_REVISION_REFUND, BuyerWallet.TYPE_PAYOUT_REJECTED),
        )

        private val DIGITS = Regex("\\d+")

        /** Digits only ("50.000" and "50000" alike); 0 when there are none. */
        fun parseAmount(value: String): Long = value.filter { it in '0'..'9' }.toLongOrNull() ?: 0
    }
}
