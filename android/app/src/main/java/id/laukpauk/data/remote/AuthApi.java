package id.laukpauk.data.remote;

import java.util.Map;

import id.laukpauk.data.model.auth.AuthResponses;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

/** Login, registration, OTP and password-recovery endpoints (JSON; ApiClient adds the auth and version headers). */
public interface AuthApi {

    /**
     * Sign-in. Body: {@code login} (string), {@code password} (string, base64 of the UTF-8 password) and, when setting
     * {@code otp_required_for_login} is on, {@code otp} (base64 of the code sent over WhatsApp; a right password
     * without it answers 202 "otp required"). Answers {@code id_token} (the JWT),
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
     * Confirms the signed-in buyer's mobile phone with the code sent by WhatsApp at sign-up (JWT required). Body:
     * {@code {"token": <base64 of the code>}}. Answers 200 with the updated user in {@code data}, or 200 "mobile
     * phone already confirmed" without data; 422 "mobile phone confirmation failed" for a wrong code.
     */
    @POST("buyer/users/mobile_phone/confirm")
    Call<Map<String, Object>> confirmMobilePhone(@Body Map<String, Object> body);

    /**
     * Unlocks an account locked after too many failed sign-ins (no JWT). Body: {@code login} (as for sign-in) and
     * {@code token} (base64 of the 6-digit code sent by WhatsApp when it locked). Answers 200 "account unlocked
     * successfully"; 422 "unlock failed" for a wrong, used or discarded code and an unknown login.
     */
    @POST("buyer/users/unlock")
    Call<Map<String, Object>> unlock(@Body Map<String, Object> body);

    @POST("Auth/resendOTP")
    Call<AuthResponses.ResendOTP> resendOTP(@Body Map<String, Object> body);

    /**
     * Asks for a password reset code (no JWT). Body: {@code login} (as for sign-in). When the account exists the
     * backend sends a 6-digit code over WhatsApp; it answers 200 either way, and sends nothing while the last code
     * is too recent.
     */
    @POST("buyer/users/password_reset")
    Call<Map<String, Object>> requestPasswordReset(@Body Map<String, Object> body);

    /**
     * Sets a new password with the reset code (no JWT). Body: {@code login}, {@code token} (base64 of the code) and
     * {@code password} (base64 of the new password, at least 8 characters). Answers 200 "password reset
     * successfully", which also unlocks the account and signs it out everywhere; 422 "password reset failed" for
     * a wrong, used, expired or discarded code and an unknown login.
     */
    @POST("buyer/users/password_reset/confirm")
    Call<Map<String, Object>> resetPassword(@Body Map<String, Object> body);

}
