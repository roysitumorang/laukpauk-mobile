package id.laukpauk.data.model.checkout;

import com.squareup.moshi.Json;

/** The saved delivery schedule (SessionStore.KEY_SAVED_SCHEDULE, written by DeliverySchedule's raw map). */
public class ShippingSchedule {
    public String code;
    public String day;
    public String session;
    @Json(name = "time_range")
    public String timeRange;
    /** The plan's delivery time, exactly as {@code GET buyer/delivery_plans/now} sent it. */
    @Json(name = "delivery_time")
    public String deliveryTime;
}
