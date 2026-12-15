package id.laukpauk.data.repository;

import java.util.Map;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import androidx.annotation.Nullable;


import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.local.SessionStore;
import id.laukpauk.data.model.delivery.DeliveryPlans;
import id.laukpauk.data.model.delivery.DeliveryResponses;
import id.laukpauk.data.model.delivery.DeliverySelection;
import id.laukpauk.data.model.delivery.DeliverySchedule;
import id.laukpauk.data.model.delivery.PlaceSuggestion;
import id.laukpauk.data.remote.DeliveryApi;
import id.laukpauk.util.Json;

/**
 * The buyer's delivery address + schedule ("ADJD"), stored on the device (legacy ADJDModel / HeaderModel
 * .setNewADJD / AppState.isADJDSet + deliveryAddress). Observed by the header, the product buy flow, the
 * cart and checkout.
 *
 * OWNER: the delivery slice. The public methods below are a CONTRACT used by other slices: keep their
 * signatures; add whatever else the delivery screens need (schedule list, reverse geocoding, ...).
 */
public class DeliveryRepository extends BaseRepository {

    /** Shown when the address text is unknown (legacy ADJDModel.defaultAlamat). */
    public static final String DEFAULT_ADDRESS = "Merdeka Walk Medan";

    private final MutableLiveData<DeliverySelection> selection = new MutableLiveData<>();

    private final DeliveryApi api;

    public DeliveryRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(DeliveryApi.class);
        selection.setValue(read());
    }

    /** The current selection; never null ({@link DeliverySelection#NOT_SET}). Observe it for changes. */
    public LiveData<DeliverySelection> selection() {
        return selection;
    }

    /** The current selection right now (main thread). */
    public DeliverySelection current() {
        DeliverySelection s = selection.getValue();
        return s != null ? s : DeliverySelection.NOT_SET;
    }

    /** Re-reads the stored selection and publishes it (main thread). */
    public void reload() {
        selection.setValue(read());
    }

    /**
     * Moves the saved address/schedule into the "copied*" keys (restorable if the buyer abandons choosing a new one), removes the saved ones, marks ADJD unset.
     */
    public void clear() {
        copy(SessionStore.KEY_SAVED_LATITUDE, SessionStore.KEY_COPIED_LATITUDE);
        copy(SessionStore.KEY_SAVED_LONGITUDE, SessionStore.KEY_COPIED_LONGITUDE);
        copy(SessionStore.KEY_SAVED_SCHEDULE_CODE, SessionStore.KEY_COPIED_SCHEDULE_CODE);
        copy(SessionStore.KEY_SAVED_SCHEDULE, SessionStore.KEY_COPIED_SCHEDULE);
        copy(SessionStore.KEY_SAVED_ADDRESS, SessionStore.KEY_COPIED_ADDRESS);
        prefs.remove(SessionStore.KEY_SAVED_LATITUDE);
        prefs.remove(SessionStore.KEY_SAVED_LONGITUDE);
        prefs.remove(SessionStore.KEY_SAVED_SCHEDULE_CODE);
        prefs.remove(SessionStore.KEY_SAVED_SCHEDULE);
        prefs.remove(SessionStore.KEY_SAVED_ADDRESS);
        prefs.setBool(SessionStore.KEY_DELIVERY_SET, false);
        reload();
    }

    /** Forgets the copied address/schedule. */
    public void clearCopied() {
        prefs.remove(SessionStore.KEY_COPIED_LATITUDE);
        prefs.remove(SessionStore.KEY_COPIED_LONGITUDE);
        prefs.remove(SessionStore.KEY_COPIED_SCHEDULE_CODE);
        prefs.remove(SessionStore.KEY_COPIED_SCHEDULE);
        prefs.remove(SessionStore.KEY_COPIED_ADDRESS);
    }


    // ------------------------------------------------------------------ schedule / geocoding / places

    /** True when the stored flag says an address + schedule were chosen (legacy isDeliveryAddressAndScheduleSet). */
    public boolean isSetNow() {
        return session.isDeliveryAddressAndScheduleSet();
    }

    /**
     * The schedules the (signed-in) buyer can choose from: the delivery times of the current delivery plan,
     * {@code GET buyer/delivery_plans/now}; empty when no plan covers now (404).
     */
    public void loadSchedule(ResultCallback<List<DeliverySchedule>> callback) {
        enqueue(api.deliveryPlanNow(), (DeliveryResponses.PlanNow body) ->
                DeliveryPlans.toSchedules(body == null ? null : body.data, ZonedDateTime.now()), r -> {
            if (!r.isSuccess() && r.code == 404) {
                callback.onResult(Resource.success(new ArrayList<DeliverySchedule>()));
            } else {
                callback.onResult(r);
            }
        });
    }

    /**
     * Legacy ADJDModel.reverseGeocoding: the formatted address of the first geocoding result, "Alamat Tidak diketahui"
     * when there is none; ERROR when the request failed.
     */
    public void reverseGeocode(String latitude, String longitude, ResultCallback<String> callback) {
        enqueue(api.reverseGeocode(latitude, longitude), body -> {
            if (body != null && body.data != null && body.data.address != null && !body.data.address.isEmpty()) {
                return body.data.address;
            }
            return "Alamat Tidak diketahui";
        }, callback);
    }

    /** Legacy CariGoogleMaps.getWilayahFromGMaps: the backend's place search (empty list for an empty query). */
    public void searchPlaces(String query, ResultCallback<List<PlaceSuggestion>> callback) {
        if (query == null || query.isEmpty()) {
            callback.onResult(Resource.success(new ArrayList<>()));
            return;
        }
        enqueue(api.searchPlaces(query), body -> {
            List<PlaceSuggestion> list = new ArrayList<>();
            if (body != null && body.data != null) {
                for (DeliveryResponses.PlaceResult r : body.data) {
                    if (r == null || r.latitude == null || r.longitude == null) {
                        continue;
                    }
                    // the suggestion only moves the map: the saved point is where the buyer leaves the pin
                    try {
                        list.add(new PlaceSuggestion(r.name != null ? r.name : "", r.address != null ? r.address : "",
                                Double.parseDouble(r.latitude), Double.parseDouble(r.longitude)));
                    } catch (NumberFormatException e) {
                        // an unreadable coordinate: left out
                    }
                }
            }
            return list;
        }, callback);
    }

    // ------------------------------------------------------------------ save (legacy HeaderModel.setNewADJD)

    /**
     * Legacy HeaderModel.setNewADJD. {@code completed} = the buyer chose address + schedule: saves them, marks ADJD
     * set and empties the server cart. Not completed: restores the copied selection when it is complete, otherwise
     * leaves ADJD unset. Calls {@link #reload()}; the callback
     * (main thread) gets true when a selection is set afterwards.
     */
    public void save(boolean completed, @Nullable String latitude, @Nullable String longitude,
                     @Nullable String deliveryScheduleCode, @Nullable String address, @Nullable Map<String, Object> deliveryScheduleMap,
                     ResultCallback<Boolean> callback) {
        String cLat = prefs.getString(SessionStore.KEY_COPIED_LATITUDE);
        String cLng = prefs.getString(SessionStore.KEY_COPIED_LONGITUDE);
        String cCode = prefs.getString(SessionStore.KEY_COPIED_SCHEDULE_CODE);
        String cAddress = prefs.getString(SessionStore.KEY_COPIED_ADDRESS);
        String cMap = prefs.getString(SessionStore.KEY_COPIED_SCHEDULE);
        boolean copiedComplete = cLat != null && cLng != null && cCode != null && cAddress != null && cMap != null;

        boolean isSet = completed || copiedComplete;
        String mapText = deliveryScheduleMap != null ? Json.toJson(deliveryScheduleMap) : null;
        if (!completed) {
            latitude = cLat;
            longitude = cLng;
            deliveryScheduleCode = cCode;
            address = cAddress;
            mapText = cMap;
        }
        if (isSet) {
            prefs.setBool(SessionStore.KEY_DELIVERY_SET, true);
            if (latitude != null) {
                prefs.setString(SessionStore.KEY_SAVED_LATITUDE, latitude);
            }
            if (longitude != null) {
                prefs.setString(SessionStore.KEY_SAVED_LONGITUDE, longitude);
            }
            if (deliveryScheduleCode != null) {
                prefs.setString(SessionStore.KEY_SAVED_SCHEDULE_CODE, deliveryScheduleCode);
            }
            if (mapText != null) {
                prefs.setString(SessionStore.KEY_SAVED_SCHEDULE, mapText);
            }
            if (address != null) {
                prefs.setString(SessionStore.KEY_SAVED_ADDRESS, address);
            }
        }
        reload();
        callback.onResult(Resource.success(current().isSet));
    }

    // ------------------------------------------------------------------ expiry (legacy MainModel.checkExpiry rules)

    /** The raw saved schedule text (savedDeliveryScheduleMap) or null; lets a watcher remember what it handled. */
    @Nullable
    public String savedScheduleText() {
        return prefs.getString(SessionStore.KEY_SAVED_SCHEDULE);
    }

    /** True when the saved delivery schedule has expired (rules of MyIntentService / MainModel.isExpired). */
    public boolean isExpired() {
        String saved = savedScheduleText();
        if (saved == null) {
            return false;
        }
        try {
            Map<String, Object> map = Json.parseObject(saved);
            // a delivery plan option expires when its delivery time starts; an older (legacy) schedule is expired
            return !map.containsKey(DeliverySchedule.KEY_DELIVERY_TIME)
                    || DeliveryPlans.isPast(map.get(DeliverySchedule.KEY_DELIVERY_TIME), ZonedDateTime.now());
        } catch (RuntimeException e) {
            return true;
        }
    }

    private void copy(String from, String to) {
        String v = prefs.getString(from);
        if (v != null) {
            prefs.setString(to, v);
        }
    }

    private DeliverySelection read() {
        boolean isSet = session.isDeliveryAddressAndScheduleSet();
        String address = prefs.getString(SessionStore.KEY_SAVED_ADDRESS);
        Map<String, Object> schedule = session.savedDeliveryScheduleMap();
        String day = schedule != null ? Json.strOrNull(schedule, DeliverySchedule.KEY_DAY) : null;
        if (!isSet && address == null) {
            return DeliverySelection.NOT_SET;
        }
        return new DeliverySelection(isSet, prefs.getString(SessionStore.KEY_SAVED_LATITUDE), prefs.getString(SessionStore.KEY_SAVED_LONGITUDE),
                address != null ? address : DEFAULT_ADDRESS, prefs.getString(SessionStore.KEY_SAVED_SCHEDULE_CODE), day);
    }
}
