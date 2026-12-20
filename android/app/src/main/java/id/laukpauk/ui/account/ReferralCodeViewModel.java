package id.laukpauk.ui.account;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.model.setting.BuyerSetting;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.SettingRepository;
import id.laukpauk.data.repository.UserRepository;

/** KodeReferal: the referral points ({@code GET buyer/setting}) and the user's code. */
public class ReferralCodeViewModel extends ViewModel {

    private final UserRepository users;
    private final SettingRepository settings;

    private final MutableLiveData<Resource<Long>> config = new MutableLiveData<>();
    private final MediatorLiveData<Resource<UserDetail>> user = new MediatorLiveData<>();
    private LiveData<Resource<UserDetail>> userSource;
    @Nullable private BuyerSetting setting;
    private boolean loaded;

    public ReferralCodeViewModel(UserRepository users, SettingRepository settings) {
        this.users = users;
        this.settings = settings;
    }

    /** The code owner's points ({@code referrer_points_amount}); success with null data = referral points off. */
    public LiveData<Resource<Long>> getConfig() {
        return config;
    }

    public LiveData<Resource<UserDetail>> getUser() {
        return user;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public void load() {
        loaded = true;
        config.setValue(Resource.loading());
        settings.getBuyerSetting(result -> {
            if (!result.isSuccess()) {
                config.setValue(Resource.error(result.message, result.code));
                return;
            }
            setting = result.data;
            config.setValue(Resource.success(setting != null && setting.referralPointsEnabled
                    ? setting.referrerPointsAmount : null));
        });
        if (userSource != null) {
            user.removeSource(userSource);
        }
        userSource = users.getDetailUser();
        user.addSource(userSource, user::setValue);
    }

    /** Points for the friend who uses the code ({@code referee_points}; 0 when none), for the share text. */
    public void refereePoints(BaseRepository.ResultCallback<Long> callback) {
        if (setting != null) {
            callback.onResult(Resource.success(Math.max(0, setting.refereePoints)));
            return;
        }
        settings.getBuyerSetting(result -> callback.onResult(Resource.success(
                result.isSuccess() && result.data != null ? Math.max(0, result.data.refereePoints) : 0L)));
    }
}
