package id.laukpauk.data.model.delivery;

import java.util.Map;

import androidx.annotation.Nullable;


import id.laukpauk.util.Json;

/**
 * One delivery schedule option: a delivery time of {@code GET buyer/delivery_plans/now}, built by
 * {@link DeliveryPlans}. {@link #raw} is stored as the saved delivery schedule (SessionStore.KEY_SAVED_SCHEDULE); the
 * expiry check reads its {@link #KEY_DELIVERY_TIME}.
 */
public final class DeliverySchedule {
    /** Key of the slot's start time (RFC 3339) in {@link #raw} for the options of {@code GET buyer/delivery_plans/now}. */
    public static final String KEY_DELIVERY_TIME = "delivery_time";
    public static final String KEY_CODE = "code";
    public static final String KEY_DAY = "day";
    public static final String KEY_SESSION = "session";
    public static final String KEY_TIME_RANGE = "time_range";
    public static final String KEY_IS_FULL = "is_full";
    public static final String KEY_IS_OPENED = "is_opened";
    public static final String KEY_DELIVERY_PLAN_ID = "delivery_plan_id";
    public static final String KEY_DELIVERY_PLAN_NAME = "delivery_plan_name";

    public final Map<String, Object> raw;
    @Nullable public final String code;
    public final String day;
    public final String session;
    public final String timeRange;
    public final boolean isFull;
    public final boolean isOpened;

    public DeliverySchedule(Map<String, Object> raw) {
        this.raw = raw;
        this.code = Json.strOrNull(raw, KEY_CODE);
        this.day = Json.str(raw, KEY_DAY);
        this.session = Json.str(raw, KEY_SESSION);
        this.timeRange = Json.str(raw, KEY_TIME_RANGE);
        this.isFull = Json.bool(raw, KEY_IS_FULL);
        this.isOpened = Json.bool(raw, KEY_IS_OPENED);
    }

    /**
     * A schedule saved by an earlier version, with the Flutter app's field names (kode, sessi, rentangWaktu, isFull,
     * isOpened; setOn is dropped), renamed in place.
     */
    public static Map<String, Object> renameLegacyFields(Map<String, Object> saved) {
        String[][] names = {
                {"kode", KEY_CODE}, {"sessi", KEY_SESSION}, {"rentangWaktu", KEY_TIME_RANGE},
                {"isFull", KEY_IS_FULL}, {"isOpened", KEY_IS_OPENED},
        };
        for (String[] name : names) {
            if (saved.containsKey(name[0])) {
                Object value = saved.remove(name[0]);
                saved.putIfAbsent(name[1], value);
            }
        }
        saved.remove("setOn");
        return saved;
    }

    /**
     * Identity used to mark the selected tile: the delivery time of a delivery plan option, otherwise "Besok Pagi"
     * style (legacy readAbleJadwalPengantaran).
     */
    public String readable() {
        return code != null && raw.containsKey(KEY_DELIVERY_TIME) ? code : day + " " + session;
    }

    /** Legacy: tappable only when neither full nor closed. */
    public boolean isSelectable() {
        return !isFull && isOpened;
    }
}
