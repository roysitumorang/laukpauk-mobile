package id.laukpauk.data.remote;

import java.util.Map;

import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.model.account.BuyerPoint;
import retrofit2.http.Url;
import androidx.annotation.Nullable;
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

    /** {@code walletType}: "referral", "potongantransaksi" or null for all. */
    @GET("User/getRiwayatDompet")
    Call<AccountResponses.WalletRecordList> getWalletRecords(@Query("jenisDompet") String walletType);

    /**
     * The signed-in buyer's points history, newest first, {@code limit} per page; {@code point_type} (0 referral,
     * 1 shopping, 2 spent) filters it, null = all.
     */
    @GET("buyer/points")
    Call<BuyerPoint.Envelope> points(@Query("limit") int limit, @Nullable @Query("point_type") Integer pointType);

    /** A next page of the points history: {@code data.links.next} of the previous page, a full URL. */
    @GET
    Call<BuyerPoint.Envelope> pointsPage(@Url String next);

    @POST("User/updateProfil")
    Call<AccountResponses.UpdateProfile> updateProfile(@Body Map<String, Object> body);

    @POST("User/updateFotoProfil")
    Call<AccountResponses.UpdatePhoto> updateProfilePhoto(@Body Map<String, Object> body);
}
