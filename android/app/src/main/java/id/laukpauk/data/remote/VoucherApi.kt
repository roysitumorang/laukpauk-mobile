package id.laukpauk.data.remote

import id.laukpauk.data.model.voucher.VoucherResponses
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** The buyer's vouchers (buyer JWT required; ApiClient adds the auth and version headers). */
interface VoucherApi {

    /**
     * The buyer's active vouchers; with `purchase` (the cart grand total), only those whose
     * `minimum_purchase` is at most it. The vouchers are in `data`.
     */
    @GET("buyer/vouchers")
    suspend fun buyerVouchers(@Query("purchase") purchase: Long?): Response<VoucherResponses.BuyerVouchers>

    /** One of the buyer's active vouchers; 404 when it is not there. */
    @GET("buyer/vouchers/{id}")
    suspend fun buyerVoucher(@Path("id") id: String): Response<VoucherResponses.BuyerVoucher>
}
