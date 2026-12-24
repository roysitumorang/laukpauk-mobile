package id.laukpauk.data.repository;

import android.util.Log;




import id.laukpauk.data.Resource;
import id.laukpauk.data.remote.AccountApi;
import id.laukpauk.util.Json;

/**
 * Account actions: logout, phone number change, referral settings. Profile / wallet data lives
 * in {@link UserRepository}.
 */
public class AccountRepository extends BaseRepository {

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

    // ------------------------------------------------------------------ account deletion

    /** The messages of {@code DELETE buyer/users/me} the screen explains. */
    public static final String DELETE_WRONG_PASSWORD = "password: invalid";
    public static final String DELETE_NO_PASSWORD = "password: not set";
    public static final String DELETE_OPEN_ORDER = "transactions: an order is still open";
    public static final String DELETE_PENDING_PAYOUT = "payouts: a payout is still pending";
    public static final String DELETE_WALLET_NOT_EMPTY = "wallet: not empty, request a payout first";

    /**
     * {@code DELETE buyer/users/me} with the password (base64-encoded). The backend deletes every JWT of the account,
     * and with them the device's push target. On success the stored session is cleared like on sign-out and the
     * callback gets true; a refusal carries the backend's message ({@link #DELETE_WRONG_PASSWORD}, ...).
     */
    public void deleteAccount(String password, ResultCallback<Boolean> callback) {
        enqueue(api.deleteAccount(body("password", AuthRepository.base64(password))), body -> true,
                (Resource<Boolean> deleted) -> {
                    if (!deleted.isSuccess()) {
                        callback.onResult(deleted);
                        return;
                    }
                    session.clearSignIn();
                    cart.clearTransactionSession(done -> {
                        cart.refreshCartCount();
                        notification.refreshUnreadCount();
                        callback.onResult(Resource.success(true));
                    });
                });
    }

    // ------------------------------------------------------------------ phone number change

    /** The messages of {@code POST buyer/users/mobile_phone/change} the screen explains. */
    public static final String WRONG_PASSWORD = "current_password: invalid";
    public static final String INVALID_NUMBER = "mobile_phone: is invalid";
    public static final String SAME_NUMBER = "mobile_phone: is the current one";
    public static final String TAKEN_NUMBER = "mobile_phone: already exists";

    /**
     * {@code POST buyer/users/mobile_phone/change} with the new number and the current password (base64-encoded): a
     * code to send from the new number's WhatsApp. A refusal carries the backend's message ({@link #WRONG_PASSWORD},
     * {@link #INVALID_NUMBER}, {@link #SAME_NUMBER}, {@link #TAKEN_NUMBER}).
     */
    public void changeMobilePhone(String newNumber, String currentPassword, ResultCallback<WhatsappCode> callback) {
        enqueue(api.changeMobilePhone(body("mobile_phone", newNumber.trim(),
                        "current_password", AuthRepository.base64(currentPassword))),
                body -> WhatsappCode.from(Json.objectOrNull(body, "data")), callback);
    }

    /**
     * {@code POST buyer/users/mobile_phone/change/confirm}, polled after mobile_phone/change. DONE once the code came
     * from the new number (the returned user is stored), WAITING before, EXPIRED once it expired or was replaced,
     * REFUSED with {@link #TAKEN_NUMBER} when another account took the number meanwhile.
     */
    public void confirmMobilePhoneChange(String challenge, ResultCallback<CodeWait<Boolean>> callback) {
        enqueue(api.confirmMobilePhoneChange(body("challenge", challenge)), body -> {
            if (AuthRepository.MESSAGE_CODE_WAITING.equals(Json.str(body, "message", ""))) {
                return CodeWait.<Boolean>waiting();
            }
            if (Json.isObject(Json.get(body, "data"))) {
                session.updateCurrentUser(Json.objectOrEmpty(body, "data"));
            }
            return CodeWait.done(true);
        }, result -> callback.onResult(result.isError() && result.code == 422 && TAKEN_NUMBER.equals(result.message)
                ? Resource.success(CodeWait.<Boolean>refused(TAKEN_NUMBER)) : AuthRepository.codeWaitError(result)));
    }
}
