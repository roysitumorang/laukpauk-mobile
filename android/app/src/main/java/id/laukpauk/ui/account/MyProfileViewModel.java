package id.laukpauk.ui.account;

import java.io.File;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.repository.AccountRepository;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.CodeWait;
import id.laukpauk.data.repository.UserRepository;
import id.laukpauk.data.repository.WhatsappCode;

/** State of the Profil Saya screen. */
public class MyProfileViewModel extends ViewModel {

    private final UserRepository users;
    private final AccountRepository account;

    private final MediatorLiveData<Resource<UserDetail>> profile = new MediatorLiveData<>();
    private LiveData<Resource<UserDetail>> profileSource;
    private final MutableLiveData<File> photoNew = new MutableLiveData<>();
    private final MutableLiveData<Boolean> savingPhoto = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> savingProfile = new MutableLiveData<>(false);
    private boolean refillFields = true;
    private boolean loaded;

    public MyProfileViewModel(UserRepository users, AccountRepository account) {
        this.users = users;
        this.account = account;
    }

    public LiveData<Resource<UserDetail>> getProfile() {
        return profile;
    }

    public LiveData<File> getPhotoNew() {
        return photoNew;
    }

    public LiveData<Boolean> getSavingPhoto() {
        return savingPhoto;
    }

    public LiveData<Boolean> getSavingProfile() {
        return savingProfile;
    }

    public boolean isLoaded() {
        return loaded;
    }

    /** True once after a save (the text fields must be refilled from the server); also true at first load. */
    public boolean consumeRefillFields() {
        boolean r = refillFields;
        refillFields = false;
        return r;
    }

    public void load() {
        loaded = true;
        if (profileSource != null) {
            profile.removeSource(profileSource);
        }
        profileSource = users.getDetailUser();
        profile.addSource(profileSource, profile::setValue);
    }

    public void setPhotoNew(File file) {
        photoNew.setValue(file);
    }

    public void savePhoto(BaseRepository.ResultCallback<Boolean> callback) {
        File file = photoNew.getValue();
        if (file == null) {
            return;
        }
        UserDetail user = profile.getValue() == null ? null : profile.getValue().data;
        if (user == null) {
            return;
        }
        savingPhoto.setValue(true);
        users.updateProfilePhoto(file, user.name == null ? "" : user.name, user.username == null ? "" : user.username, result -> {
            savingPhoto.setValue(false);
            if (result.isSuccess() && Boolean.TRUE.equals(result.data)) {
                photoNew.setValue(null);
                load();
            }
            callback.onResult(result);
        });
    }

    public void saveProfile(String name, String username, BaseRepository.ResultCallback<Boolean> callback) {
        savingProfile.setValue(true);
        users.updateProfile(name, username, result -> {
            savingProfile.setValue(false);
            if (result.isSuccess() && Boolean.TRUE.equals(result.data)) {
                refillFields = true;
                load();
            }
            callback.onResult(result);
        });
    }

    public void logout(BaseRepository.ResultCallback<Boolean> callback) {
        account.logout(callback);
    }

    public void deleteAccount(String password, BaseRepository.ResultCallback<Boolean> callback) {
        account.deleteAccount(password, callback);
    }

    public void changePassword(String currentPassword, String newPassword,
                              BaseRepository.ResultCallback<Boolean> callback) {
        account.changePassword(currentPassword, newPassword, callback);
    }

    // ------------------------------------------------------------------ phone number

    /** POST buyer/users/mobile_phone/change: a code to send from the new number's WhatsApp. */
    public void changeMobilePhone(String number, String password, BaseRepository.ResultCallback<WhatsappCode> callback) {
        account.changeMobilePhone(number, password, callback);
    }

    /** Polled after {@link #changeMobilePhone}; once DONE the profile is reloaded with the new number. */
    public void confirmMobilePhoneChange(String challenge, BaseRepository.ResultCallback<CodeWait<Boolean>> callback) {
        account.confirmMobilePhoneChange(challenge, result -> {
            if (result.isSuccess() && result.data != null && result.data.state == CodeWait.State.DONE) {
                load();
            }
            callback.onResult(result);
        });
    }
}
