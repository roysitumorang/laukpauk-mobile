package id.laukpauk.data.remote;

import java.util.Map;

import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.model.account.BuyerPoint;
import retrofit2.http.Url;
import androidx.annotation.Nullable;
import retrofit2.http.PUT;
import okhttp3.RequestBody;
import java.util.List;
import id.laukpauk.data.model.account.BuyerWallet;
import id.laukpauk.data.model.account.BuyerPayout;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

/** The signed-in user: profile, wallet, vouchers, points (JSON; ApiClient adds the auth and version headers). */
public interface UserApi {

    /** The signed-in buyer (buyer JWT), including the {@code wallet} balance. */
    @GET("buyer/users/me")
    Call<AccountResponses.Me> me();

    /**
     * The signed-in buyer's wallet history, newest first, {@code limit} per page; {@code wallet_transfer_type}
     * (0 payment, 1 cancellation refund, 2 revision refund, 3 payout, 4 payout rejected; repeatable) filters it,
     * null = all.
     */
    @GET("buyer/wallets")
    Call<BuyerWallet.Envelope> wallets(@Query("limit") int limit,
                                       @Nullable @Query("wallet_transfer_type") List<Integer> types);

    /** A next page of the wallet history: {@code data.links.next} of the previous page, a full URL. */
    @GET
    Call<BuyerWallet.Envelope> walletsPage(@Url String next);

    /**
     * "Tarik Dana": moves {@code amount} of the wallet to the bank account in the body ({@code bank_name},
     * {@code bank_account_number}, {@code bank_account_holder}, {@code note}); 201 with the payout. 422 for less than
     * the minimum, more than the wallet, or while another one is pending.
     */
    @POST("buyer/payouts")
    Call<BuyerPayout.One> requestPayout(@Body Map<String, Object> body);

    /** The buyer's payouts, newest first. */
    @GET("buyer/payouts")
    Call<BuyerPayout.Envelope> payouts(@Query("limit") int limit);

    /**
     * The signed-in buyer's points history, newest first, {@code limit} per page; {@code point_type} (0 referral,
     * 1 shopping, 2 spent) filters it, null = all.
     */
    @GET("buyer/points")
    Call<BuyerPoint.Envelope> points(@Query("limit") int limit, @Nullable @Query("point_type") Integer pointType);

    /** A next page of the points history: {@code data.links.next} of the previous page, a full URL. */
    @GET
    Call<BuyerPoint.Envelope> pointsPage(@Url String next);

    /**
     * Uploads a new profile photo (the raw JPG/PNG/WEBP bytes), before {@link #updateMe}; answers 201 with the photo,
     * its {@code filename} in {@code data}.
     */
    @POST("buyer/photos/users")
    Call<Map<String, Object>> uploadPhoto(@Body RequestBody photo);

    /**
     * Saves the signed-in buyer's {@code name}, {@code username} and {@code photo} (a filename from
     * {@link #uploadPhoto}; empty keeps the current one). Answers 200 with the user, 422 "username: already exists".
     */
    @PUT("buyer/users/me")
    Call<AccountResponses.Me> updateMe(@Body Map<String, Object> body);
}
