package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.data.remote.SettingApi

/** Server settings: `GET buyer/setting`. */
class SettingRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: SettingApi = api(SettingApi::class.java)

    /** `GET buyer/setting`: the store settings (null data when the answer has none). */
    suspend fun buyerSetting(): Resource<BuyerSetting> = load({ api.buyerSetting() }) { it?.data }
}
