package id.laukpauk.data.model.account;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

/**
 * The signed-in buyer: {@code data} of {@code GET buyer/users/me}, including the wallet and points. Only the
 * keys the app uses are declared.
 */
public class UserDetail {
    public String id;
    public String name;
    @Nullable public String username;
    /** E.164, e.g. +6281234567890. */
    @Json(name = "mobile_phone")
    public String phoneNumber;
    @Json(name = "mobile_phone_confirmed_at")
    @Nullable public String mobilePhoneConfirmedAt;
    /** Full URL of the photo ({@code photo_url}; {@code photo} is its file name). */
    @Json(name = "photo_url")
    @Nullable public String photo;
    @Json(name = "referral_code")
    @Nullable public String referralCode;
    /** RFC 3339. */
    @Json(name = "created_at")
    @Nullable public String createdAt;
    /** Wallet (dompet) balance in rupiah; null when the backend has none. */
    @Nullable public Long wallet;
    /** The buyer's points (poin); null when the backend has none. */
    @Json(name = "points")
    @Nullable public Long points;
    /** Notifications queued to the buyer and not read yet (the bell badge). */
    @Json(name = "unread_notifications")
    public long unreadNotifications;

    public long walletOrZero() {
        return wallet == null ? 0L : wallet;
    }

    public long pointsOrZero() {
        return points == null ? 0L : points;
    }
}
