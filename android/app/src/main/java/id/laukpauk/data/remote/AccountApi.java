package id.laukpauk.data.remote;

import java.util.Map;


import id.laukpauk.data.model.account.AccountResponses;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;

/** Auth-side account actions, and referral (JSON; ApiClient adds the auth and version headers). */
public interface AccountApi {

    /** Sign-out: deletes the signed-in buyer's JWT on the backend; answers 204. */
    @DELETE("buyer/users/sign_out")
    Call<Void> signOut();

    /**
     * Changes the signed-in buyer's password. Body: {@code current_password} and {@code new_password} (base64 of
     * the UTF-8 passwords); the current one is only checked when the buyer has a password. Answers 204 and deletes
     * every JWT of the buyer; 422 "current_password: invalid" for a wrong current password, 422 "new_password:
     * current password reuse prohibited" for the same password, 400 for a missing or too short one.
     */
    @PUT("buyer/users/password")
    Call<Void> changePassword(@Body Map<String, Object> body);

    @POST("Auth/gantiNomor")
    Call<AccountResponses.ChangeNumber> changeNumber(@Body Map<String, Object> body);

    @POST("Auth/verifikasiNomor")
    Call<AccountResponses.NumberVerification> numberVerification(@Body Map<String, Object> body);

    @GET("Auth/jumlahGantiNomorHPForToday")
    Call<AccountResponses.NumberChangeCount> phoneNumberChangeCountForToday();

    @GET("Pengaturan/getReferralConfiguration")
    Call<AccountResponses.ReferralConfiguration> getReferralConfiguration();
}
