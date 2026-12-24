package id.laukpauk.ui.auth

import id.laukpauk.data.repository.AuthRepository
import id.laukpauk.data.repository.AuthRepository.LoginResult
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.ui.common.CodeResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient

/** Signing in with the phone number and password, and with a code too when the backend wants one. */
class LoginViewModel(private val repository: AuthRepository, client: OkHttpClient) : CodeViewModel(client) {

    private val _isCodeStep = MutableStateFlow(false)

    /** The credentials were right and a code is needed too (or a new one, when none is waited for any more). */
    val isCodeStep: StateFlow<Boolean> = _isCodeStep.asStateFlow()

    /** The number last signed in with. */
    var login = ""
        private set

    /** Signs in; a 202 shows the code to send from the account's WhatsApp. */
    fun signIn(login: String, password: String) {
        this.login = login
        request({ repository.login(login, password, it) }) { answer ->
            val result = answer.data
            when {
                !answer.isSuccess || result == null -> tell(AuthEvent.ConnectionFailed)
                result.otp != null -> waitForCode(login, result.otp)
                else -> finish(result)
            }
        }
    }

    private fun waitForCode(login: String, code: WhatsappCode) {
        _isCodeStep.value = true
        codes.watch<LoginResult>(code, { repository.signInWhatsapp(login, code.challenge, it) }) { result ->
            when (result) {
                is CodeResult.Done -> tell(AuthEvent.SignedIn(result.value?.phoneConfirmed ?: true))
                CodeResult.Expired -> tell(AuthEvent.CodeExpired)
                is CodeResult.Refused -> refuse(result.message)
            }
        }
    }

    private fun finish(result: LoginResult) {
        if (result.authenticated) {
            tell(AuthEvent.SignedIn(result.phoneConfirmed))
        } else {
            refuse(result.message)
        }
    }

    private fun refuse(message: String) {
        changeAccount()
        tell(AuthEvent.Refused(message))
    }

    /** Back to the number and password, e.g. to change them or after the account locked. */
    fun changeAccount() {
        codes.stop()
        _isCodeStep.value = false
    }

    companion object {
        /** The backend's sign-in refusal for a locked account. */
        const val MESSAGE_LOCKED = "your account has been locked due to too many failed attempts"

        /** The backend's sign-in refusal one wrong password before the account locks. */
        const val MESSAGE_LAST_ATTEMPT = "you have one more attempt before your account is locked"
    }
}
