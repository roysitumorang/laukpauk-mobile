package id.laukpauk.data.repository;



import java.util.Map;
import id.laukpauk.data.Resource;
import id.laukpauk.util.Json;
import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.model.auth.AuthResponses;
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
        /** The password is right but the code sent over WhatsApp is needed too (202 "otp required"). */
        public final boolean otpRequired;

        LoginResult(boolean authenticated, String message) {
            this(authenticated, message, false, false);
        }

        LoginResult(boolean authenticated, String message, boolean phoneConfirmed, boolean otpRequired) {
            this.authenticated = authenticated;
            this.message = message == null ? "" : message;
            this.phoneConfirmed = phoneConfirmed;
            this.otpRequired = otpRequired;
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
        login(login, password, null, callback);
    }

    /**
     * Sign-in with the code sent over WhatsApp, base64-encoded like the password, when the setting
     * otp_required_for_login asks for one; null leaves it out. A right password without a code answers
     * {@link LoginResult#otpRequired} (202 "otp required"), and the backend sends a code unless a recent one is
     * pending. A wrong code answers 400 "login otp failed".
     */
    public void login(String login, String password, String otp, ResultCallback<LoginResult> callback) {
        Map<String, Object> request = body("login", loginValue(login), "password", base64(password));
        if (otp != null && !otp.trim().isEmpty()) {
            request.put("otp", base64(otp.trim()));
        }
        enqueue(api.signIn(request), body -> {
            // The backend wraps the payload in "data"; a bare payload is accepted too.
            Map<String, Object> payload = Json.isObject(Json.get(body, "data")) ? Json.object(body, "data") : body;
            String idToken = Json.str(payload, "id_token", "");
            Map<String, Object> user = Json.objectOrNull(payload, "user");
            if (idToken.isEmpty() || user == null) {
                boolean otpRequired = MESSAGE_OTP_REQUIRED.equals(Json.str(body, "message", ""));
                return new LoginResult(false, "", false, otpRequired);
            }
            session.saveSignIn(idToken, Json.strOrNull(payload, "expired_at"), user);
            onSignedIn(session.getCurrentUserID());
            return new LoginResult(true, "", Json.get(user, "mobile_phone_confirmed_at") != null, false);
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
     * POST buyer/users/mobile_phone/confirm with the WhatsApp code (sent base64-encoded like passwords). TRUE when the
     * phone is confirmed now (the returned user is stored) or already was (200 "mobile phone already confirmed",
     * no user), FALSE for a wrong code (422 "mobile phone confirmation failed"), ERROR otherwise.
     */
    public void confirmOtp(String otp, ResultCallback<Boolean> callback) {
        String code = otp == null ? "" : otp.trim();
        enqueue(api.confirmMobilePhone(body("token", base64(code))), body -> {
            Map<String, Object> user = Json.isObject(Json.get(body, "data")) ? Json.object(body, "data") : null;
            if (user != null) {
                session.updateCurrentUser(user);
            }
            prefs.setBool("otpHasConfirmed", true);
            return true;
        }, result -> {
            String message = nz(result.message).toLowerCase(java.util.Locale.ROOT);
            if (result.isError() && result.code == 422 && message.contains("confirmation failed")) {
                callback.onResult(Resource.success(false));
            } else {
                callback.onResult(result);
            }
        });
    }

    /**
     * POST buyer/users/unlock with the login (normalized like sign-in's) and the WhatsApp code (base64-encoded). TRUE
     * when the account is unlocked, FALSE when the backend refuses the code (422 "unlock failed"), ERROR otherwise.
     */
    public void unlock(String login, String code, ResultCallback<Boolean> callback) {
        enqueue(api.unlock(body("login", loginValue(login), "token", base64(code == null ? "" : code.trim()))),
                body -> true, result -> {
                    if (result.isError() && result.code == 422 && "unlock failed".equals(nz(result.message))) {
                        callback.onResult(Resource.success(false));
                    } else {
                        callback.onResult(result);
                    }
                });
    }

    /** Checkout's "verify your number" step: the same phone confirmation as {@link #confirmOtp}. */
    public void userVerification(String code, ResultCallback<Boolean> callback) {
        confirmOtp(code, callback);
    }

    public void resendOTP(String telephoneNumber, ResultCallback<AuthResponses.ResendOTP> callback) {
        enqueue(api.resendOTP(body("nomorTelepon", telephoneNumber)), body -> body, callback);
    }

    /**
     * POST buyer/users/password_reset with the login (normalized like sign-in's). TRUE once the backend took the ask
     * (it answers the same whether or not the account exists), ERROR otherwise.
     */
    public void requestPasswordReset(String login, ResultCallback<Boolean> callback) {
        enqueue(api.requestPasswordReset(body("login", loginValue(login))), body -> true, callback);
    }

    /**
     * POST buyer/users/password_reset/confirm with the login, the WhatsApp code and the new password (both
     * base64-encoded). TRUE when the password is reset, FALSE when the backend refuses the code (422 "password reset
     * failed"), ERROR otherwise.
     */
    public void resetPassword(String login, String code, String password, ResultCallback<Boolean> callback) {
        enqueue(api.resetPassword(body("login", loginValue(login), "token", base64(code == null ? "" : code.trim()),
                "password", base64(password))), body -> true, result -> {
                    if (result.isError() && result.code == 422 && "password reset failed".equals(nz(result.message))) {
                        callback.onResult(Resource.success(false));
                    } else {
                        callback.onResult(result);
                    }
                });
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

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
