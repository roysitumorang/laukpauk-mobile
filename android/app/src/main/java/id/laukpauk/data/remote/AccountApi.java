package id.laukpauk.data.remote;

import java.util.Map;


import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.HTTP;
import retrofit2.http.POST;
import retrofit2.http.PUT;

/** Auth-side account actions, and referral (JSON; ApiClient adds the auth and version headers). */
public interface AccountApi {

    /** Sign-out: deletes the signed-in buyer's JWT on the backend; answers 204. */
    @DELETE("buyer/users/sign_out")
    Call<Void> signOut();

    /**
     * Deletes the signed-in buyer's account. Body: {@code password} (base64 of the UTF-8 password). Answers 204: the
     * account is anonymized and every JWT of it deleted. 422 "password: invalid", "password: not set" (an account
     * without a password: the web page instead), "transactions: an order is still open", "payouts: a payout is still
     * pending" or "wallet: not empty, request a payout first".
     */
    @HTTP(method = "DELETE", path = "buyer/users/me", hasBody = true)
    Call<Void> deleteAccount(@Body Map<String, Object> body);

    /**
     * Changes the signed-in buyer's password. Body: {@code current_password} and {@code new_password} (base64 of
     * the UTF-8 passwords); the current one is only checked when the buyer has a password. Answers 204 and deletes
     * every JWT of the buyer; 422 "current_password: invalid" for a wrong current password, 422 "new_password:
     * current password reuse prohibited" for the same password, 400 for a missing or too short one.
     */
    @PUT("buyer/users/password")
    Call<Void> changePassword(@Body Map<String, Object> body);

    /**
     * Asks to change the signed-in buyer's mobile phone. Body: {@code mobile_phone} (the new number) and
     * {@code current_password} (base64 of the UTF-8 password). Answers 200 with {@code data: {code, challenge,
     * whatsapp, expired_at}}, a code to send from the new number's WhatsApp; 422 "current_password: invalid",
     * "mobile_phone: is the current one" or "mobile_phone: already exists", 400 "mobile_phone: is invalid".
     */
    @POST("buyer/users/mobile_phone/change")
    Call<Map<String, Object>> changeMobilePhone(@Body Map<String, Object> body);

    /**
     * Polled after mobile_phone/change. Body: {@code challenge}. Answers 202 "waiting for the code from whatsapp", then
     * 200 with the updated user in {@code data} once the code came from the new number; 410 "code expired", 422
     * "mobile phone change failed" for a stale challenge, 422 "mobile_phone: already exists" when another account
     * took the number meanwhile.
     */
    @POST("buyer/users/mobile_phone/change/confirm")
    Call<Map<String, Object>> confirmMobilePhoneChange(@Body Map<String, Object> body);
}
