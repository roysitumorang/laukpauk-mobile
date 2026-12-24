package id.laukpauk.ui.auth

import id.laukpauk.data.repository.AuthRepository
import okhttp3.OkHttpClient

/** What is typed on the Registrasi screen. */
data class Registration(
    val name: String,
    val username: String,
    val phoneNumber: String,
    val password: String,
    val referralCode: String,
)

/** Registering, then signing in right away with the new account. */
class RegisterViewModel(private val repository: AuthRepository, client: OkHttpClient) : CodeViewModel(client) {

    fun register(r: Registration) {
        request({ repository.register(r.name, r.username, r.phoneNumber, r.password, r.referralCode, it) }) { answer ->
            val result = answer.data
            when {
                !answer.isSuccess || result == null -> tell(AuthEvent.ConnectionFailed)
                !result.success -> tell(AuthEvent.Refused(result.message))
                else -> signIn(r)
            }
        }
    }

    /**
     * If that fails, or the backend wants a WhatsApp code too (otp_required_for_login), the Login screen opens to sign
     * in there.
     */
    private fun signIn(r: Registration) {
        request({ repository.login(r.phoneNumber, r.password, it) }) { answer ->
            val result = answer.data?.takeIf { answer.isSuccess && it.authenticated }
            tell(if (result != null) AuthEvent.SignedIn(result.phoneConfirmed) else AuthEvent.Registered)
        }
    }
}
