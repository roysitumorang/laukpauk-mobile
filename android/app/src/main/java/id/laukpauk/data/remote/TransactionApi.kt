package id.laukpauk.data.remote;

import java.util.Map;

import androidx.annotation.Nullable;

import id.laukpauk.data.model.orders.BuyerTransactionResponses;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/** Buyer transaction endpoints (JSON; ApiClient adds the auth and version headers). */
public interface TransactionApi {

    /**
     * The buyer's transactions, newest first; page-based ({@code data.links.next}). {@code status} 0..8 (null = all),
     * {@code created_at_start} / {@code created_at_end} RFC 3339 (null = no bound).
     */
    @GET("buyer/transactions")
    Call<BuyerTransactionResponses.Page> buyerTransactions(@Query("limit") int limit,
                                                           @Nullable @Query("status") Integer status,
                                                           @Nullable @Query("created_at_start") String createdAtStart,
                                                           @Nullable @Query("created_at_end") String createdAtEnd);

    /** A next page: {@code data.links.next}, a full URL. */
    @GET
    Call<BuyerTransactionResponses.Page> buyerTransactionsPage(@Url String next);

    /** One of the buyer's transactions with its items; 404 when it is not the buyer's. */
    @GET("buyer/transactions/{id}")
    Call<BuyerTransactionResponses.One> buyerTransaction(@Path("id") String id);

    /** The invoice of one of the buyer's transactions: an HTML page; 404 when it is not the buyer's. */
    @GET("buyer/transactions/{id}/invoice")
    Call<ResponseBody> invoice(@Path("id") String id);

    /**
     * Confirms a shipped transaction arrived, once: {@code complaint} empty for a plain receipt (sub-status received),
     * else the complaint (sub-status complained). 404 when it is not shipped or was already confirmed.
     */
    @PUT("buyer/transactions/{id}/receive")
    Call<BuyerTransactionResponses.One> receive(@Path("id") String id, @Body Map<String, Object> body);

    /**
     * Development builds: pays an unpaid order as if the buyer paid, with a payment gateway in test mode only (202;
     * the order turns paid once the gateway's notification arrives, usually within seconds).
     */
    @POST("buyer/transactions/{id}/simulate_payment")
    Call<Void> simulatePayment(@Path("id") String id);
}
