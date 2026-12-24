package id.laukpauk.ui.account

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.repository.AccountRepository
import id.laukpauk.data.repository.UserRepository
import id.laukpauk.ui.common.CodeResult
import id.laukpauk.ui.common.CodeWatcher
import id.laukpauk.ui.common.Reloader
import java.io.File
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** The fields of Profil Saya. */
class ProfileFields {
    val fullName = TextFieldState()
    val username = TextFieldState()
    val newNumber = TextFieldState()
    val numberPassword = TextFieldState()
    val oldPassword = TextFieldState()
    val newPassword = TextFieldState()
    val repeatedPassword = TextFieldState()
}

/** The open "Hapus Akun" dialog. */
data class DeletionState(val isPasswordMissing: Boolean = false, val isDeleting: Boolean = false)

data class ProfileUiState(
    /** Picked but not saved yet. */
    val newPhoto: File? = null,
    val isSavingPhoto: Boolean = false,
    val isSavingProfile: Boolean = false,
    val isAskingCode: Boolean = false,
    val isSavingPassword: Boolean = false,
    /** Null: not open. */
    val deletion: DeletionState? = null,
)

/** What the screen does once. */
sealed interface ProfileEvent {
    /** An alert, and where its OK button goes. */
    data class Tell(@StringRes val title: Int, @StringRes val message: Int, val then: ProfileEvent? = null) : ProfileEvent

    data object OpenHome : ProfileEvent
    data object OpenLogin : ProfileEvent
}

/** State of the Profil Saya screen. */
class MyProfileViewModel(
    private val users: UserRepository,
    private val account: AccountRepository,
    client: OkHttpClient,
) : ViewModel() {

    val user = Reloader(viewModelScope, users::getDetailUser)
    val fields = ProfileFields()

    /** The code to send from the new number's WhatsApp. */
    val codes = CodeWatcher(viewModelScope, client)

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    /** The name and username must be filled in from the next answer: at first, and after a save. */
    private var fillsFields = true

    init {
        viewModelScope.launch {
            user.results.collect { answer ->
                val user = answer.data
                if (user != null && fillsFields) {
                    fillsFields = false
                    fields.fullName.setTextAndPlaceCursorAtEnd(user.name.orEmpty())
                    fields.username.setTextAndPlaceCursorAtEnd(user.username.orEmpty())
                }
            }
        }
    }

    private fun tell(@StringRes title: Int, @StringRes message: Int, then: ProfileEvent? = null) {
        _events.trySend(ProfileEvent.Tell(title, message, then))
    }

    private val Resource<Boolean>.isDone get() = isSuccess && data == true

    // ------------------------------------------------------------------ photo, name, username

    fun pick(photo: File) = _state.update { it.copy(newPhoto = photo) }

    fun savePhoto() {
        val photo = state.value.newPhoto ?: return
        val current = user.state.value.data ?: return
        _state.update { it.copy(isSavingPhoto = true) }
        viewModelScope.launch {
            val result = users.updateProfilePhoto(photo, current.name.orEmpty(), current.username.orEmpty())
            _state.update { it.copy(isSavingPhoto = false, newPhoto = photo.takeUnless { result.isDone }) }
            if (result.isDone) {
                user.load()
            } else {
                tell(R.string.account_profile_title, R.string.account_photo_failed)
            }
        }
    }

    fun saveProfile() {
        _state.update { it.copy(isSavingProfile = true) }
        viewModelScope.launch {
            val result = users.updateProfile(fields.fullName.text.toString(), fields.username.text.toString())
            _state.update { it.copy(isSavingProfile = false) }
            when {
                result.isDone -> {
                    fillsFields = true
                    user.load()
                }
                result.message == UserRepository.TAKEN_USERNAME ->
                    tell(R.string.account_profile_title, R.string.account_username_taken)
                else -> tell(R.string.account_profile_title, R.string.account_profile_failed)
            }
        }
    }

    // ------------------------------------------------------------------ phone number

    /** A code to send from the new number's WhatsApp; once it came the profile is reloaded with the new number. */
    fun changeNumber() {
        val number = fields.newNumber.text.toString().trim()
        _state.update { it.copy(isAskingCode = true) }
        viewModelScope.launch {
            val answer = account.changeMobilePhone(number, fields.numberPassword.text.toString())
            _state.update { it.copy(isAskingCode = false) }
            val code = answer.data
            if (!answer.isSuccess || code == null) {
                tell(R.string.account_number_title, numberRefusal(answer.message))
                return@launch
            }
            fields.numberPassword.clearText()
            codes.watch(code, { account.confirmMobilePhoneChange(code.challenge) }, ::takeNumber)
        }
    }

    private fun takeNumber(result: CodeResult<Boolean>) {
        val message = when (result) {
            is CodeResult.Done -> {
                fields.newNumber.clearText()
                user.load()
                R.string.account_number_success
            }
            CodeResult.Expired -> R.string.account_number_expired
            is CodeResult.Refused -> numberRefusal(result.message)
        }
        tell(R.string.account_number_title, message)
    }

    @StringRes
    private fun numberRefusal(message: String?): Int = when (message) {
        AccountRepository.WRONG_PASSWORD -> R.string.account_number_wrong_password
        AccountRepository.INVALID_NUMBER -> R.string.account_number_invalid
        AccountRepository.SAME_NUMBER -> R.string.account_number_same
        AccountRepository.TAKEN_NUMBER -> R.string.account_number_taken
        else -> R.string.account_number_failed
    }

    // ------------------------------------------------------------------ password, signing out, deletion

    /** On success the buyer is signed out and signs in again with the new password. */
    fun changePassword() {
        _state.update { it.copy(isSavingPassword = true) }
        viewModelScope.launch {
            val result = account.changePassword(fields.oldPassword.text.toString(), fields.newPassword.text.toString())
            _state.update { it.copy(isSavingPassword = false) }
            val title = R.string.account_password_title
            when {
                result.isDone -> tell(title, R.string.account_password_success, ProfileEvent.OpenLogin)
                result.message == AccountRepository.WRONG_CURRENT_PASSWORD -> tell(title, R.string.account_password_wrong)
                result.message == AccountRepository.REUSED_PASSWORD -> tell(title, R.string.account_password_reused)
                else -> tell(title, R.string.account_password_failed)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            account.logout()
            _events.trySend(ProfileEvent.OpenHome)
        }
    }

    fun openDeletion() = _state.update { it.copy(deletion = DeletionState()) }

    fun closeDeletion() = _state.update { it.copy(deletion = null) }

    /**
     * Deleted: the session is cleared and Home opens; a refusal (open order, pending payout, wallet not empty, wrong
     * password) is explained.
     */
    fun deleteAccount(password: String) {
        if (password.isEmpty()) {
            _state.update { it.copy(deletion = DeletionState(isPasswordMissing = true)) }
            return
        }
        _state.update { it.copy(deletion = DeletionState(isDeleting = true)) }
        viewModelScope.launch {
            val result = account.deleteAccount(password)
            closeDeletion()
            if (result.isDone) {
                tell(R.string.account_delete, R.string.account_delete_done, ProfileEvent.OpenHome)
            } else {
                tell(R.string.account_delete, deletionRefusal(result.message))
            }
        }
    }

    @StringRes
    private fun deletionRefusal(message: String?): Int = when (message) {
        AccountRepository.DELETE_WRONG_PASSWORD -> R.string.account_delete_wrong_password
        AccountRepository.DELETE_NO_PASSWORD -> R.string.account_delete_no_password
        AccountRepository.DELETE_OPEN_ORDER -> R.string.account_delete_open_order
        AccountRepository.DELETE_PENDING_PAYOUT -> R.string.account_delete_pending_payout
        AccountRepository.DELETE_WALLET_NOT_EMPTY -> R.string.account_delete_wallet
        else -> R.string.account_delete_failed
    }
}
