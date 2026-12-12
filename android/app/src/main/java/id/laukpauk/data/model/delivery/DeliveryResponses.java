package id.laukpauk.data.model.delivery;

import java.util.Map;

import com.squareup.moshi.Json;

import java.util.List;

/** Response wrappers of the delivery endpoints, including the backend's geocoding / place search. */
public final class DeliveryResponses {
    private DeliveryResponses() {}

    /** {@code GET buyer/delivery_plans/now}: the backend envelope; the plan is in {@code data}. */
    public static class PlanNow {
        @androidx.annotation.Nullable public DeliveryPlan data;
    }

    /** {@code GET buyer/geocode}: the address at a point, "" when unknown. */
    public static class Geocode {
        @androidx.annotation.Nullable public GeocodeData data;
    }

    public static class GeocodeData {
        @androidx.annotation.Nullable public String address;
    }

    /** {@code GET buyer/places}: up to 10 places matching the query. */
    public static class PlaceSearch {
        @androidx.annotation.Nullable public List<PlaceResult> data;
    }

    /** Coordinates are decimal strings ({@code "-6.1659849"}), like a delivery address's. */
    public static class PlaceResult {
        public String name;
        public String address;
        @androidx.annotation.Nullable public String latitude;
        @androidx.annotation.Nullable public String longitude;
    }
}
