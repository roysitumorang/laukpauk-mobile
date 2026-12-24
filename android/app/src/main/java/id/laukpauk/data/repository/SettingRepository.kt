package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import id.laukpauk.data.Resource
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.data.remote.SettingApi

/** Server settings: `GET buyer/setting`. */
class SettingRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: SettingApi = api(SettingApi::class.java)

    /** `GET buyer/setting`: the store settings (null data when the answer has none). */
    fun buyerSetting(): LiveData<Resource<BuyerSetting>> = load(api.buyerSetting()) { it?.data }

    /** The same, once, to [callback]. */
    fun getBuyerSetting(callback: ResultCallback<BuyerSetting>) {
        enqueue(api.buyerSetting(), { it?.data }, callback)
    }
}
