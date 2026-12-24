package id.laukpauk.data.model.account

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * The signed-in buyer: `data` of `GET buyer/users/me`, including the wallet and points. Only the
 * keys the app uses are declared.
 */
@JsonClass(generateAdapter = true)
class UserDetail {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    @JvmField var username: String? = null
    /** E.164, e.g. +6281234567890. */
    @Json(name = "mobile_phone") @JvmField var phoneNumber: String? = null
    @Json(name = "mobile_phone_confirmed_at") @JvmField var mobilePhoneConfirmedAt: String? = null
    /** Full URL of the photo (`photo_url`; `photo` is its file name). */
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @Json(name = "referral_code") @JvmField var referralCode: String? = null
    /** RFC 3339. */
    @Json(name = "created_at") @JvmField var createdAt: String? = null
    /** Wallet (dompet) balance in rupiah; null when the backend has none. */
    @JvmField var wallet: Long? = null
    /** The buyer's points (poin); null when the backend has none. */
    @Json(name = "points") @JvmField var points: Long? = null
    /** Notifications queued to the buyer and not read yet (the bell badge). */
    @Json(name = "unread_notifications") @JvmField var unreadNotifications: Long = 0

    fun walletOrZero(): Long = wallet ?: 0

    fun pointsOrZero(): Long = points ?: 0
}
