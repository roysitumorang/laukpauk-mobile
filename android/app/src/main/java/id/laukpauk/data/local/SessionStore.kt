package id.laukpauk.data.local

import id.laukpauk.BuildConfig
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.util.Json
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/**
 * The signed-in session and the values the app keeps between launches (auth token, user id, saved delivery
 * address/schedule, ...), stored through [Prefs]. Pure storage: no network calls (those live in the repositories).
 */
class SessionStore(private val prefs: Prefs) {

    init {
        renameOldKeys()
    }

    /**
     * Keys of older versions (Indonesian names) renamed in place, so an update keeps the session, the saved delivery
     * selection and the skipped registration code; runs at every start, a no-op once done.
     */
    private fun renameOldKeys() {
        prefs.rename("idUser", KEY_USER_ID)
        prefs.rename("lewatiOTPRegistrasi", KEY_SKIP_REGISTRATION_OTP)
        prefs.rename("isAlamatDeliveryDanJadwalDeliverySet", KEY_DELIVERY_SET)
        prefs.rename("savedAlamat", KEY_SAVED_ADDRESS)
        prefs.rename("savedJadwalDeliveryCode", KEY_SAVED_SCHEDULE_CODE)
        prefs.rename("coppiedLatitude", KEY_COPIED_LATITUDE)
        prefs.rename("coppiedLongitude", KEY_COPIED_LONGITUDE)
        prefs.rename("coppiedAlamat", KEY_COPIED_ADDRESS)
        prefs.rename("coppiedJadwalDeliveryCode", KEY_COPIED_SCHEDULE_CODE)
        prefs.rename("historiPencarian", "searchHistory")
        renameSchedule("savedJadwalDeliveryMap", KEY_SAVED_SCHEDULE)
        renameSchedule("coppiedJadwalDeliveryMap", KEY_COPIED_SCHEDULE)
        // the anonymous cart code of older versions: the cart belongs to the signed-in buyer now
        prefs.remove("cartCode")
    }

    /** A saved schedule (JSON) under its old key and with its old field names, moved to [to]. */
    private fun renameSchedule(from: String, to: String) {
        val encoded = prefs.getString(from) ?: return
        prefs.remove(from)
        val parsed = Json.parse(encoded)
        if (!prefs.contains(to) && Json.isObject(parsed)) {
            prefs.setString(to, Json.toJson(DeliverySchedule.renameOldFields(Json.obj(parsed))))
        }
    }

    val isDeliveryAddressAndScheduleSet: Boolean
        get() = prefs.getBool(KEY_DELIVERY_SET, false)

    /** Latitude of the saved delivery address; null when none. */
    val savedLatitude: String?
        get() = prefs.getString(KEY_SAVED_LATITUDE)

    /** Longitude of the saved delivery address; null when none. */
    val savedLongitude: String?
        get() = prefs.getString(KEY_SAVED_LONGITUDE)

    /** The session JWT; "" when signed out or when the token has passed its expiry. */
    val authToken: String
        get() {
            val expiredAt = authTokenExpiredAt()
            return if (expiredAt != null && Instant.now() >= expiredAt) "" else prefs.getString(KEY_AUTH_TOKEN, "")
        }

    /** When the session JWT expires (sign-in's `expired_at`); null when unknown. */
    private fun authTokenExpiredAt(): Instant? = try {
        prefs.getString(KEY_EXPIRED_AT)?.let { OffsetDateTime.parse(it).toInstant() }
    } catch (e: DateTimeParseException) {
        null
    }

    /** The signed-in user as sign-in answered it (`user`); null when signed out or unknown. */
    private fun currentUser(): Map<String, Any?>? {
        if (authToken.isEmpty()) {
            return null
        }
        val user = Json.parse(prefs.getString(KEY_CURRENT_USER))
        return if (Json.isObject(user)) Json.obj(user) else null
    }

    /** True when the signed-in buyer's mobile phone is confirmed (`mobile_phone_confirmed_at` set). */
    val isMobilePhoneConfirmed: Boolean
        get() = currentUser()?.get("mobile_phone_confirmed_at") != null

    /** Stores a sign-in: the JWT, its expiry (RFC 3339, may be null) and the current user. */
    @Synchronized
    fun saveSignIn(idToken: String, expiredAt: String?, user: Map<String, *>) {
        prefs.setString(KEY_AUTH_TOKEN, idToken)
        prefs.setString(KEY_EXPIRED_AT, expiredAt?.takeIf { it.isNotEmpty() })
        prefs.setString(KEY_CURRENT_USER, Json.toJson(user))
        prefs.setString(KEY_USER_ID, Json.str(user, "id"))
    }

    /** Replaces the stored current user (e.g. after the phone was confirmed); the JWT stays. */
    fun updateCurrentUser(user: Map<String, *>) {
        prefs.setString(KEY_CURRENT_USER, Json.toJson(user))
    }

    /**
     * The backend refused a request (`401`: "missing or invalid API key", "JWT is expired", ...) that was sent with
     * [sentToken] ("" when none was sent, e.g. the stored one had expired): forgets the stored session, unless it was
     * replaced by a newer sign-in meanwhile. True when a session was forgotten, so only the first of several refused
     * requests reports it.
     */
    @Synchronized
    fun expireSignIn(sentToken: String): Boolean {
        val stored = prefs.getString(KEY_AUTH_TOKEN, "")
        if (stored.isEmpty() || (sentToken.isNotEmpty() && sentToken != stored)) {
            return false
        }
        clearSignIn()
        return true
    }

    /** Forgets the JWT, its expiry and the current user (sign-out, or a session that starts another way). */
    @Synchronized
    fun clearSignIn() {
        prefs.remove(KEY_AUTH_TOKEN)
        prefs.remove(KEY_EXPIRED_AT)
        prefs.remove(KEY_CURRENT_USER)
    }

    /** The user's ID; "" when unknown. A sign-up sets it before its first sign-in. */
    var currentUserID: String
        get() = prefs.getString(KEY_USER_ID, "")
        set(value) = prefs.setString(KEY_USER_ID, value)

    /** The ID of the voucher chosen for the next order; null when none. */
    var usedVoucher: String?
        get() = prefs.getString(KEY_USED_VOUCHER)
        set(value) = prefs.setString(KEY_USED_VOUCHER, value)

    fun clearUsedVoucher() {
        prefs.remove(KEY_USED_VOUCHER)
    }

    /** The saved delivery schedule (JSON map) or null. */
    fun savedDeliveryScheduleMap(): MutableMap<String, Any?>? {
        val schedule = Json.parse(prefs.getString(KEY_SAVED_SCHEDULE))
        return if (Json.isObject(schedule)) Json.obj(schedule) else null
    }

    fun skipRegistrationOtp() {
        prefs.setBool(KEY_SKIP_REGISTRATION_OTP, true)
    }

    val isRegistrationOtpPassed: Boolean
        get() = prefs.getBool(KEY_SKIP_REGISTRATION_OTP, false)

    /** The app's versionCode as a string. */
    val buildNumber: String
        get() = BuildConfig.VERSION_CODE.toString()

    companion object {
        private const val KEY_AUTH_TOKEN = "authToken"
        private const val KEY_EXPIRED_AT = "authTokenExpiredAt"
        private const val KEY_CURRENT_USER = "currentUser"
        private const val KEY_USED_VOUCHER = "usedVoucher"
        const val KEY_USER_ID = "userId"
        const val KEY_SKIP_REGISTRATION_OTP = "skipRegistrationOtp"

        // the buyer's delivery address and schedule (DeliveryRepository): the saved one, and the copy kept while the
        // buyer changes it
        const val KEY_DELIVERY_SET = "isDeliveryAddressAndScheduleSet"
        const val KEY_SAVED_LATITUDE = "savedLatitude"
        const val KEY_SAVED_LONGITUDE = "savedLongitude"
        const val KEY_SAVED_ADDRESS = "savedAddress"
        const val KEY_SAVED_SCHEDULE_CODE = "savedDeliveryScheduleCode"
        const val KEY_SAVED_SCHEDULE = "savedDeliverySchedule"
        const val KEY_COPIED_LATITUDE = "copiedLatitude"
        const val KEY_COPIED_LONGITUDE = "copiedLongitude"
        const val KEY_COPIED_ADDRESS = "copiedAddress"
        const val KEY_COPIED_SCHEDULE_CODE = "copiedDeliveryScheduleCode"
        const val KEY_COPIED_SCHEDULE = "copiedDeliverySchedule"
    }
}
