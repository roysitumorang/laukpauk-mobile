package id.laukpauk.data.remote;

import id.laukpauk.data.model.setting.SettingResponses;
import retrofit2.Call;
import retrofit2.http.GET;

/** Server settings ("Pengaturan"). */
public interface SettingApi {

    /**
     * The store settings (no sign-in needed): {@code data.delivery_cost_per_km}, the WhatsApp number, the bank
     * account, the privacy policy URL, the referral points, ...
     */
    @GET("buyer/setting")
    Call<SettingResponses.Buyer> buyerSetting();
}
