package id.laukpauk.data.remote

import id.laukpauk.data.model.account.AccountResponses
import id.laukpauk.data.model.account.BuyerPayout
import id.laukpauk.data.model.account.BuyerPoint
import id.laukpauk.data.model.account.BuyerWallet
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Url

/** The signed-in user: profile, wallet, vouchers, points (JSON; ApiClient adds the auth and version headers). */
interface UserApi {

    /** The signed-in buyer (buyer JWT), including the `wallet` balance. */
    @GET("buyer/users/me")
    suspend fun me(): Response<AccountResponses.Me>

    /**
     * The signed-in buyer's wallet history, newest first, `limit` per page; `wallet_transfer_type`
     * (0 payment, 1 cancellation refund, 2 revision refund, 3 payout, 4 payout rejected; repeatable) filters it,
     * null = all.
     */
    @GET("buyer/wallets")
    suspend fun wallets(
        @Query("limit") limit: Int,
        @Query("wallet_transfer_type") types: List<Int>?,
    ): Response<BuyerWallet.Envelope>

    /** A next page of the wallet history: `data.links.next` of the previous page, a full URL. */
    @GET
    suspend fun walletsPage(@Url next: String): Response<BuyerWallet.Envelope>

    /**
     * "Tarik Dana": moves `amount` of the wallet to the bank account in the body (`bank_name`,
     * `bank_account_number`, `bank_account_holder`, `note`); 201 with the payout. 422 for less than
     * the minimum, more than the wallet, or while another one is pending.
     */
    @POST("buyer/payouts")
    suspend fun requestPayout(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<BuyerPayout.One>

    /** The buyer's payouts, newest first. */
    @GET("buyer/payouts")
    suspend fun payouts(@Query("limit") limit: Int): Response<BuyerPayout.Envelope>

    /**
     * The signed-in buyer's points history, newest first, `limit` per page; `point_type` (0 referral,
     * 1 shopping, 2 spent) filters it, null = all.
     */
    @GET("buyer/points")
    suspend fun points(@Query("limit") limit: Int, @Query("point_type") pointType: Int?): Response<BuyerPoint.Envelope>

    /** A next page of the points history: `data.links.next` of the previous page, a full URL. */
    @GET
    suspend fun pointsPage(@Url next: String): Response<BuyerPoint.Envelope>

    /**
     * Uploads a new profile photo (the raw JPG/PNG/WEBP bytes), before [updateMe]; answers 201 with the photo,
     * its `filename` in `data`.
     */
    @POST("buyer/photos/users")
    suspend fun uploadPhoto(@Body photo: RequestBody): Response<Map<String, Any?>>

    /**
     * Saves the signed-in buyer's `name`, `username` and `photo` (a filename from
     * [uploadPhoto]; empty keeps the current one). Answers 200 with the user, 422 "username: already exists".
     */
    @PUT("buyer/users/me")
    suspend fun updateMe(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<AccountResponses.Me>
}
