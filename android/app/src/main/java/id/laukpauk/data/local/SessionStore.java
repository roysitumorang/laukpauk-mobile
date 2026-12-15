package id.laukpauk.data.local;

import java.util.Map;

import id.laukpauk.util.Json;
import androidx.annotation.Nullable;
import androidx.core.content.pm.PackageInfoCompat;
import android.content.Context;
import android.content.pm.PackageInfo;


import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

import id.laukpauk.BuildConfig;
import id.laukpauk.data.model.delivery.DeliverySchedule;

/**
 * The signed-in session and the values the app keeps between launches (auth token, user id, saved delivery
 * address/schedule, ...), stored in Flutter's SharedPreferences file so users stay logged in
 * after updating from the Flutter build. Pure storage: no network calls (those live in the repositories).
 */
public final class SessionStore {

    private static final String KEY_EXPIRED_AT = "authTokenExpiredAt";
    private static final String KEY_CURRENT_USER = "currentUser";
    public static final String KEY_USER_ID = "userId";
    public static final String KEY_SKIP_REGISTRATION_OTP = "skipRegistrationOtp";

    // the buyer's delivery address and schedule (DeliveryRepository): the saved one, and the copy kept while the
    // buyer changes it
    public static final String KEY_DELIVERY_SET = "isDeliveryAddressAndScheduleSet";
    public static final String KEY_SAVED_LATITUDE = "savedLatitude";
    public static final String KEY_SAVED_LONGITUDE = "savedLongitude";
    public static final String KEY_SAVED_ADDRESS = "savedAddress";
    public static final String KEY_SAVED_SCHEDULE_CODE = "savedDeliveryScheduleCode";
    public static final String KEY_SAVED_SCHEDULE = "savedDeliverySchedule";
    public static final String KEY_COPIED_LATITUDE = "copiedLatitude";
    public static final String KEY_COPIED_LONGITUDE = "copiedLongitude";
    public static final String KEY_COPIED_ADDRESS = "copiedAddress";
    public static final String KEY_COPIED_SCHEDULE_CODE = "copiedDeliveryScheduleCode";
    public static final String KEY_COPIED_SCHEDULE = "copiedDeliverySchedule";

    public SessionStore(Context context, Prefs prefs) {
        this.context = context;
        this.prefs = prefs;
        renameLegacyKeys();
    }

    /**
     * Keys of earlier versions (the Flutter app's Indonesian names) renamed in place, so an update keeps the
     * session, the saved delivery selection and the skipped registration code; runs at every start, a no-op once
     * done.
     */
    private void renameLegacyKeys() {
        prefs.rename("idUser", KEY_USER_ID);
        prefs.rename("lewatiOTPRegistrasi", KEY_SKIP_REGISTRATION_OTP);
        prefs.rename("isAlamatDeliveryDanJadwalDeliverySet", KEY_DELIVERY_SET);
        prefs.rename("savedAlamat", KEY_SAVED_ADDRESS);
        prefs.rename("savedJadwalDeliveryCode", KEY_SAVED_SCHEDULE_CODE);
        prefs.rename("coppiedLatitude", KEY_COPIED_LATITUDE);
        prefs.rename("coppiedLongitude", KEY_COPIED_LONGITUDE);
        prefs.rename("coppiedAlamat", KEY_COPIED_ADDRESS);
        prefs.rename("coppiedJadwalDeliveryCode", KEY_COPIED_SCHEDULE_CODE);
        prefs.rename("historiPencarian", "searchHistory");
        renameSchedule("savedJadwalDeliveryMap", KEY_SAVED_SCHEDULE);
        renameSchedule("coppiedJadwalDeliveryMap", KEY_COPIED_SCHEDULE);
        // the anonymous cart code of the Flutter app: the cart belongs to the signed-in buyer now
        prefs.remove("cartCode");
    }

    /** A saved schedule (JSON) under its old key and with its old field names, moved to {@code to}. */
    private void renameSchedule(String from, String to) {
        String encoded = prefs.getString(from);
        if (encoded == null) {
            return;
        }
        prefs.remove(from);
        Object parsed = Json.parse(encoded);
        if (!prefs.contains(to) && Json.isObject(parsed)) {
            prefs.setString(to, Json.toJson(DeliverySchedule.renameLegacyFields(Json.obj(parsed))));
        }
    }
    private final Context context;
    private final Prefs prefs;


    public boolean isDeliveryAddressAndScheduleSet() {
        return prefs.getBool(KEY_DELIVERY_SET, false);
    }

    /** Latitude of the saved delivery address; null when none. */
    @Nullable
    public String getSavedLatitude() {
        return prefs.getString(KEY_SAVED_LATITUDE);
    }

    /** Longitude of the saved delivery address; null when none. */
    @Nullable
    public String getSavedLongitude() {
        return prefs.getString(KEY_SAVED_LONGITUDE);
    }

    /** The session JWT; "" when signed out or when the token has passed its expiry. */
    public String getAuthToken() {
        Instant expiredAt = getAuthTokenExpiredAt();
        if (expiredAt != null && !Instant.now().isBefore(expiredAt)) {
            return "";
        }
        return prefs.getString("authToken", "");
    }

    /** When the session JWT expires (sign-in's {@code expired_at}); null when unknown. */
    @Nullable
    public Instant getAuthTokenExpiredAt() {
        String text = prefs.getString(KEY_EXPIRED_AT);
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** The signed-in user as sign-in answered it ({@code user}); null when signed out or unknown. */
    @Nullable
    public Map<String, Object> getCurrentUser() {
        if (getAuthToken().isEmpty()) {
            return null;
        }
        Object user = Json.parse(prefs.getString(KEY_CURRENT_USER));
        return Json.isObject(user) ? Json.obj(user) : null;
    }

    /** True when the signed-in buyer's mobile phone is confirmed ({@code mobile_phone_confirmed_at} set). */
    public boolean isMobilePhoneConfirmed() {
        Map<String, Object> user = getCurrentUser();
        return user != null && Json.get(user, "mobile_phone_confirmed_at") != null;
    }

    /** Stores a sign-in: the JWT, its expiry (RFC 3339, may be null) and the current user. */
    public synchronized void saveSignIn(String idToken, @Nullable String expiredAt, Map<String, Object> user) {
        prefs.setString("authToken", idToken);
        if (expiredAt == null || expiredAt.isEmpty()) {
            prefs.remove(KEY_EXPIRED_AT);
        } else {
            prefs.setString(KEY_EXPIRED_AT, expiredAt);
        }
        prefs.setString(KEY_CURRENT_USER, Json.toJson(user));
        prefs.setString(KEY_USER_ID, Json.str(user, "id", ""));
    }

    /** Replaces the stored current user (e.g. after the phone was confirmed); the JWT stays. */
    public void updateCurrentUser(Map<String, Object> user) {
        prefs.setString(KEY_CURRENT_USER, Json.toJson(user));
    }

    /**
     * The backend refused a request ({@code 401}: "missing or invalid API key", "JWT is expired", ...) that was sent
     * with {@code sentToken} ("" when none was sent, e.g. the stored one had expired): forgets the stored session,
     * unless it was replaced by a newer sign-in meanwhile. True when a session was forgotten, so only the first of
     * several refused requests reports it.
     */
    public synchronized boolean expireSignIn(String sentToken) {
        String stored = prefs.getString("authToken", "");
        if (stored.isEmpty() || (!sentToken.isEmpty() && !sentToken.equals(stored))) {
            return false;
        }
        clearSignIn();
        return true;
    }

    /** Forgets the JWT, its expiry and the current user (sign-out, or a session that starts another way). */
    public synchronized void clearSignIn() {
        prefs.remove("authToken");
        prefs.remove(KEY_EXPIRED_AT);
        prefs.remove(KEY_CURRENT_USER);
    }

    public String getCurrentUserID() {
        return prefs.getString(KEY_USER_ID, "");
    }

    /** Remembers the user ID of a sign-up, before its first sign-in. */
    public void setCurrentUserID(String userId) {
        prefs.setString(KEY_USER_ID, userId);
    }

    public String getUsedVoucher() {
        return prefs.getString("usedVoucher");
    }

    public void setUsedVoucher(String voucherId) {
        prefs.setString("usedVoucher", voucherId);
    }

    public void clearUsedVoucher() {
        prefs.remove("usedVoucher");
    }

    public String getApplicationID() {
        return "id.laukpauk";
    }


    /** The saved delivery schedule (JSON map) or null. */
    public Map<String, Object> savedDeliveryScheduleMap() {
        String encoded = prefs.getString(KEY_SAVED_SCHEDULE);
        if (encoded != null) {
            Object e = Json.parse(encoded);
            if (Json.isObject(e)) {
                return Json.obj(e);
            }
        }
        return null;
    }

    public void skipRegistrationOtp() {
        prefs.setBool(KEY_SKIP_REGISTRATION_OTP, true);
    }

    public boolean isRegistrationOtpPassed() {
        return prefs.getBool(KEY_SKIP_REGISTRATION_OTP, false);
    }

    /** The Android versionCode as a string (Flutter's PackageInfo.buildNumber). */
    public String getBuildNumber() {
        try {
            Context ctx = context;
            PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return String.valueOf(PackageInfoCompat.getLongVersionCode(info));
        } catch (Exception e) {
            return String.valueOf(BuildConfig.VERSION_CODE);
        }
    }
}
