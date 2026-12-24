package id.laukpauk.data.remote

import id.laukpauk.data.model.orders.BuyerTransactionResponses
import id.laukpauk.data.model.payment.PaymentChannelsResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/** Payment endpoints (JSON; ApiClient adds the auth and version headers). */
interface PaymentApi {

    /**
     * The payment channels for this amount (buyer JWT required): the backend lists only the channels whose minimum
     * and maximum amount allow it.
     */
    @GET("buyer/payment_channels")
    suspend fun buyerPaymentChannels(@Query("amount") amount: Long): Response<PaymentChannelsResponse>

    /**
     * Places the order (buyer JWT required): 201 with the transaction in `data`; 422 with the reason in
     * `message`. See [id.laukpauk.data.repository.PaymentRepository.transactionBody].
     */
    @POST("buyer/transactions")
    suspend fun createTransaction(
        @Body body: Map<String, @JvmSuppressWildcards Any?>,
    ): Response<BuyerTransactionResponses.One>
}
