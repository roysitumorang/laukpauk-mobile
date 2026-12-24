package id.laukpauk.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.SettingRepository
import id.laukpauk.data.repository.UserRepository
import id.laukpauk.ui.common.Reloader

/** Kode Referal: the referral points (`GET buyer/setting`) and the user's code. */
class ReferralCodeViewModel(users: UserRepository, settings: SettingRepository) : ViewModel() {

    val setting = Reloader(viewModelScope, settings::buyerSetting)
    val user = Reloader(viewModelScope, users::getDetailUser)

    /** The first load, once the user is signed in. */
    fun start() {
        setting.start()
        user.start()
    }

    fun refresh() {
        setting.refresh()
        user.load()
    }
}
