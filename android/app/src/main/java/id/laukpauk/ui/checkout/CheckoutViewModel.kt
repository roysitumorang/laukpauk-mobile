package id.laukpauk.ui.checkout

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.checkout.ShippingSchedule
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.payment.PaymentChannel
import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.data.repository.CheckoutRepository
import id.laukpauk.data.repository.DeliveryRepository
import id.laukpauk.data.repository.PaymentRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the buyer can type. */
class CheckoutFields {
    val name = TextFieldState()
    val phone = TextFieldState()
    val note = TextFieldState()
    val promoCode = TextFieldState()
}

/** The promo code field. */
sealed interface PromoState {
    data object None : PromoState
    data object Checking : PromoState
    data class Valid(val promotion: BuyerPromotion) : PromoState

    /** [message]: the backend's, when the check failed for another reason than "not valid" (404). */
    data class Invalid(val message: String? = null) : PromoState
}

data class CheckoutUiState(
    val isLoading: Boolean = true,
    /** What was loaded; null while loading and when that failed. */
    val init: CheckoutInit? = null,
    val schedule: ShippingSchedule? = null,
    /** The delivery address of the chosen point. */
    val deliveryAddress: String? = null,
    val voucher: Voucher? = null,
    val usesPoints: Boolean = false,
    val promo: PromoState = PromoState.None,
    /** The order is being placed. */
    val isOrdering: Boolean = false,
) {
    val summary: CheckoutSummary? =
        init?.let { CheckoutSummary.of(it, voucher, usesPoints, (promo as? PromoState.Valid)?.promotion) }
}

/** What the screen does once. */
sealed interface CheckoutEvent {
    data object ConfirmPhone : CheckoutEvent
    data object PhoneNotConfirmed : CheckoutEvent
    data object ScheduleClosed : CheckoutEvent
    data object NothingToOrder : CheckoutEvent

    /** The voucher's minimum purchase isn't reached by [eligible], what the goods it applies to cost. */
    data class VoucherRejected(val voucher: Voucher, val eligible: Long) : CheckoutEvent

    data class Ordered(val transaction: BuyerTransaction) : CheckoutEvent

    /** The backend's reason, "" when there is none. */
    data class OrderFailed(val reason: String) : CheckoutEvent
}

/** State of the Checkout screen and its sheets: the loaded data, the form, voucher, points, promo code and the order. */
class CheckoutViewModel(
    private val checkout: CheckoutRepository,
    private val payment: PaymentRepository,
    delivery: DeliveryRepository,
) : ViewModel() {

    val fields = CheckoutFields()

    private val _state = MutableStateFlow(CheckoutUiState())
    val state: StateFlow<CheckoutUiState> = _state.asStateFlow()

    private val _events = Channel<CheckoutEvent>(Channel.BUFFERED)
    val events: Flow<CheckoutEvent> = _events.receiveAsFlow()

    /** The vouchers usable for the shopping total. */
    val vouchers = Reloader(viewModelScope) { checkout.getVouchers(state.value.init?.shoppingTotal ?: 0) }

    /** The payment channels for the amount to pay. */
    val channels = Reloader(viewModelScope) { payment.getPaymentChannels(state.value.summary?.total ?: 0) }

    private var isStarted = false

    init {
        viewModelScope.launch {
            delivery.selection().asFlow().collect { selection ->
                _state.update { it.copy(schedule = checkout.savedSchedule(), deliveryAddress = selection.address) }
            }
        }
    }

    // ------------------------------------------------------------------ loading

    /** Loads once; after something that had to be done first, coming back loads again. */
    fun start() {
        if (!isStarted) {
            load()
        }
    }

    fun load() {
        isStarted = true
        _state.update { it.copy(isLoading = true, init = null) }
        viewModelScope.launch {
            when (checkout.checkPrerequisites()) {
                CheckoutRepository.STEP_NOT_VERIFIED -> stopFor(CheckoutEvent.ConfirmPhone)
                CheckoutRepository.STEP_OTP_NOT_COMPLETED -> stopFor(CheckoutEvent.PhoneNotConfirmed)
                CheckoutRepository.STEP_SCHEDULE_CLOSED -> stopFor(CheckoutEvent.ScheduleClosed)
                else -> take(checkout.loadInit())
            }
        }
    }

    private fun stopFor(event: CheckoutEvent) {
        isStarted = false
        _events.trySend(event)
    }

    private fun take(init: CheckoutInit) {
        if (!init.enough) {
            stopFor(CheckoutEvent.NothingToOrder)
            return
        }
        if (!init.complete) {
            _state.update { it.copy(isLoading = false) }
            return
        }
        fields.name.setTextAndPlaceCursorAtEnd(init.name.orEmpty())
        fields.phone.setTextAndPlaceCursorAtEnd(init.phoneNumber.orEmpty())
        if (!init.voucherEnabled) {
            removeVoucher()
        }
        _state.update { it.copy(isLoading = false, init = init, schedule = checkout.savedSchedule()) }
    }

    // ------------------------------------------------------------------ voucher, points

    /** Points and a voucher exclude each other: the backend applies the points first and then ignores the voucher. */
    fun usePoints(isUsed: Boolean) {
        if (isUsed && state.value.voucher != null) {
            removeVoucher()
        }
        _state.update { it.copy(usesPoints = isUsed) }
    }

    fun removeVoucher() {
        checkout.clearUsedVoucher()
        _state.update { it.copy(voucher = null) }
    }

    /** Used when the goods it applies to reach its minimum purchase. */
    fun chooseVoucher(voucher: Voucher) {
        val init = state.value.init ?: return
        val eligible = voucher.eligibleShoppingCost(init.cartItems, init.shoppingTotal)
        if (eligible <= 0 || !voucher.canUse(eligible)) {
            _events.trySend(CheckoutEvent.VoucherRejected(voucher, eligible))
            return
        }
        checkout.selectVoucher(voucher)
        _state.update { it.copy(voucher = voucher, usesPoints = false) }
    }

    // ------------------------------------------------------------------ promo code

    private var promoCheck: Job? = null

    /** Each change of the field: `GET buyer/promotions/:promo_code` says whether the buyer can use the code. */
    fun checkPromoCode(typed: String) {
        promoCheck?.cancel() // of the code typed before
        val code = typed.trim()
        if (!isPromoCodeFormat(code)) {
            setPromo(if (code.isEmpty()) PromoState.None else PromoState.Invalid())
            return
        }
        setPromo(PromoState.Checking)
        promoCheck = viewModelScope.launch {
            val result = checkout.getBuyerPromotion(code)
            val promotion = result.data
            setPromo(
                if (promotion != null) {
                    PromoState.Valid(promotion)
                } else {
                    PromoState.Invalid(result.message.takeIf { result.code != 404 })
                },
            )
        }
    }

    private fun setPromo(promo: PromoState) = _state.update { it.copy(promo = promo) }

    // ------------------------------------------------------------------ order

    /** Places the order (`POST buyer/transactions`) to be paid through [channel]. */
    fun placeOrder(channel: PaymentChannel) {
        val state = state.value
        val init = state.init ?: return
        val schedule = state.schedule ?: return
        if (state.isOrdering) {
            return
        }
        val order = PaymentRepository.Order().apply {
            cartId = init.cartId
            cartItems = init.cartItems
            recipientName = fields.name.text.toString()
            recipientMobilePhone = fields.phone.text.toString()
            buyerNote = fields.note.text.toString()
            deliveryAddressId = init.deliveryAddressId
            deliveryDatetime = schedule.deliveryTime
            pointsDiscounted = state.usesPoints
            voucherId = state.voucher?.id
            promotionId = (state.promo as? PromoState.Valid)?.promotion?.id
            walletAmount = init.myWalletTotal
            paymentChannelId = channel.id
        }
        _state.update { it.copy(isOrdering = true) }
        viewModelScope.launch {
            val result = withContext(NonCancellable) {
                // the items left in the cart are checked again
                payment.createTransaction(order).also { if (it.data != null) checkout.resetOrdered() }
            }
            _state.update { it.copy(isOrdering = false) }
            val transaction = result.data
            if (transaction != null) {
                _events.trySend(CheckoutEvent.Ordered(transaction))
            } else {
                _events.trySend(CheckoutEvent.OrderFailed(result.message.orEmpty()))
            }
        }
    }

    companion object {
        private val PROMO_CODE = Regex("[a-zA-Z0-9-]+")

        /** Codes are letters, digits and dashes (the backend's `PromotionCodeRegex`). */
        internal fun isPromoCodeFormat(code: String): Boolean = PROMO_CODE.matches(code)
    }
}
