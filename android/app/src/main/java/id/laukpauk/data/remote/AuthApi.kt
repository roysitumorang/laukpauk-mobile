package id.laukpauk.data.remote;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/** Login, registration, OTP and password-recovery endpoints (JSON; ApiClient adds the auth and version headers). */
public interface AuthApi {

    /**
     * Sign-in. Body: {@code login} (string) and {@code password} (string, base64 of the UTF-8 password). When setting
     * {@code otp_required_for_login} is on, a right password answers 202 "otp required" with {@code data: {code,
     * challenge, whatsapp, expired_at}}: a code to send from the account's WhatsApp, then poll sign_in/whatsapp.
     * Otherwise answers {@code id_token} (the JWT),
     * {@code expired_at} (RFC 3339 date-time) and {@code user} (the signed-in user), either at the top level
     * or inside the backend's {@code data} envelope. Wrong credentials answer a 4xx status.
     */
    @POST("buyer/users/sign_in")
    Call<Map<String, Object>> signIn(@Body Map<String, Object> body);

    /**
     * Buyer registration. Body: {@code name}, {@code username}, {@code mobile_phone}, {@code password}
     * (base64 of the UTF-8 password) and {@code referral_code} (all strings). Answers the new user, shaped
     * like {@code user} of sign-in, either at the top level or inside the backend's {@code data} envelope.
     * A 4xx status carries the reason in {@code message}.
     */
    @POST("buyer/users")
    Call<Map<String, Object>> signUp(@Body Map<String, Object> body);

    /**
     * Polled after sign-in answered 202 with a code (no JWT). Body: {@code login} (as for sign-in) and
     * {@code challenge} (from the 202). Answers 202 "waiting for the code from whatsapp" until the user sent the code
     * from the account's WhatsApp, then 201 like sign-in (which also confirms the buyer's mobile phone); 410 "code
     * expired", 422 "login otp failed" for a challenge that isn't the account's current one.
     */
    @POST("buyer/users/sign_in/whatsapp")
    Call<Map<String, Object>> signInWhatsapp(@Body Map<String, Object> body);

    /**
     * Asks for a code for the signed-in buyer to send from their WhatsApp to confirm the mobile phone (JWT required,
     * no body). Answers 200 with {@code data: {code, challenge, whatsapp, expired_at}}, or 200 "mobile phone already
     * confirmed" without data.
     */
    @POST("buyer/users/mobile_phone/confirmation")
    Call<Map<String, Object>> requestMobilePhoneConfirmation();

    /**
     * Polled after mobile_phone/confirmation (JWT required). Body: {@code challenge}. Answers 202 "waiting for the
     * code from whatsapp", then 200 with the updated user in {@code data} (or 200 "mobile phone already confirmed"
     * without data); 410 "code expired", 422 "mobile phone confirmation failed" for a stale challenge.
     */
    @POST("buyer/users/mobile_phone/confirm")
    Call<Map<String, Object>> confirmMobilePhone(@Body Map<String, Object> body);

    /**
     * Asks for a code to send from the account's WhatsApp to unlock an account locked after too many failed sign-ins
     * (no JWT). Body: {@code login}. Answers 200 with {@code data: {code, challenge, whatsapp, expired_at}}; an unknown
     * login or an account that isn't locked gets a code that never confirms, so the answer looks the same.
     */
    @POST("buyer/users/unlock/request")
    Call<Map<String, Object>> requestUnlock(@Body Map<String, Object> body);

    /**
     * Polled after unlock/request (no JWT). Body: {@code login} and {@code challenge}. Answers 202 "waiting for the
     * code from whatsapp" (also for an unknown login or a stale challenge), then 200 "account unlocked
     * successfully"; 410 "code expired".
     */
    @POST("buyer/users/unlock")
    Call<Map<String, Object>> unlock(@Body Map<String, Object> body);

    /**
     * Asks for a code to send from the account's WhatsApp to reset a forgotten password (no JWT). Body:
     * {@code login}. Answers 200 with {@code data: {code, challenge, whatsapp, expired_at}}; an unknown login gets a
     * code that never confirms.
     */
    @POST("buyer/users/password_reset")
    Call<Map<String, Object>> requestPasswordReset(@Body Map<String, Object> body);

    /**
     * Polled after password_reset with the new password (no JWT). Body: {@code login}, {@code challenge} and
     * {@code password} (base64 of the new password, at least 8 characters). Answers 202 "waiting for the code from
     * whatsapp" (also for an unknown login or a stale challenge), then 200 "password reset successfully", which also
     * unlocks the account and signs it out everywhere; 410 "code expired"; 400 for a short password.
     */
    @POST("buyer/users/password_reset/confirm")
    Call<Map<String, Object>> resetPassword(@Body Map<String, Object> body);

}
