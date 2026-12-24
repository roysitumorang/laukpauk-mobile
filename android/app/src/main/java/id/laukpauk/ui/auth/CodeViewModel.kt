package id.laukpauk.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.Resource
import id.laukpauk.data.repository.BaseRepository.ResultCallback
import id.laukpauk.ui.common.CodeWatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import okhttp3.OkHttpClient

/** What an auth screen does once. */
sealed interface AuthEvent {
    data object ConnectionFailed : AuthEvent

    /** The code expired before it came. */
    data object CodeExpired : AuthEvent

    /** Refused, with the backend's message. */
    data class Refused(val message: String) : AuthEvent

    /** What the screen is for is done: the phone confirmed, the account unlocked, the password changed. */
    data object Done : AuthEvent

    data class SignedIn(val isPhoneConfirmed: Boolean) : AuthEvent

    /** Registered, but signing in has to be done on the Login screen. */
    data object Registered : AuthEvent
}

/** State and events shared by the auth screens: busy while a request runs, and the code the user has to send. */
abstract class CodeViewModel(client: OkHttpClient) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val codes = CodeWatcher(viewModelScope, client)

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events: Flow<AuthEvent> = _events.receiveAsFlow()

    protected fun tell(event: AuthEvent) {
        _events.trySend(event)
    }

    /** Sends a request, unless one runs already. */
    protected fun <T> request(send: (ResultCallback<T>) -> Unit, onAnswer: (Resource<T>) -> Unit) {
        if (isBusy.value) {
            return
        }
        _isBusy.value = true
        send {
            _isBusy.value = false
            onAnswer(it)
        }
    }
}
