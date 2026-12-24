package id.laukpauk.data.model.setting

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** The store settings the buyer app uses (`GET buyer/setting`). */
@JsonClass(generateAdapter = true)
class BuyerSetting {
    /** Vouchers can be used at checkout. */
    @Json(name = "voucher_enabled") var voucherEnabled: Boolean = false
    /** Rupiah per kilometre; the delivery cost is `distance_km` of the address times this. */
    @Json(name = "delivery_cost_per_km") var deliveryCostPerKm: Long = 0
    /** Farthest delivery distance in km (the backend refuses addresses beyond it). */
    @Json(name = "delivery_max_distance_km") var deliveryMaxDistanceKm: Long = 0
    /** The store's WhatsApp number in E.164 (`+62...`): "Hubungi Kami" and payment confirmations. */
    @Json(name = "whatsapp_phone_number") var whatsappPhoneNumber: String? = null
    /** The store's Telegram number in E.164, or empty: "Hubungi Kami" when [messagingChannel] is telegram. */
    @Json(name = "telegram_phone_number") var telegramPhoneNumber: String? = null
    /** Where codes go (the backend's MESSAGING_CHANNEL): whatsapp, or telegram; an older backend answers none. */
    @Json(name = "messaging_channel") var messagingChannel: String? = null
    /** The bank account buyers transfer to, and its holder. */
    @Json(name = "bank_account_number") var bankAccountNumber: String? = null
    @Json(name = "bank_account_holder") var bankAccountHolder: String? = null
    @Json(name = "privacy_policy_url") var privacyPolicyUrl: String? = null
    /** The least a buyer can move from the wallet to a bank account ("Tarik Dana"). */
    @Json(name = "minimum_payout_amount") var minimumPayoutAmount: Long = 0
    /** Referral codes earn points. */
    @Json(name = "referral_points_enabled") var referralPointsEnabled: Boolean = false
    /** Points the code owner earns in all (the sum of its per-transaction slots). */
    @Json(name = "referrer_points_amount") var referrerPointsAmount: Long = 0
    /** Points for the buyer who uses a referral code (0 = none). */
    @Json(name = "referee_points") var refereePoints: Long = 0

    /** [whatsappPhoneNumber] as wa.me wants it (digits only); "" when there is none. */
    fun whatsappDigits(): String = digits(whatsappPhoneNumber)

    /** The backend sends codes through Telegram. */
    val isTelegram: Boolean
        get() = messagingChannel == "telegram"

    /**
     * "Hubungi Kami": the store's Telegram (t.me/+number) when codes go through Telegram and it has a Telegram number,
     * otherwise its WhatsApp (wa.me); null when there is neither.
     */
    fun contact(): Contact? {
        val telegram = digits(telegramPhoneNumber)
        val whatsapp = whatsappDigits()
        return when {
            isTelegram && telegram.isNotEmpty() -> Contact(true, "https://t.me/+$telegram")
            whatsapp.isNotEmpty() -> Contact(false, "https://wa.me/$whatsapp")
            else -> null
        }
    }

    private fun digits(phoneNumber: String?): String = phoneNumber?.replace(Regex("\\D"), "") ?: ""

    /** A way to chat with the store: the app (Telegram or WhatsApp) and the link that opens it. */
    class Contact(val telegram: Boolean, val url: String)
}
