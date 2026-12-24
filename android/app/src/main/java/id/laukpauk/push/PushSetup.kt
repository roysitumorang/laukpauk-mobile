package id.laukpauk.push

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import id.laukpauk.BuildConfig
import id.laukpauk.data.repository.PushRepository

/**
 * Initialises Firebase from the FIREBASE_* build values (no google-services.json is committed), creates the
 * notification channel and lets [PushRepository] subscribe / register. Without configuration the app runs without push
 * notifications. Taps open MainActivity, routed by MainRouter.
 */
internal fun startPush(app: Application, push: PushRepository) {
    PushNotifications.createChannel(app)
    if (FirebaseApp.getApps(app).isEmpty()) {
        if (BuildConfig.FIREBASE_APP_ID.isEmpty() || BuildConfig.FIREBASE_API_KEY.isEmpty() ||
            BuildConfig.FIREBASE_PROJECT_ID.isEmpty()
        ) {
            Log.w("PushSetup", "Firebase is not configured: push notifications are disabled")
            return
        }
        FirebaseApp.initializeApp(
            app,
            FirebaseOptions.Builder()
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                .build(),
        )
    }
    push.start()
}
