package id.laukpauk.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.SettingRepository
import id.laukpauk.data.repository.UserRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** State of the "Akun" tab: the user with the wallet and points, how many vouchers, and what the referral code earns. */
class UserAndDashboardViewModel(users: UserRepository, private val settings: SettingRepository) : ViewModel() {

    private val _isSignedIn = MutableStateFlow(false)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    val user = Reloader(viewModelScope, users::getDetailUser)
    val vouchers = Reloader(viewModelScope, users::getVoucherCount)
    val setting = Reloader(viewModelScope, settings::buyerSetting)

    private val _privacyPolicies = Channel<String>(Channel.BUFFERED)

    /** The privacy policy's URL to open ("" when missing), once per tap. */
    val privacyPolicies: Flow<String> = _privacyPolicies.receiveAsFlow()

    /** Each time the tab is shown: what a signed-in user sees is loaded again. */
    fun enter(isSignedIn: Boolean) {
        _isSignedIn.value = isSignedIn
        if (isSignedIn) {
            user.load()
            loadOthers()
        }
    }

    fun refresh() {
        user.refresh()
        loadOthers()
    }

    private fun loadOthers() {
        vouchers.load()
        setting.load()
    }

    fun openPrivacyPolicy() {
        viewModelScope.launch {
            _privacyPolicies.trySend(settings.buyerSetting().data?.privacyPolicyUrl.orEmpty().trim())
        }
    }
}
