package id.laukpauk.data.model.setting;

import com.squareup.moshi.Json;

/** The store settings the buyer app uses ({@code GET buyer/setting}). */
public class BuyerSetting {
    /** Vouchers can be used at checkout. */
    @Json(name = "voucher_enabled")
    public boolean voucherEnabled;
    /** Rupiah per kilometre; the delivery cost is {@code distance_km} of the address times this. */
    @Json(name = "delivery_cost_per_km")
    public long deliveryCostPerKm;
    /** Farthest delivery distance in km (the backend refuses addresses beyond it). */
    @Json(name = "delivery_max_distance_km")
    public long deliveryMaxDistanceKm;
    /** The store's WhatsApp number in E.164 ({@code +62...}): "Hubungi Kami" and payment confirmations. */
    @Json(name = "whatsapp_phone_number")
    public String whatsappPhoneNumber;
    /** The store's Telegram number in E.164, or empty: "Hubungi Kami" when {@link #messagingChannel} is telegram. */
    @Json(name = "telegram_phone_number")
    public String telegramPhoneNumber;
    /** Where codes go (the backend's MESSAGING_CHANNEL): whatsapp, or telegram; an older backend answers none. */
    @Json(name = "messaging_channel")
    public String messagingChannel;
    /** The bank account buyers transfer to, and its holder. */
    @Json(name = "bank_account_number")
    public String bankAccountNumber;
    @Json(name = "bank_account_holder")
    public String bankAccountHolder;
    @Json(name = "privacy_policy_url")
    public String privacyPolicyUrl;
    /** The least a buyer can move from the wallet to a bank account ("Tarik Dana"). */
    @Json(name = "minimum_payout_amount")
    public long minimumPayoutAmount;
    /** Referral codes earn points. */
    @Json(name = "referral_points_enabled")
    public boolean referralPointsEnabled;
    /** Points the code owner earns in all (the sum of its per-transaction slots). */
    @Json(name = "referrer_points_amount")
    public long referrerPointsAmount;
    /** Points for the buyer who uses a referral code (0 = none). */
    @Json(name = "referee_points")
    public long refereePoints;

    /** {@link #whatsappPhoneNumber} as wa.me wants it (digits only); "" when there is none. */
    public String whatsappDigits() {
        return whatsappPhoneNumber == null ? "" : whatsappPhoneNumber.replaceAll("\\D", "");
    }

    /** The backend sends codes through Telegram. */
    public boolean isTelegram() {
        return "telegram".equals(messagingChannel);
    }

    /**
     * "Hubungi Kami": the store's Telegram (t.me/+number) when codes go through Telegram and it has a Telegram number,
     * otherwise its WhatsApp (wa.me); null when there is neither.
     */
    public Contact contact() {
        String telegram = telegramPhoneNumber == null ? "" : telegramPhoneNumber.replaceAll("\\D", "");
        if (isTelegram() && !telegram.isEmpty()) {
            return new Contact(true, "https://t.me/+" + telegram);
        }
        String whatsapp = whatsappDigits();
        return whatsapp.isEmpty() ? null : new Contact(false, "https://wa.me/" + whatsapp);
    }

    /** A way to chat with the store: the app (Telegram or WhatsApp) and the link that opens it. */
    public static final class Contact {
        public final boolean telegram;
        public final String url;

        public Contact(boolean telegram, String url) {
            this.telegram = telegram;
            this.url = url;
        }
    }
}
