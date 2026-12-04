package id.laukpauk.data.repository;

import android.content.SharedPreferences;
import android.util.Log;

import androidx.lifecycle.LiveData;



import id.laukpauk.data.Resource;
import id.laukpauk.data.local.Prefs;
import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.remote.AccountApi;

/**
 * Account actions: logout, phone number change, referral settings. Profile / wallet data lives
 * in {@link UserRepository}.
 */
public class AccountRepository extends BaseRepository {

    private static final String CHANGE_ID_KEY = Prefs.KEY_PREFIX + "idPenggantianNomor";

    private static final String TAG = "AccountRepository";
    private final AccountApi api;
    private final CartRepository cart;
    private final NotificationRepository notification;
    private final PushRepository push;

    public AccountRepository(RepositoryDeps deps, CartRepository cart, NotificationRepository notification,
                             PushRepository push) {
        super(deps);
        this.api = api(AccountApi.class);
        this.cart = cart;
        this.notification = notification;
        this.push = push;
    }

    // ------------------------------------------------------------------ logout

    /**
     * Sign-out: the device's push target is removed first, then the JWT is deleted on the backend
     * ({@code DELETE buyer/users/sign_out}); both calls need the still-valid JWT. Then the stored session is
     * cleared, the transaction session is removed and the badges reset, even when a call failed. Callback gets
     * true when logged out.
     */
    public void logout(ResultCallback<Boolean> callback) {
        push.onSigningOut(() -> enqueue(api.signOut(), body -> true, (Resource<Boolean> signedOut) -> {
            if (!signedOut.isSuccess()) {
                Log.w(TAG, "signOut failed: " + signedOut.message);
            }
            session.clearSignIn();
            cart.clearTransactionSession(done -> {
                cart.refreshCartCount();
                notification.refreshUnreadCount();
                callback.onResult(Resource.success(true));
            });
        }));
    }

    // ------------------------------------------------------------------ password change

    /** The message of {@code PUT buyer/users/password} for a wrong current password. */
    public static final String WRONG_CURRENT_PASSWORD = "current_password: invalid";
    /** The message of {@code PUT buyer/users/password} for a new password equal to the current one. */
    public static final String REUSED_PASSWORD = "new_password: current password reuse prohibited";

    /**
     * {@code PUT buyer/users/password} with both passwords base64-encoded like sign-in's. The backend deletes every
     * JWT of the buyer on success, so the device's push target is removed first, while the JWT still works, and
     * saved again when the change fails. On success the stored session is cleared like on sign-out and the callback
     * gets true; a failure carries the backend's message ({@link #WRONG_CURRENT_PASSWORD}, {@link #REUSED_PASSWORD}).
     */
    public void changePassword(String currentPassword, String newPassword, ResultCallback<Boolean> callback) {
        push.onSigningOut(() -> enqueue(api.changePassword(body("current_password", AuthRepository.base64(currentPassword),
                "new_password", AuthRepository.base64(newPassword))), body -> true, (Resource<Boolean> changed) -> {
            if (!changed.isSuccess()) {
                push.onSignedIn();
                callback.onResult(changed);
                return;
            }
            session.clearSignIn();
            cart.clearTransactionSession(done -> {
                cart.refreshCartCount();
                notification.refreshUnreadCount();
                callback.onResult(Resource.success(true));
            });
        }));
    }

    // ------------------------------------------------------------------ phone number change

    private SharedPreferences sp() {
        return deps.application.getSharedPreferences(Prefs.FILE_NAME, android.content.Context.MODE_PRIVATE);
    }

    /** The id of a pending number change (0 = none). */
    public long getNumberChangeId() {
        try {
            return sp().getLong(CHANGE_ID_KEY, 0L);
        } catch (ClassCastException e) {
            try {
                return sp().getInt(CHANGE_ID_KEY, 0);
            } catch (ClassCastException e2) {
                return 0L;
            }
        }
    }

    public void clearNumberChangeId() {
        prefs.remove("idPenggantianNomor");
    }

    /** Auth/jumlahGantiNomorHPForToday. */
    public void phoneNumberChangeCountForToday(ResultCallback<Integer> callback) {
        enqueue(api.phoneNumberChangeCountForToday(),
                (AccountResponses.NumberChangeCount body) -> body == null ? 0 : body.phoneNumberChangeCountForToday,
                callback);
    }

    /** Auth/gantiNomor; on success the returned id is stored and the callback gets it (0 = failed). */
    public void newNumberSave(String newNumber, ResultCallback<Long> callback) {
        enqueue(api.changeNumber(body("nomorBaru", newNumber)), (AccountResponses.ChangeNumber body) -> {
            if (body != null && body.saveNewNumberStatus) {
                sp().edit().putLong(CHANGE_ID_KEY, body.numberChangeId).apply();
                return body.numberChangeId;
            }
            return 0L;
        }, callback);
    }

    /** Auth/verifikasiNomor; true when verified (the pending id is cleared). */
    public void numberVerification(String verificationCode, ResultCallback<Boolean> callback) {
        String id = sp().contains(CHANGE_ID_KEY) ? String.valueOf(getNumberChangeId()) : "null";
        enqueue(api.numberVerification(body("idPenggantianNomor", id, "kodeVerifikasi", verificationCode)),
                (AccountResponses.NumberVerification body) -> {
            boolean ok = body != null && body.numberVerificationStatus;
            if (ok) {
                clearNumberChangeId();
            }
            return ok;
        }, callback);
    }

    // ------------------------------------------------------------------ referral

    /** The referral wallet value; data is null when referral settings are missing ("belum dibuat"). */
    public LiveData<Resource<Long>> getReferralWallet() {
        return load(api.getReferralConfiguration(),
                (AccountResponses.ReferralConfiguration body) ->
                        body == null || body.referralConfiguration == null ? null : body.referralConfiguration.referralWallet);
    }

}
