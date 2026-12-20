package id.laukpauk.data.repository;

import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.FirebaseApp;
import com.google.firebase.installations.FirebaseInstallations;
import com.google.firebase.messaging.FirebaseMessaging;

import id.laukpauk.BuildConfig;
import id.laukpauk.data.Resource;
import id.laukpauk.data.remote.PushApi;

/**
 * Push notification registration with Firebase Cloud Messaging, by Firebase Installation ID (FID):
 * <ul>
 *   <li>every install registers with FCM and subscribes to the broadcast topic
 *       {@code BuildConfig.FCM_BROADCAST_TOPIC} ("Info" notifications for everyone);</li>
 *   <li>a signed-in buyer's device sends its FID to the backend ({@code POST buyer/notification_targets}),
 *       which sends personal notifications to the buyer's FIDs; sign-out removes it again
 *       ({@code DELETE buyer/notification_targets/{fid}}), so this device stops receiving the buyer's personal
 *       notifications. When that call fails, the FID is deleted on the device instead and the app registers again
 *       with a new one.</li>
 * </ul>
 * Everything is a no-op when Firebase is not configured (see {@code FIREBASE_*} in laukpauk.properties).
 */
public class PushRepository extends BaseRepository {

    private static final String TAG = "PushRepository";

    private final PushApi api;

    public PushRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(PushApi.class);
    }

    /** True when Firebase was initialised (AppStartup does it when the FIREBASE_* values are set). */
    public boolean isEnabled() {
        return !FirebaseApp.getApps(deps.application).isEmpty();
    }

    /**
     * App start: register with FCM, subscribe to the broadcast topic and send a signed-in buyer's FID. Saving the
     * FID is idempotent on the backend, so doing it on every start heals a lost registration.
     */
    public void start() {
        if (!isEnabled()) {
            return;
        }
        registerWithFcm();
        if (!authToken().isEmpty()) {
            saveCurrentFid();
        }
    }

    /** After a successful sign-in / OTP confirmation. */
    public void onSignedIn() {
        if (isEnabled()) {
            saveCurrentFid();
        }
    }

    /** FirebaseMessagingService.onRegistered: FCM registered this app instance by its (possibly new) FID. */
    public void onRegistered(String fid) {
        if (!authToken().isEmpty()) {
            save(fid);
        }
    }

    /**
     * Before the session is cleared on sign-out: removes this device's FID from the buyer's notification targets
     * (needs the auth token, so call it first). When that fails, deletes the FID on the device, so the backend's
     * notifications to it no longer reach this device, and registers again with a new FID for the broadcast topic.
     * {@code done} always runs (main thread).
     */
    public void onSigningOut(Runnable done) {
        if (!isEnabled() || authToken().isEmpty()) {
            done.run();
            return;
        }
        FirebaseInstallations.getInstance().getId()
                .addOnSuccessListener(fid -> enqueue(api.deleteNotificationTarget(fid), body -> true,
                        (Resource<Boolean> r) -> {
                            if (!r.isSuccess()) {
                                Log.w(TAG, "deleteNotificationTarget failed: " + r.message);
                                deleteInstallation();
                            }
                            done.run();
                        }))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "getId", e);
                    deleteInstallation();
                    done.run();
                });
    }

    /**
     * The backend refused the session (its JWT is gone), so this device's FID can't be removed from the buyer's
     * notification targets: the FID is deleted on the device instead, as when sign-out's removal fails.
     */
    public void onSessionExpired() {
        if (isEnabled()) {
            deleteInstallation();
        }
    }

    private void deleteInstallation() {
        FirebaseInstallations.getInstance().delete()
                .addOnFailureListener(e -> Log.w(TAG, "delete installation", e))
                .addOnCompleteListener(task -> registerWithFcm());
    }

    private void registerWithFcm() {
        FirebaseMessaging messaging = FirebaseMessaging.getInstance();
        messaging.register()
                .addOnFailureListener(e -> Log.w(TAG, "register", e));
        String topic = BuildConfig.FCM_BROADCAST_TOPIC;
        if (topic != null && !topic.isEmpty()) {
            messaging.subscribeToTopic(topic)
                    .addOnFailureListener(e -> Log.w(TAG, "subscribe " + topic, e));
        }
    }

    private void saveCurrentFid() {
        FirebaseInstallations.getInstance().getId()
                .addOnSuccessListener(this::save)
                .addOnFailureListener(e -> Log.w(TAG, "getId", e));
    }

    private void save(@Nullable final String fid) {
        if (fid == null || fid.isEmpty() || authToken().isEmpty()) {
            return;
        }
        enqueue(api.saveNotificationTarget(body("fid", fid)), body -> body != null && body.data != null,
                (Resource<Boolean> r) -> {
                    if (!r.isSuccess()) {
                        Log.w(TAG, "saveNotificationTarget failed: " + r.message);
                    }
                });
    }
}
