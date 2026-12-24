package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.data.model.voucher.VoucherResponses
import id.laukpauk.data.remote.CartApi
import id.laukpauk.data.remote.VoucherApi
import kotlinx.coroutines.flow.filterNotNull

/** The buyer's vouchers (`GET buyer/vouchers`) and the "voucher in use" choice stored in the session. */
class VoucherRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: VoucherApi = api(VoucherApi::class.java)
    private val cartApi: CartApi = api(CartApi::class.java)

    /** The buyer's active vouchers (empty list when none). */
    suspend fun getVouchers(): Resource<List<Voucher>> = load({ api.buyerVouchers(null) }) { rows(it) }

    /** One voucher (`GET buyer/vouchers/:id`); ERROR 404 when it is not there. */
    suspend fun getVoucherDetail(voucherId: String): Resource<Voucher> = load({ api.buyerVoucher(voucherId) }) { it?.data }

    /**
     * How many vouchers the buyer has for the cart grand total: the length of `data` of
     * `GET buyer/vouchers?purchase=<total of GET buyer/cart>`. ERROR when a request failed (a 404 is 0).
     */
    suspend fun countForCart(): Resource<Long> {
        val total = load({ cartApi.buyerCart() }) { it?.data?.total() ?: 0L }
        if (!total.isSuccess) {
            return total
        }
        val count = load({ api.buyerVouchers(total.data ?: 0L) }) { rows(it).size.toLong() }
        return if (count.code == 404) Resource.success(0L) else count
    }

    /** Id of the voucher the buyer chose to use, or null. */
    fun usedVoucherId(): String? = session.usedVoucher?.takeIf { it.isNotEmpty() }

    fun useVoucher(voucherId: String?) {
        session.usedVoucher = voucherId
    }

    fun clearUsedVoucher() {
        session.clearUsedVoucher()
    }

    companion object {
        /** `data` of `GET buyer/vouchers`, never null. */
        fun rows(body: VoucherResponses.BuyerVouchers?): List<Voucher> = body?.data.orEmpty().filterNotNull()
    }
}
