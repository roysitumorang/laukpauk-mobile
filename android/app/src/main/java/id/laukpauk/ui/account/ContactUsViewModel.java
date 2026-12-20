package id.laukpauk.ui.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.model.setting.BuyerSetting;
import id.laukpauk.data.repository.SettingRepository;

/**
 * HubungiKami: how to chat with the store ({@link BuyerSetting#contact()} of {@code GET buyer/setting}, its Telegram
 * or WhatsApp); loaded tells it was answered, contact is null when there is none.
 */
public class ContactUsViewModel extends ViewModel {

    private final MutableLiveData<Boolean> loaded = new MutableLiveData<>(false);
    private BuyerSetting.Contact contact;

    public ContactUsViewModel(SettingRepository settings) {
        settings.getBuyerSetting(result -> {
            contact = result.isSuccess() && result.data != null ? result.data.contact() : null;
            loaded.setValue(true);
        });
    }

    public LiveData<Boolean> getLoaded() {
        return loaded;
    }

    public BuyerSetting.Contact getContact() {
        return contact;
    }
}
