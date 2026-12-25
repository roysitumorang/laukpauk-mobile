package id.laukpauk.data.remote

import id.laukpauk.data.model.orders.BuyerTransactionResponses
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** Buyer transaction endpoints (JSON; ApiClient adds the auth and version headers). */
interface TransactionApi {

    /**
     * The buyer's transactions, newest first; page-based (`data.links.next`). `status` 0..8 (null = all),
     * `created_at_start` / `created_at_end` RFC 3339 (null = no bound), `q` any part of the invoice number (null = all).
     */
    @GET("buyer/transactions")
    suspend fun buyerTransactions(
        @Query("limit") limit: Int,
        @Query("status") status: Int?,
        @Query("created_at_start") createdAtStart: String?,
        @Query("created_at_end") createdAtEnd: String?,
        @Query("q") q: String?,
    ): Response<BuyerTransactionResponses.Page>

    /** A next page: `data.links.next`, a full URL. */
    @GET
    suspend fun buyerTransactionsPage(@Url next: String): Response<BuyerTransactionResponses.Page>

    /** One of the buyer's transactions with its items; 404 when it is not the buyer's. */
    @GET("buyer/transactions/{id}")
    suspend fun buyerTransaction(@Path("id") id: String): Response<BuyerTransactionResponses.One>

    /** The invoice of one of the buyer's transactions: an HTML page; 404 when it is not the buyer's. */
    @GET("buyer/transactions/{id}/invoice")
    suspend fun invoice(@Path("id") id: String): Response<ResponseBody>

    /**
     * Confirms a shipped transaction arrived, once: `complaint` empty for a plain receipt (sub-status received),
     * else the complaint (sub-status complained). 404 when it is not shipped or was already confirmed.
     */
    @PUT("buyer/transactions/{id}/receive")
    suspend fun receive(
        @Path("id") id: String,
        @Body body: Map<String, @JvmSuppressWildcards Any?>,
    ): Response<BuyerTransactionResponses.One>

    /**
     * Development builds: pays an unpaid order as if the buyer paid, with a payment gateway in test mode only (202;
     * the order turns paid once the gateway's notification arrives, usually within seconds).
     */
    @POST("buyer/transactions/{id}/simulate_payment")
    suspend fun simulatePayment(@Path("id") id: String): Response<Unit>
}
