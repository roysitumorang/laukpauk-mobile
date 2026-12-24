package id.laukpauk.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/** Login, registration, OTP and password-recovery endpoints (JSON; ApiClient adds the auth and version headers). */
interface AuthApi {

    /**
     * Sign-in. Body: `login` (string) and `password` (string, base64 of the UTF-8 password). When setting
     * `otp_required_for_login` is on, a right password answers 202 "otp required" with `data: {code,
     * challenge, whatsapp, expired_at}`: a code to send from the account's WhatsApp, then poll sign_in/whatsapp.
     * Otherwise answers `id_token` (the JWT),
     * `expired_at` (RFC 3339 date-time) and `user` (the signed-in user), either at the top level
     * or inside the backend's `data` envelope. Wrong credentials answer a 4xx status.
     */
    @POST("buyer/users/sign_in")
    suspend fun signIn(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Buyer registration. Body: `name`, `username`, `mobile_phone`, `password`
     * (base64 of the UTF-8 password) and `referral_code` (all strings). Answers the new user, shaped
     * like `user` of sign-in, either at the top level or inside the backend's `data` envelope.
     * A 4xx status carries the reason in `message`.
     */
    @POST("buyer/users")
    suspend fun signUp(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Polled after sign-in answered 202 with a code (no JWT). Body: `login` (as for sign-in) and
     * `challenge` (from the 202). Answers 202 "waiting for the code from whatsapp" until the user sent the code
     * from the account's WhatsApp, then 201 like sign-in (which also confirms the buyer's mobile phone); 410 "code
     * expired", 422 "login otp failed" for a challenge that isn't the account's current one.
     */
    @POST("buyer/users/sign_in/whatsapp")
    suspend fun signInWhatsapp(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Asks for a code for the signed-in buyer to send from their WhatsApp to confirm the mobile phone (JWT required,
     * no body). Answers 200 with `data: {code, challenge, whatsapp, expired_at}`, or 200 "mobile phone already
     * confirmed" without data.
     */
    @POST("buyer/users/mobile_phone/confirmation")
    suspend fun requestMobilePhoneConfirmation(): Response<Map<String, Any?>>

    /**
     * Polled after mobile_phone/confirmation (JWT required). Body: `challenge`. Answers 202 "waiting for the
     * code from whatsapp", then 200 with the updated user in `data` (or 200 "mobile phone already confirmed"
     * without data); 410 "code expired", 422 "mobile phone confirmation failed" for a stale challenge.
     */
    @POST("buyer/users/mobile_phone/confirm")
    suspend fun confirmMobilePhone(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Asks for a code to send from the account's WhatsApp to unlock an account locked after too many failed sign-ins
     * (no JWT). Body: `login`. Answers 200 with `data: {code, challenge, whatsapp, expired_at}`; an unknown
     * login or an account that isn't locked gets a code that never confirms, so the answer looks the same.
     */
    @POST("buyer/users/unlock/request")
    suspend fun requestUnlock(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Polled after unlock/request (no JWT). Body: `login` and `challenge`. Answers 202 "waiting for the
     * code from whatsapp" (also for an unknown login or a stale challenge), then 200 "account unlocked
     * successfully"; 410 "code expired".
     */
    @POST("buyer/users/unlock")
    suspend fun unlock(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Asks for a code to send from the account's WhatsApp to reset a forgotten password (no JWT). Body:
     * `login`. Answers 200 with `data: {code, challenge, whatsapp, expired_at}`; an unknown login gets a
     * code that never confirms.
     */
    @POST("buyer/users/password_reset")
    suspend fun requestPasswordReset(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

    /**
     * Polled after password_reset with the new password (no JWT). Body: `login`, `challenge` and
     * `password` (base64 of the new password, at least 8 characters). Answers 202 "waiting for the code from
     * whatsapp" (also for an unknown login or a stale challenge), then 200 "password reset successfully", which also
     * unlocks the account and signs it out everywhere; 410 "code expired"; 400 for a short password.
     */
    @POST("buyer/users/password_reset/confirm")
    suspend fun resetPassword(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Any?>>

}
