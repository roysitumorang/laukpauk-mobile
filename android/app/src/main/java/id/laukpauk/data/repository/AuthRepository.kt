package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.remote.AuthApi
import id.laukpauk.data.remote.UserApi
import id.laukpauk.util.Json
import okio.ByteString.Companion.encodeUtf8

/**
 * Login, registration, OTP confirmation, user verification and password recovery. A successful login / OTP
 * confirmation stores the session, registers the device for push notifications and refreshes the cart and
 * notification badges.
 */
class AuthRepository(
    deps: RepositoryDeps,
    private val cart: CartRepository,
    private val notification: NotificationRepository,
    private val push: PushRepository,
) : BaseRepository(deps) {

    /**
     * Outcome of [login].
     *
     * @property authenticated false: wrong phone/password combination.
     * @property message The backend's `message` when it refused (e.g. a locked account); empty otherwise.
     * @property phoneConfirmed The buyer's mobile phone is confirmed (`user.mobile_phone_confirmed_at` set).
     * @property otp The password is right but the user must also send this code from the account's WhatsApp (202 "otp
     * required"); null otherwise.
     */
    class LoginResult internal constructor(
        @JvmField val authenticated: Boolean,
        @JvmField val message: String = "",
        @JvmField val phoneConfirmed: Boolean = false,
        @JvmField val otp: WhatsappCode? = null,
    )

    /**
     * Outcome of [register].
     *
     * @property failed true when the server refused the registration (a 4xx answer) or sent no user.
     */
    class RegisterResult internal constructor(
        @JvmField val success: Boolean,
        @JvmField val failed: Boolean,
        @JvmField val message: String,
    )

    private val api: AuthApi = api(AuthApi::class.java)
    private val userApi: UserApi = api(UserApi::class.java)

    /**
     * POST buyer/users/sign_in; on success the session (JWT, its expiry and the current user) is saved and the badges
     * refreshed. A 4xx answer means the login or password is wrong. The password is always sent base64-encoded
     * (standard alphabet, of its UTF-8 bytes), never as typed.
     */
    fun login(login: String?, password: String?, callback: ResultCallback<LoginResult>) {
        enqueue(api.signIn(body("login", loginValue(login), "password", base64(password))), { body ->
            // 202 "otp required": the code to send from the account's WhatsApp
            saveSession(body) ?: LoginResult(
                false,
                otp = if (hasMessage(body, MESSAGE_OTP_REQUIRED)) codeOf(body) else null,
            )
        }) { r ->
            callback.onResult(if (isRefusal(r)) Resource.success(LoginResult(false, r.message.orEmpty())) else r)
        }
    }

    /** Stores the session of a sign-in's answer; null when it has none. */
    private fun saveSession(body: Map<String, Any?>?): LoginResult? {
        val payload = payloadOf(body)
        val idToken = Json.str(payload, "id_token")
        val user = Json.objectOrNull(payload, "user")
        if (idToken.isEmpty() || user == null) {
            return null
        }
        session.saveSignIn(idToken, Json.strOrNull(payload, "expired_at"), user)
        push.onSignedIn()
        cart.refreshCartCount()
        notification.refreshUnreadCount()
        return LoginResult(true, phoneConfirmed = user["mobile_phone_confirmed_at"] != null)
    }

    /**
     * POST buyer/users (buyer registration). On success the new user's id is kept for the OTP confirmation that
     * follows. The password is sent base64-encoded, like sign-in's; an empty referral code is left out. A 4xx answer
     * is a refusal whose reason is the server's message.
     */
    fun register(
        name: String?,
        username: String?,
        mobilePhone: String?,
        password: String?,
        referralCode: String?,
        callback: ResultCallback<RegisterResult>,
    ) {
        val request = body(
            "name", name,
            "username", username,
            "mobile_phone", mobilePhone,
            "password", base64(password),
            "referral_code", referralCode?.trim()?.takeIf { it.isNotEmpty() },
        )
        enqueue(api.signUp(request), { body ->
            val userId = Json.str(payloadOf(body), "id")
            if (userId.isNotEmpty()) {
                prefs.setBool("otpHasSent", true)
                prefs.setBool(OTP_CONFIRMED, false)
                session.currentUserID = userId
            }
            RegisterResult(userId.isNotEmpty(), userId.isEmpty(), "")
        }) { r ->
            val refused = isRefusal(r)
            callback.onResult(if (refused) Resource.success(RegisterResult(false, true, r.message.orEmpty())) else r)
        }
    }

    /**
     * POST buyer/users/sign_in/whatsapp, polled after sign-in answered a code. DONE with the session saved (as for
     * sign-in) once the user sent the code from the account's WhatsApp, WAITING before, EXPIRED once it expired or a
     * newer code replaced it, REFUSED (e.g. the account locked meanwhile) with the backend's message.
     */
    fun signInWhatsapp(login: String?, challenge: String?, callback: ResultCallback<CodeWait<LoginResult>>) {
        enqueue(api.signInWhatsapp(body("login", loginValue(login), "challenge", challenge)), { body ->
            if (isWaiting(body)) {
                return@enqueue CodeWait.waiting()
            }
            val signedIn = saveSession(body) ?: return@enqueue CodeWait.refused("")
            if (signedIn.phoneConfirmed) {
                prefs.setBool(OTP_CONFIRMED, true)
            }
            CodeWait.done(signedIn)
        }) { callback.onResult(codeWaitError(it)) }
    }

    /**
     * POST buyer/users/mobile_phone/confirmation: a code for the signed-in buyer to send from their WhatsApp. null
     * data means the phone is already confirmed.
     */
    fun requestMobilePhoneConfirmation(callback: ResultCallback<WhatsappCode>) {
        enqueue(api.requestMobilePhoneConfirmation(), { body ->
            val otp = codeOf(body)
            if (otp == null) {
                prefs.setBool(OTP_CONFIRMED, true)
            }
            otp
        }, callback)
    }

    /**
     * POST buyer/users/mobile_phone/confirm, polled after mobile_phone/confirmation. DONE once the code came from the
     * buyer's WhatsApp (the returned user is stored), WAITING before, EXPIRED once it expired or was replaced.
     */
    fun confirmMobilePhone(challenge: String?, callback: ResultCallback<CodeWait<Boolean>>) {
        enqueue(api.confirmMobilePhone(body("challenge", challenge)), { body ->
            if (isWaiting(body)) {
                return@enqueue CodeWait.waiting()
            }
            Json.objectOrNull(body, "data")?.let { session.updateCurrentUser(it) }
            prefs.setBool(OTP_CONFIRMED, true)
            CodeWait.done(true)
        }) { callback.onResult(codeWaitError(it)) }
    }

    /** POST buyer/users/unlock/request with the login (normalized like sign-in's): a code to unlock the account. */
    fun requestUnlock(login: String?, callback: ResultCallback<WhatsappCode>) {
        enqueue(api.requestUnlock(body("login", loginValue(login))), { codeOf(it) }, callback)
    }

    /** POST buyer/users/unlock, polled after unlock/request: DONE once unlocked, WAITING before, EXPIRED after. */
    fun unlock(login: String?, challenge: String?, callback: ResultCallback<CodeWait<Boolean>>) {
        enqueue(api.unlock(body("login", loginValue(login), "challenge", challenge)), { waitingOrDone(it) }) {
            callback.onResult(codeWaitError(it))
        }
    }

    /** POST buyer/users/password_reset with the login: a code to reset the password. */
    fun requestPasswordReset(login: String?, callback: ResultCallback<WhatsappCode>) {
        enqueue(api.requestPasswordReset(body("login", loginValue(login))), { codeOf(it) }, callback)
    }

    /**
     * POST buyer/users/password_reset/confirm with the new password (base64-encoded), polled after password_reset:
     * DONE once the password is set, WAITING before, EXPIRED after, REFUSED for a password the backend refuses.
     */
    fun resetPassword(
        login: String?,
        challenge: String?,
        password: String?,
        callback: ResultCallback<CodeWait<Boolean>>,
    ) {
        val request = body("login", loginValue(login), "challenge", challenge, "password", base64(password))
        enqueue(api.resetPassword(request), { waitingOrDone(it) }) { callback.onResult(codeWaitError(it)) }
    }

    /** The signed-in user's phone number (null when unknown). */
    fun getPhoneNumber(callback: ResultCallback<String>) {
        enqueue(userApi.me(), { it?.data?.phoneNumber }, callback)
    }

    companion object {
        /** The backend's answer (202) to a right password when a WhatsApp code is needed too. */
        private const val MESSAGE_OTP_REQUIRED = "otp required"

        /** The backend's answer (202) to a poll while the code hasn't come from the account's WhatsApp. */
        private const val MESSAGE_CODE_WAITING = "waiting for the code from whatsapp"

        /** Stored flag: the registration's phone is confirmed (see [StartupRepository]). */
        private const val OTP_CONFIRMED = "otpHasConfirmed"

        /** The backend wraps the payload in "data"; a bare payload is accepted too. */
        private fun payloadOf(body: Map<String, Any?>?): Map<String, Any?>? = Json.objectOrNull(body, "data") ?: body

        private fun hasMessage(body: Map<String, Any?>?, message: String): Boolean = Json.str(body, "message") == message

        /** The code of an answer's `data`; null when it has none. */
        internal fun codeOf(body: Map<String, Any?>?): WhatsappCode? = WhatsappCode.from(Json.objectOrNull(body, "data"))

        internal fun isWaiting(body: Map<String, Any?>?): Boolean = hasMessage(body, MESSAGE_CODE_WAITING)

        private fun waitingOrDone(body: Map<String, Any?>?): CodeWait<Boolean> =
            if (isWaiting(body)) CodeWait.waiting() else CodeWait.done(true)

        private fun isRefusal(r: Resource<*>): Boolean = r.isError && r.code in 400..499

        /**
         * A poll's failure: 410 (expired) and 422 (a challenge that isn't current) mean asking for a new code, another
         * 4xx is the backend's refusal, anything else (no connection) stays an error, so the poll is asked again.
         */
        internal fun <T> codeWaitError(r: Resource<CodeWait<T>>): Resource<CodeWait<T>> = when {
            !isRefusal(r) -> r
            r.code == 410 || r.code == 422 -> Resource.success(CodeWait.expired())
            else -> Resource.success(CodeWait.refused(r.message))
        }

        /**
         * The `login` sent to sign-in. The backend matches it exactly against the username and the mobile phone, which
         * it stores in E.164 (`+62812...`); so a phone number typed as `0812...`, `62812...`, `812...` or with
         * spaces/dashes is sent as `+62812...`. Anything else (a username) is sent trimmed and lower-cased.
         */
        internal fun loginValue(login: String?): String {
            val text = login.orEmpty().trim()
            val number = text.replace(Regex("[\\s().-]"), "")
            return when {
                !Regex("\\+?\\d+").matches(number) -> text.lowercase()
                number.startsWith("+") -> number
                number.startsWith("0") -> "+62" + number.substring(1)
                number.startsWith("62") -> "+$number"
                else -> "+62$number"
            }
        }

        /** Standard base64 (with padding, no line breaks) of the text's UTF-8 bytes. */
        internal fun base64(text: String?): String = text.orEmpty().encodeUtf8().base64()
    }
}
