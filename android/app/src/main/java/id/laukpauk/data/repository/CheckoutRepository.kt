package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.checkout.ShippingSchedule
import id.laukpauk.data.model.delivery.DeliveryPlans
import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.data.remote.CartApi
import id.laukpauk.data.remote.CheckoutApi
import id.laukpauk.data.remote.DeliveryApi
import id.laukpauk.data.remote.UserApi
import id.laukpauk.data.remote.VoucherApi
import id.laukpauk.util.Currency
import java.time.ZonedDateTime
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/**
 * Checkout: the cart total, the buyer's details, wallet and points, the delivery cost, vouchers and promo codes. The
 * cart itself is edited by [CartRepository].
 */
class CheckoutRepository(
    deps: RepositoryDeps,
    private val settings: SettingRepository,
    private val addresses: AddressRepository,
) : BaseRepository(deps) {

    private val api: CheckoutApi = api(CheckoutApi::class.java)
    private val cartApi: CartApi = api(CartApi::class.java)
    private val deliveryApi: DeliveryApi = api(DeliveryApi::class.java)
    private val userApi: UserApi = api(UserApi::class.java)
    private val vouchers: VoucherApi = api(VoucherApi::class.java)

    /**
     * The cart items (by variant) the buyer unchecked on Keranjang: checkout orders the rest, and the unchecked stay
     * in the cart. Kept while the app runs; out-of-stock items are never ordered.
     */
    private val uncheckedVariantIds = HashSet<String>()

    /** The saved delivery schedule, or null. */
    fun savedSchedule(): ShippingSchedule? =
        deps.apiClient.fromTree(session.savedDeliveryScheduleMap(), ShippingSchedule::class.java)

    /**
     * Steps before checkout: the buyer's mobile phone is confirmed (`mobile_phone_confirmed_at` of the signed-in user,
     * set by `POST buyer/users/mobile_phone/confirm`), then the schedule is still open. Result is one of the STEP_
     * constants.
     */
    suspend fun checkPrerequisites(): Int = when {
        !session.isMobilePhoneConfirmed -> STEP_NOT_VERIFIED
        !isScheduleOpen() -> STEP_SCHEDULE_CLOSED
        else -> STEP_OK
    }

    /**
     * The saved schedule is still open when it is one of the options of `GET buyer/delivery_plans/now` that has not
     * started yet; no plan covering now (404) closes it. When the plan can't be read (no connection), checkout goes on
     * and the backend checks the delivery time.
     */
    private suspend fun isScheduleOpen(): Boolean {
        val schedule = savedSchedule() ?: return true
        val deliveryTime = schedule.deliveryTime?.takeIf { it.isNotBlank() } ?: schedule.code
        val plan = load({ deliveryApi.deliveryPlanNow() }) { it?.data }
        val isUnknown = !plan.isSuccess && plan.code != 404
        return isUnknown || DeliveryPlans.isOpen(plan.data, deliveryTime, ZonedDateTime.now())
    }

    // ------------------------------------------------------------------ what is ordered

    fun isOrdered(item: BuyerCartItem?): Boolean = item != null && item.productReadyStock && item.quantity > 0 &&
        item.productVariantId !in uncheckedVariantIds

    fun setOrdered(variantId: String?, ordered: Boolean) {
        when {
            variantId == null -> return
            ordered -> uncheckedVariantIds.remove(variantId)
            else -> uncheckedVariantIds.add(variantId)
        }
    }

    /** After an order: the items left in the cart are checked again. */
    fun resetOrdered() {
        uncheckedVariantIds.clear()
    }

    // ------------------------------------------------------------------ the checkout screen's data

    /** Totals, delivery cost, wallet, points, buyer details. What fails to load is left out. */
    suspend fun loadInit(): CheckoutInit {
        val latitude = session.savedLatitude
        val longitude = session.savedLongitude
        val cart = load({ cartApi.buyerCart() }) { it?.data }.data
        val d = CheckoutInit()
        // only the items checked on Keranjang are ordered; the rest stay in the cart
        val ordered = cart?.items.orEmpty().filterNotNull().filter { isOrdered(it) }
        d.cartId = cart?.id
        d.cartItems = ordered
        d.shoppingTotal = ordered.sumOf { it.lineTotal() }
        // "Total Harga (N Barang)": the ordered items' total quantity
        d.goodsCount = ordered.sumOf { it.quantity }
        d.enough = hasPositiveTotal(d.shoppingTotal)
        if (d.enough) {
            coroutineScope {
                launch { loadBuyer(d) }
                launch { loadShipping(d, latitude, longitude) }
            }
        }
        return d
    }

    /** The buyer (`GET buyer/users/me`): name, phone, wallet and points. */
    private suspend fun loadBuyer(d: CheckoutInit) {
        val user = load({ userApi.me() }) { it?.data }.data ?: return
        d.name = user.name.orEmpty()
        d.phoneNumber = user.phoneNumber.orEmpty()
        d.myWalletTotal = user.walletOrZero()
        d.point = user.pointsOrZero()
    }

    /**
     * The delivery cost: `distance_km` of the delivery address (`GET buyer/delivery_addresses`, the address at the
     * saved point) times `delivery_cost_per_km` of `GET buyer/setting`. Without both, `complete` stays false.
     */
    private suspend fun loadShipping(d: CheckoutInit, latitude: String?, longitude: String?) = coroutineScope {
        val setting = async { settings.buyerSetting().data }
        val address = AddressRepository.at(addresses.list().data, latitude, longitude) ?: return@coroutineScope
        // "Alamat Lengkap Penerima": street_address of the chosen delivery address
        d.address = address.streetAddress.orEmpty()
        d.deliveryAddressId = address.id
        val costs = setting.await() ?: return@coroutineScope
        d.distanceKm = address.distanceKm
        d.deliveryCostPerKm = costs.deliveryCostPerKm
        d.voucherEnabled = costs.voucherEnabled
        d.totalShippingFee = deliveryCost(d.distanceKm, d.deliveryCostPerKm)
        d.shippingFeeExplanation = explanation(d.distanceKm, d.deliveryCostPerKm)
        d.complete = true
    }

    // ------------------------------------------------------------------ vouchers and promo codes

    /**
     * The buyer's vouchers usable for this cart grand total (`GET buyer/vouchers?purchase=...`): active, with
     * `minimum_purchase` at most the total.
     */
    suspend fun getVouchers(cartGrandTotal: Long): Resource<List<Voucher>> =
        load({ vouchers.buyerVouchers(cartGrandTotal.coerceAtLeast(0)) }) { VoucherRepository.rows(it) }

    /** Voucher chosen: remembers it as the used voucher. */
    fun selectVoucher(voucher: Voucher) {
        session.usedVoucher = voucher.id
    }

    fun clearUsedVoucher() {
        session.clearUsedVoucher()
    }

    /**
     * `GET buyer/promotions/:promo_code`: SUCCESS with the promotion when the buyer can use the code; ERROR 404 when
     * the code is not valid for them (unknown, inactive, out of its dates or over the buyer's quota).
     */
    suspend fun getBuyerPromotion(promoCode: String): Resource<BuyerPromotion> =
        load({ api.buyerPromotion(promoCode) }) { it?.data }

    companion object {
        /** [checkPrerequisites]: the account is not verified yet (OTP verification screen). */
        const val STEP_NOT_VERIFIED = 1

        /** The OTP registration was not completed. */
        const val STEP_OTP_NOT_COMPLETED = 2

        /** The saved delivery schedule is already closed. */
        const val STEP_SCHEDULE_CLOSED = 3

        /** All good: load the checkout data. */
        const val STEP_OK = 4

        /** Checkout goes on only for a grand total above 0 (validated in the app; the backend has no minimum). */
        fun hasPositiveTotal(grandTotal: Long): Boolean = grandTotal > 0

        /** Delivery cost in rupiah: the distance (whole km) times the cost per km. */
        fun deliveryCost(distanceKm: Long, costPerKm: Long): Long =
            distanceKm.coerceAtLeast(0) * costPerKm.coerceAtLeast(0)

        private fun explanation(distanceKm: Long, costPerKm: Long): String =
            "Ongkir dihitung dari jarak pengantaran ${Currency.formatUnit(distanceKm, "KM")}" +
                " dengan tarif ${Currency.formatRupiah(costPerKm, 0)} per km."
    }
}
