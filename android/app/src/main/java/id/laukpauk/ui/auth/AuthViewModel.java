package id.laukpauk.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.repository.CodeWait;
import id.laukpauk.data.repository.WhatsappCode;
import id.laukpauk.data.repository.AuthRepository;
import id.laukpauk.data.repository.BaseRepository.ResultCallback;

/** Busy state + actions of the auth form screens (one instance per screen). */
public class AuthViewModel extends ViewModel {

    private final AuthRepository repository;
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<String> phoneNumber = new MutableLiveData<>();

    public AuthViewModel(AuthRepository repository) {
        this.repository = repository;
    }

    public LiveData<Boolean> getBusy() {
        return busy;
    }

    /** The signed-in user's phone number (KirimUlangOTP prefill). */
    public LiveData<String> getPhoneNumber() {
        return phoneNumber;
    }

    public boolean isBusy() {
        return Boolean.TRUE.equals(busy.getValue());
    }

    public void loadPhoneNumber() {
        if (phoneNumber.getValue() == null) {
            repository.getPhoneNumber(r -> {
                if (r.isSuccess() && r.data != null) {
                    phoneNumber.setValue(r.data);
                }
            });
        }
    }

    private <T> ResultCallback<T> done(ResultCallback<T> cb) {
        busy.setValue(true);
        return r -> {
            busy.setValue(false);
            cb.onResult(r);
        };
    }

    public void login(String number, String password, ResultCallback<AuthRepository.LoginResult> cb) {
        repository.login(number, password, done(cb));
    }

    public void register(String name, String username, String number, String pw, String referral,
                         ResultCallback<AuthRepository.RegisterResult> cb) {
        repository.register(name, username, number, pw, referral, done(cb));
    }

    // Asking for a code shows the busy state; polls don't, they run in the background while the code is shown.

    public void requestMobilePhoneConfirmation(ResultCallback<WhatsappCode> cb) {
        repository.requestMobilePhoneConfirmation(done(cb));
    }

    public void requestUnlock(String login, ResultCallback<WhatsappCode> cb) {
        repository.requestUnlock(login, done(cb));
    }

    public void requestPasswordReset(String login, ResultCallback<WhatsappCode> cb) {
        repository.requestPasswordReset(login, done(cb));
    }

    public void signInWhatsapp(String login, String challenge, ResultCallback<CodeWait<AuthRepository.LoginResult>> cb) {
        repository.signInWhatsapp(login, challenge, cb);
    }

    public void confirmMobilePhone(String challenge, ResultCallback<CodeWait<Boolean>> cb) {
        repository.confirmMobilePhone(challenge, cb);
    }

    public void unlock(String login, String challenge, ResultCallback<CodeWait<Boolean>> cb) {
        repository.unlock(login, challenge, cb);
    }

    public void resetPassword(String login, String challenge, String password, ResultCallback<CodeWait<Boolean>> cb) {
        repository.resetPassword(login, challenge, password, cb);
    }
}
