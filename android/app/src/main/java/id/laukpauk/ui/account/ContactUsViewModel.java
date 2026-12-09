package id.laukpauk.ui.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.repository.SettingRepository;

/**
 * HubungiKami: the store's WhatsApp number ({@code whatsapp_phone_number} of {@code GET buyer/setting}, digits only);
 * null while loading, "" when there is none.
 */
public class ContactUsViewModel extends ViewModel {

    private final MutableLiveData<String> whatsapp = new MutableLiveData<>();

    public ContactUsViewModel(SettingRepository settings) {
        settings.getBuyerSetting(result ->
                whatsapp.setValue(result.isSuccess() && result.data != null ? result.data.whatsappDigits() : ""));
    }

    public LiveData<String> getWhatsapp() {
        return whatsapp;
    }
}
