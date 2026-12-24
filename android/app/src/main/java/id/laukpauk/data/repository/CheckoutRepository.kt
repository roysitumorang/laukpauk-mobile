package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import id.laukpauk.data.Resource
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.checkout.ShippingSchedule
import id.laukpauk.data.model.delivery.DeliveryPlans
import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.data.remote.CartApi
import id.laukpauk.data.remote.CheckoutApi
import id.laukpauk.data.remote.DeliveryApi
import id.laukpauk.data.remote.UserApi
import id.laukpauk.data.remote.VoucherApi
import id.laukpauk.util.Currency
import java.time.ZonedDateTime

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

    /** Counts down finished requests; runs [done] after the last one. */
    private class Join(private var left: Int, private val done: () -> Unit) {
        fun step() {
            if (--left == 0) {
                done()
            }
        }
    }

    /** The saved delivery schedule, or null. */
    fun savedSchedule(): ShippingSchedule? =
        deps.apiClient.fromTree(session.savedDeliveryScheduleMap(), ShippingSchedule::class.java)

    /**
     * Steps before checkout: the buyer's mobile phone is confirmed (`mobile_phone_confirmed_at` of the signed-in user,
     * set by `POST buyer/users/mobile_phone/confirm`), then the schedule is still open. Result is one of the STEP_
     * constants.
     */
    fun checkPrerequisites(callback: ResultCallback<Int>) {
        if (session.isMobilePhoneConfirmed) {
            checkScheduleOpened(callback)
        } else {
            callback.onResult(Resource.success(STEP_NOT_VERIFIED))
        }
    }

    /**
     * The saved schedule is still open when it is one of the options of `GET buyer/delivery_plans/now` that has not
     * started yet; no plan covering now (404) closes it. When the plan can't be read (no connection), checkout goes on
     * and the backend checks the delivery time.
     */
    private fun checkScheduleOpened(callback: ResultCallback<Int>) {
        val schedule = savedSchedule()
        if (schedule == null) {
            callback.onResult(Resource.success(STEP_OK))
            return
        }
        val deliveryTime = schedule.deliveryTime?.takeIf { it.isNotBlank() } ?: schedule.code
        enqueue(deliveryApi.deliveryPlanNow(), { it?.data }) { r ->
            val unknown = !r.isSuccess && r.code != 404
            val open = unknown || DeliveryPlans.isOpen(r.data, deliveryTime, ZonedDateTime.now())
            callback.onResult(Resource.success(if (open) STEP_OK else STEP_SCHEDULE_CLOSED))
        }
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

    /** Totals, delivery cost, wallet, points, buyer details. Always SUCCESS. */
    fun loadInit(callback: ResultCallback<CheckoutInit>) {
        val latitude = session.savedLatitude
        val longitude = session.savedLongitude
        enqueue(cartApi.buyerCart(), { it?.data }) { r ->
            val d = CheckoutInit()
            // only the items checked on Keranjang are ordered; the rest stay in the cart
            val ordered = r.data?.items.orEmpty().filterNotNull().filter { isOrdered(it) }
            d.cartId = r.data?.id
            d.cartItems = ordered
            d.shoppingTotal = ordered.sumOf { it.lineTotal() }
            // "Total Harga (N Barang)": the ordered items' total quantity
            d.goodsCount = ordered.sumOf { it.quantity }
            d.enough = hasPositiveTotal(d.shoppingTotal)
            if (d.enough) {
                loadRest(d, latitude, longitude, callback)
            } else {
                callback.onResult(Resource.success(d))
            }
        }
    }

    private fun loadRest(
        d: CheckoutInit,
        latitude: String?,
        longitude: String?,
        callback: ResultCallback<CheckoutInit>,
    ) {
        val all = Join(2) { callback.onResult(Resource.success(d)) }
        // the buyer (GET buyer/users/me): name, phone, wallet and points
        enqueue(userApi.me(), { it?.data }) { r ->
            r.data?.let { user ->
                d.name = user.name.orEmpty()
                d.phoneNumber = user.phoneNumber.orEmpty()
                d.myWalletTotal = user.walletOrZero()
                d.point = user.pointsOrZero()
            }
            all.step()
        }
        loadShipping(d, latitude, longitude, all)
    }

    /**
     * The delivery cost: `distance_km` of the delivery address (`GET buyer/delivery_addresses`, the address at the
     * saved point) times `delivery_cost_per_km` of `GET buyer/setting`. Without both, `complete` stays false.
     */
    private fun loadShipping(d: CheckoutInit, latitude: String?, longitude: String?, all: Join) {
        var address: BuyerAddress? = null
        var setting: BuyerSetting? = null
        val both = Join(2) {
            address?.let {
                // "Alamat Lengkap Penerima": street_address of the chosen delivery address
                d.address = it.streetAddress.orEmpty()
                d.deliveryAddressId = it.id
            }
            val at = address
            val costs = setting
            if (at != null && costs != null) {
                d.distanceKm = at.distanceKm
                d.deliveryCostPerKm = costs.deliveryCostPerKm
                d.voucherEnabled = costs.voucherEnabled
                d.totalShippingFee = deliveryCost(d.distanceKm, d.deliveryCostPerKm)
                d.shippingFeeExplanation = explanation(d.distanceKm, d.deliveryCostPerKm)
                d.complete = true
            }
            all.step()
        }
        addresses.list { r ->
            address = AddressRepository.at(r.data, latitude, longitude)
            both.step()
        }
        settings.getBuyerSetting { r ->
            setting = r.data
            both.step()
        }
    }

    // ------------------------------------------------------------------ vouchers and promo codes

    /**
     * The buyer's vouchers usable for this cart grand total (`GET buyer/vouchers?purchase=...`): active, with
     * `minimum_purchase` at most the total.
     */
    fun getVouchers(cartGrandTotal: Long): LiveData<Resource<List<Voucher>>> =
        load(vouchers.buyerVouchers(cartGrandTotal.coerceAtLeast(0))) { VoucherRepository.rows(it) }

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
    fun getBuyerPromotion(promoCode: String, callback: ResultCallback<BuyerPromotion>) {
        enqueue(api.buyerPromotion(promoCode), { it?.data }, callback)
    }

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
        @JvmStatic
        fun hasPositiveTotal(grandTotal: Long): Boolean = grandTotal > 0

        /** Delivery cost in rupiah: the distance (whole km) times the cost per km. */
        @JvmStatic
        fun deliveryCost(distanceKm: Long, costPerKm: Long): Long =
            distanceKm.coerceAtLeast(0) * costPerKm.coerceAtLeast(0)

        private fun explanation(distanceKm: Long, costPerKm: Long): String =
            "Ongkir dihitung dari jarak pengantaran ${Currency.formatUnit(distanceKm, "KM")}" +
                " dengan tarif ${Currency.formatRupiah(costPerKm, 0)} per km."
    }
}
