package id.laukpauk.data.repository;

import id.laukpauk.data.model.setting.BuyerSetting;
import id.laukpauk.data.remote.SettingApi;

/** Server settings: {@code GET buyer/setting}. */
public class SettingRepository extends BaseRepository {

    private final SettingApi api;

    public SettingRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(SettingApi.class);
    }

    /** {@code GET buyer/setting}: the store settings (null data when the answer has none). */
    public void getBuyerSetting(ResultCallback<BuyerSetting> callback) {
        enqueue(api.buyerSetting(), body -> body == null ? null : body.data, callback);
    }
}
