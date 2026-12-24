package id.laukpauk.data.repository

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import id.laukpauk.BuildConfig
import id.laukpauk.data.remote.PushApi

/**
 * Push notification registration with Firebase Cloud Messaging, by Firebase Installation ID (FID):
 * - every install registers with FCM and subscribes to the broadcast topic `BuildConfig.FCM_BROADCAST_TOPIC` ("Info"
 *   notifications for everyone);
 * - a signed-in buyer's device sends its FID to the backend (`POST buyer/notification_targets`), which sends personal
 *   notifications to the buyer's FIDs; sign-out removes it again (`DELETE buyer/notification_targets/{fid}`), so this
 *   device stops receiving the buyer's personal notifications. When that call fails, the FID is deleted on the device
 *   instead and the app registers again with a new one.
 *
 * Everything is a no-op when Firebase is not configured (see `FIREBASE_*` in laukpauk.properties).
 */
class PushRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: PushApi = api(PushApi::class.java)

    /** True when Firebase was initialised (AppStartup does it when the FIREBASE_* values are set). */
    private val isEnabled: Boolean
        get() = FirebaseApp.getApps(deps.application).isNotEmpty()

    /**
     * App start: register with FCM, subscribe to the broadcast topic and send a signed-in buyer's FID. Saving the FID
     * is idempotent on the backend, so doing it on every start heals a lost registration.
     */
    fun start() {
        if (!isEnabled) {
            return
        }
        registerWithFcm()
        if (authToken().isNotEmpty()) {
            saveCurrentFid()
        }
    }

    /** After a successful sign-in / OTP confirmation. */
    fun onSignedIn() {
        if (isEnabled) {
            saveCurrentFid()
        }
    }

    /** FirebaseMessagingService.onRegistered: FCM registered this app instance by its (possibly new) FID. */
    fun onRegistered(fid: String?) {
        save(fid)
    }

    /**
     * Before the session is cleared on sign-out: removes this device's FID from the buyer's notification targets
     * (needs the auth token, so call it first). When that fails, deletes the FID on the device, so the backend's
     * notifications to it no longer reach this device, and registers again with a new FID for the broadcast topic.
     * [done] always runs (main thread).
     */
    fun onSigningOut(done: () -> Unit) {
        if (!isEnabled || authToken().isEmpty()) {
            done()
            return
        }
        FirebaseInstallations.getInstance().id
            .addOnSuccessListener { fid ->
                enqueue(api.deleteNotificationTarget(fid), { true }, ResultCallback<Boolean> { r ->
                    if (!r.isSuccess) {
                        Log.w(TAG, "deleteNotificationTarget failed: ${r.message}")
                        deleteInstallation()
                    }
                    done()
                })
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "getId", e)
                deleteInstallation()
                done()
            }
    }

    /**
     * The backend refused the session (its JWT is gone), so this device's FID can't be removed from the buyer's
     * notification targets: the FID is deleted on the device instead, as when sign-out's removal fails.
     */
    fun onSessionExpired() {
        if (isEnabled) {
            deleteInstallation()
        }
    }

    private fun deleteInstallation() {
        FirebaseInstallations.getInstance().delete()
            .addOnFailureListener { e -> Log.w(TAG, "delete installation", e) }
            .addOnCompleteListener { registerWithFcm() }
    }

    private fun registerWithFcm() {
        val messaging = FirebaseMessaging.getInstance()
        messaging.register().addOnFailureListener { e -> Log.w(TAG, "register", e) }
        val topic = BuildConfig.FCM_BROADCAST_TOPIC
        if (topic.isNotEmpty()) {
            messaging.subscribeToTopic(topic).addOnFailureListener { e -> Log.w(TAG, "subscribe $topic", e) }
        }
    }

    private fun saveCurrentFid() {
        FirebaseInstallations.getInstance().id
            .addOnSuccessListener { save(it) }
            .addOnFailureListener { e -> Log.w(TAG, "getId", e) }
    }

    private fun save(fid: String?) {
        if (fid.isNullOrEmpty() || authToken().isEmpty()) {
            return
        }
        enqueue(api.saveNotificationTarget(body("fid", fid)), { it?.data != null }, ResultCallback<Boolean> { r ->
            if (!r.isSuccess) {
                Log.w(TAG, "saveNotificationTarget failed: ${r.message}")
            }
        })
    }

    private companion object {
        const val TAG = "PushRepository"
    }
}
