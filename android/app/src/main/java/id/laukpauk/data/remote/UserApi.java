package id.laukpauk.data.remote;

import java.util.Map;

import id.laukpauk.data.model.account.AccountResponses;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Query;

/** The signed-in user: profile, wallet, vouchers, points (JSON; ApiClient adds the auth and version headers). */
public interface UserApi {

    /** The signed-in buyer (buyer JWT), including the {@code wallet} balance. */
    @GET("buyer/users/me")
    Call<AccountResponses.Me> me();

    /** {@code walletType}: "referral", "potongantransaksi" or null for all. */
    @GET("User/getRiwayatDompet")
    Call<AccountResponses.WalletRecordList> getWalletRecords(@Query("jenisDompet") String walletType);

    @GET("User/getRiwayatPoint")
    Call<AccountResponses.PointRecordList> getPointRecords();

    @POST("User/updateProfil")
    Call<AccountResponses.UpdateProfile> updateProfile(@Body Map<String, Object> body);

    @POST("User/updateFotoProfil")
    Call<AccountResponses.UpdatePhoto> updateProfilePhoto(@Body Map<String, Object> body);

    /**
     * Changes the signed-in buyer's password. Body: {@code current_password} and {@code new_password} (base64 of
     * the UTF-8 passwords); the current one is only checked when the buyer has a password. Answers 200 with the
     * user in {@code data}; 422 "current_password: invalid" for a wrong current password, 400 for a missing or
     * too short one.
     */
    @PUT("buyer/users/password")
    Call<Map<String, Object>> changePassword(@Body Map<String, Object> body);
}
