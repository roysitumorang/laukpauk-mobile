package id.laukpauk.data.repository;

import androidx.annotation.Nullable;

import java.util.Map;
import id.laukpauk.data.Resource;
import id.laukpauk.util.Json;
import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.remote.AuthApi;
import id.laukpauk.data.remote.UserApi;
import okio.ByteString;

/**
 * Login, registration, OTP confirmation, user verification and password recovery. A successful login /
 * OTP confirmation stores the session (as legacy did), registers the device for push notifications and refreshes the
 * cart and notification badges.
 */
public class AuthRepository extends BaseRepository {

    /** Outcome of {@link #login}. */
    public static final class LoginResult {
        /** false: wrong phone/password combination. */
        public final boolean authenticated;
        /** The backend's {@code message} when it refused (e.g. a locked account); empty otherwise. */
        public final String message;
        /** The buyer's mobile phone is confirmed ({@code user.mobile_phone_confirmed_at} set). */
        public final boolean phoneConfirmed;
        /**
         * The password is right but the user must also send this code from the account's WhatsApp (202 "otp
         * required"); null otherwise.
         */
        @Nullable
        public final WhatsappCode otp;

        LoginResult(boolean authenticated, String message) {
            this(authenticated, message, false, null);
        }

        LoginResult(boolean authenticated, String message, boolean phoneConfirmed, @Nullable WhatsappCode otp) {
            this.authenticated = authenticated;
            this.message = message == null ? "" : message;
            this.phoneConfirmed = phoneConfirmed;
            this.otp = otp;
        }
    }

    /** Outcome of {@link #register}. */
    public static final class RegisterResult {
        public final boolean success;
        /** true when the server refused the registration (a 4xx answer) or sent no user. */
        public final boolean failed;
        public final String message;

        RegisterResult(boolean success, boolean failed, String message) {
            this.success = success;
            this.failed = failed;
            this.message = message;
        }
    }

    private final AuthApi api;
    private final UserApi userApi;
    private final CartRepository cart;
    private final NotificationRepository notification;
    private final PushRepository push;

    public AuthRepository(RepositoryDeps deps, CartRepository cart, NotificationRepository notification,
                          PushRepository push) {
        super(deps);
        this.api = api(AuthApi.class);
        this.userApi = api(UserApi.class);
        this.cart = cart;
        this.notification = notification;
        this.push = push;
    }

    /**
     * POST buyer/users/sign_in; on success the session (JWT, its expiry and the current user) is saved and the
     * badges refreshed. A 4xx answer means the login or password is wrong.
     * The password is always sent base64-encoded (standard alphabet, of its UTF-8 bytes), never as typed.
     */
    public void login(String login, String password, ResultCallback<LoginResult> callback) {
        enqueue(api.signIn(body("login", loginValue(login), "password", base64(password))), body -> {
            // The backend wraps the payload in "data"; a bare payload is accepted too.
            Map<String, Object> payload = Json.isObject(Json.get(body, "data")) ? Json.object(body, "data") : body;
            String idToken = Json.str(payload, "id_token", "");
            Map<String, Object> user = Json.objectOrNull(payload, "user");
            if (idToken.isEmpty() || user == null) {
                // 202 "otp required": the code to send from the account's WhatsApp
                WhatsappCode otp = MESSAGE_OTP_REQUIRED.equals(Json.str(body, "message", ""))
                        ? WhatsappCode.from(Json.objectOrNull(body, "data")) : null;
                return new LoginResult(false, "", false, otp);
            }
            session.saveSignIn(idToken, Json.strOrNull(payload, "expired_at"), user);
            onSignedIn(session.getCurrentUserID());
            return new LoginResult(true, "", Json.get(user, "mobile_phone_confirmed_at") != null, null);
        }, result -> {
            boolean rejected = result.isError() && result.code >= 400 && result.code < 500;
            callback.onResult(rejected ? Resource.success(new LoginResult(false, nz(result.message))) : result);
        });
    }

    /**
     * POST buyer/users (buyer registration). On success the new user's id is kept for the OTP confirmation that
     * follows. The password is sent base64-encoded, like sign-in's; an empty referral code is left out.
     * A 4xx answer is a refusal whose reason is the server's message.
     */
    public void register(String name, String username, String mobilePhone, String password, String referralCode,
                         ResultCallback<RegisterResult> callback) {
        String referral = referralCode == null || referralCode.trim().isEmpty() ? null : referralCode.trim();
        enqueue(api.signUp(body("name", name, "username", username, "mobile_phone", mobilePhone,
                "password", base64(password), "referral_code", referral)), body -> {
            // The backend wraps the user in "data"; a bare user object is accepted too.
            Map<String, Object> user = Json.isObject(Json.get(body, "data")) ? Json.object(body, "data") : body;
            String idUser = Json.str(user, "id", "");
            if (idUser.isEmpty()) {
                return new RegisterResult(false, true, "");
            }
            prefs.setBool("otpHasSent", true);
            prefs.setBool("otpHasConfirmed", false);
            prefs.setString("idUser", idUser);
            return new RegisterResult(true, false, "");
        }, result -> {
            boolean rejected = result.isError() && result.code >= 400 && result.code < 500;
            callback.onResult(rejected
                    ? Resource.success(new RegisterResult(false, true, nz(result.message))) : result);
        });
    }

    /**
     * POST buyer/users/sign_in/whatsapp, polled after sign-in answered a code. DONE with the session saved (as for
     * sign-in) once the user sent the code from the account's WhatsApp, WAITING before, EXPIRED once it expired or a
     * newer code replaced it, REFUSED (e.g. the account locked meanwhile) with the backend's message.
     */
    public void signInWhatsapp(String login, String challenge, ResultCallback<CodeWait<LoginResult>> callback) {
        enqueue(api.signInWhatsapp(body("login", loginValue(login), "challenge", challenge)), body -> {
            if (MESSAGE_CODE_WAITING.equals(Json.str(body, "message", ""))) {
                return CodeWait.<LoginResult>waiting();
            }
            Map<String, Object> payload = Json.isObject(Json.get(body, "data")) ? Json.object(body, "data") : body;
            String idToken = Json.str(payload, "id_token", "");
            Map<String, Object> user = Json.objectOrNull(payload, "user");
            if (idToken.isEmpty() || user == null) {
                return CodeWait.<LoginResult>refused("");
            }
            session.saveSignIn(idToken, Json.strOrNull(payload, "expired_at"), user);
            onSignedIn(session.getCurrentUserID());
            boolean phoneConfirmed = Json.get(user, "mobile_phone_confirmed_at") != null;
            if (phoneConfirmed) {
                prefs.setBool("otpHasConfirmed", true);
            }
            return CodeWait.done(new LoginResult(true, "", phoneConfirmed, null));
        }, result -> callback.onResult(codeWaitError(result)));
    }

    /**
     * POST buyer/users/mobile_phone/confirmation: a code for the signed-in buyer to send from their WhatsApp. null
     * data means the phone is already confirmed.
     */
    public void requestMobilePhoneConfirmation(ResultCallback<WhatsappCode> callback) {
        enqueue(api.requestMobilePhoneConfirmation(), body -> {
            WhatsappCode otp = WhatsappCode.from(Json.objectOrNull(body, "data"));
            if (otp == null) {
                prefs.setBool("otpHasConfirmed", true);
            }
            return otp;
        }, callback);
    }

    /**
     * POST buyer/users/mobile_phone/confirm, polled after mobile_phone/confirmation. DONE once the code came from the
     * buyer's WhatsApp (the returned user is stored), WAITING before, EXPIRED once it expired or was replaced.
     */
    public void confirmMobilePhone(String challenge, ResultCallback<CodeWait<Boolean>> callback) {
        enqueue(api.confirmMobilePhone(body("challenge", challenge)), body -> {
            if (MESSAGE_CODE_WAITING.equals(Json.str(body, "message", ""))) {
                return CodeWait.<Boolean>waiting();
            }
            Map<String, Object> user = Json.isObject(Json.get(body, "data")) ? Json.object(body, "data") : null;
            if (user != null) {
                session.updateCurrentUser(user);
            }
            prefs.setBool("otpHasConfirmed", true);
            return CodeWait.done(true);
        }, result -> callback.onResult(codeWaitError(result)));
    }

    /** POST buyer/users/unlock/request with the login (normalized like sign-in's): a code to unlock the account. */
    public void requestUnlock(String login, ResultCallback<WhatsappCode> callback) {
        enqueue(api.requestUnlock(body("login", loginValue(login))),
                body -> WhatsappCode.from(Json.objectOrNull(body, "data")), callback);
    }

    /** POST buyer/users/unlock, polled after unlock/request: DONE once unlocked, WAITING before, EXPIRED after. */
    public void unlock(String login, String challenge, ResultCallback<CodeWait<Boolean>> callback) {
        enqueue(api.unlock(body("login", loginValue(login), "challenge", challenge)),
                body -> MESSAGE_CODE_WAITING.equals(Json.str(body, "message", ""))
                        ? CodeWait.<Boolean>waiting() : CodeWait.done(true),
                result -> callback.onResult(codeWaitError(result)));
    }

    /** POST buyer/users/password_reset with the login: a code to reset the password. */
    public void requestPasswordReset(String login, ResultCallback<WhatsappCode> callback) {
        enqueue(api.requestPasswordReset(body("login", loginValue(login))),
                body -> WhatsappCode.from(Json.objectOrNull(body, "data")), callback);
    }

    /**
     * POST buyer/users/password_reset/confirm with the new password (base64-encoded), polled after password_reset:
     * DONE once the password is set, WAITING before, EXPIRED after, REFUSED for a password the backend refuses.
     */
    public void resetPassword(String login, String challenge, String password,
                              ResultCallback<CodeWait<Boolean>> callback) {
        enqueue(api.resetPassword(body("login", loginValue(login), "challenge", challenge,
                        "password", base64(password))),
                body -> MESSAGE_CODE_WAITING.equals(Json.str(body, "message", ""))
                        ? CodeWait.<Boolean>waiting() : CodeWait.done(true),
                result -> callback.onResult(codeWaitError(result)));
    }

    /**
     * A poll's failure: 410 (expired) and 422 (a challenge that isn't current) mean asking for a new code, another
     * 4xx is the backend's refusal, anything else (no connection) stays an error, so the poll is asked again.
     */
    private static <T> Resource<CodeWait<T>> codeWaitError(Resource<CodeWait<T>> result) {
        if (!result.isError()) {
            return result;
        }
        if (result.code == 410 || result.code == 422) {
            return Resource.success(CodeWait.expired());
        }
        if (result.code >= 400 && result.code < 500) {
            return Resource.success(CodeWait.refused(nz(result.message)));
        }
        return result;
    }

    /** The signed-in user's phone number (null when unknown). */
    public void getPhoneNumber(ResultCallback<String> callback) {
        enqueue(userApi.me(), (AccountResponses.Me body) -> {
            UserDetail user = UserRepository.me(body);
            return user == null ? null : user.phoneNumber;
        }, callback);
    }

    private void onSignedIn(String idUser) {
        push.onSignedIn();
        cart.refreshCartCount();
        notification.refreshUnreadCount();
    }

    /**
     * The {@code login} sent to sign-in. The backend matches it exactly against the username, the email and the
     * mobile phone, which it stores in E.164 ({@code +62812...}); so a phone number typed as {@code 0812...},
     * {@code 62812...}, {@code 812...} or with spaces/dashes is sent as {@code +62812...}. Anything else (a
     * username or an email) is sent trimmed and lower-cased.
     */
    static String loginValue(String login) {
        String text = login == null ? "" : login.trim();
        String compact = text.replaceAll("[\\s().-]", "");
        if (!compact.matches("\\+?\\d+")) {
            return text.toLowerCase(java.util.Locale.ROOT);
        }
        boolean plus = compact.startsWith("+");
        String digits = plus ? compact.substring(1) : compact;
        if (plus) {
            return "+" + digits;
        }
        if (digits.startsWith("0")) {
            return "+62" + digits.substring(1);
        }
        if (digits.startsWith("62")) {
            return "+" + digits;
        }
        return "+62" + digits;
    }

    /** Standard base64 (with padding, no line breaks) of the text's UTF-8 bytes. */
    static String base64(String text) {
        return ByteString.encodeUtf8(text == null ? "" : text).base64();
    }

    /** The backend's answer (202) to a right password when a WhatsApp code is needed too. */
    static final String MESSAGE_OTP_REQUIRED = "otp required";
    /** The backend's answer (202) to a poll while the code hasn't come from the account's WhatsApp. */
    static final String MESSAGE_CODE_WAITING = "waiting for the code from whatsapp";

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
