package id.laukpauk.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.SettingRepository
import id.laukpauk.ui.common.Reloader

/** Hubungi Kami: how to chat with the store ([id.laukpauk.data.model.setting.BuyerSetting.contact]). */
class ContactUsViewModel(settings: SettingRepository) : ViewModel() {

    val setting = Reloader(viewModelScope, settings::buyerSetting).apply { start() }
}
