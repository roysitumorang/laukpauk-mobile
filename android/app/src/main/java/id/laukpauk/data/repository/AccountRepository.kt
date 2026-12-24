package id.laukpauk.data.repository

import android.util.Log
import id.laukpauk.data.Resource
import id.laukpauk.data.remote.AccountApi
import id.laukpauk.util.Json

/** Account actions: logout, password and phone number change, account deletion. Profile and wallet: [UserRepository]. */
class AccountRepository(
    deps: RepositoryDeps,
    private val cart: CartRepository,
    private val notification: NotificationRepository,
    private val push: PushRepository,
) : BaseRepository(deps) {

    private val api: AccountApi = api(AccountApi::class.java)

    /** Forgets the stored session and what belongs to it, and resets the badges. */
    private fun forgetSession() {
        session.clearSignIn()
        cart.clearTransactionSession()
        notification.refreshUnreadCount()
    }

    /**
     * Sign-out: the device's push target is removed first, then the JWT is deleted on the backend
     * (`DELETE buyer/users/sign_out`); both calls need the still-valid JWT. Then the stored session is cleared, the
     * transaction session is removed and the badges reset, even when a call failed.
     */
    suspend fun logout() = toTheEnd {
        push.onSigningOut()
        val signedOut = send({ api.signOut() }) { }
        if (!signedOut.isSuccess) {
            Log.w(TAG, "signOut failed: ${signedOut.message}")
        }
        forgetSession()
    }

    /**
     * `PUT buyer/users/password` with both passwords base64-encoded like sign-in's. The backend deletes every JWT of
     * the buyer on success, so the device's push target is removed first, while the JWT still works, and saved again
     * when the change fails. On success the stored session is cleared like on sign-out and the answer is true; a
     * failure carries the backend's message ([WRONG_CURRENT_PASSWORD], [REUSED_PASSWORD]).
     */
    suspend fun changePassword(currentPassword: String?, newPassword: String?): Resource<Boolean> =
        toTheEnd {
            val request = body(
                "current_password", AuthRepository.base64(currentPassword),
                "new_password", AuthRepository.base64(newPassword),
            )
            push.onSigningOut()
            val changed = send({ api.changePassword(request) }) { true }
            if (changed.isSuccess) {
                forgetSession()
            } else {
                push.onSignedIn()
            }
            changed
        }

    /**
     * `DELETE buyer/users/me` with the password (base64-encoded). The backend deletes every JWT of the account, and
     * with them the device's push target. On success the stored session is cleared like on sign-out and the answer
     * is true; a refusal carries the backend's message ([DELETE_WRONG_PASSWORD], ...).
     */
    suspend fun deleteAccount(password: String?): Resource<Boolean> {
        val request = body("password", AuthRepository.base64(password))
        return send({ api.deleteAccount(request) }) {
            forgetSession()
            true
        }
    }

    /**
     * `POST buyer/users/mobile_phone/change` with the new number and the current password (base64-encoded): a code to
     * send from the new number's WhatsApp. A refusal carries the backend's message ([WRONG_PASSWORD],
     * [INVALID_NUMBER], [SAME_NUMBER], [TAKEN_NUMBER]).
     */
    suspend fun changeMobilePhone(newNumber: String, currentPassword: String?): Resource<WhatsappCode> {
        val request = body(
            "mobile_phone", newNumber.trim(),
            "current_password", AuthRepository.base64(currentPassword),
        )
        return send({ api.changeMobilePhone(request) }) { AuthRepository.codeOf(it) }
    }

    /**
     * `POST buyer/users/mobile_phone/change/confirm`, polled after mobile_phone/change. DONE once the code came from
     * the new number (the returned user is stored), WAITING before, EXPIRED once it expired or was replaced, REFUSED
     * with [TAKEN_NUMBER] when another account took the number meanwhile.
     */
    suspend fun confirmMobilePhoneChange(challenge: String?): Resource<CodeWait<Boolean>> {
        val answer = send({ api.confirmMobilePhoneChange(body("challenge", challenge)) }) { body ->
            if (AuthRepository.isWaiting(body)) {
                CodeWait.waiting()
            } else {
                Json.objectOrNull(body, "data")?.let { session.updateCurrentUser(it) }
                CodeWait.done(true)
            }
        }
        val isTaken = answer.code == 422 && answer.message == TAKEN_NUMBER
        return if (isTaken) Resource.success(CodeWait.refused(TAKEN_NUMBER)) else AuthRepository.codeWaitError(answer)
    }

    companion object {
        private const val TAG = "AccountRepository"

        /** The message of `PUT buyer/users/password` for a wrong current password. */
        const val WRONG_CURRENT_PASSWORD = "current_password: invalid"

        /** The message of `PUT buyer/users/password` for a new password equal to the current one. */
        const val REUSED_PASSWORD = "new_password: current password reuse prohibited"

        /** The messages of `DELETE buyer/users/me` the screen explains. */
        const val DELETE_WRONG_PASSWORD = "password: invalid"
        const val DELETE_NO_PASSWORD = "password: not set"
        const val DELETE_OPEN_ORDER = "transactions: an order is still open"
        const val DELETE_PENDING_PAYOUT = "payouts: a payout is still pending"
        const val DELETE_WALLET_NOT_EMPTY = "wallet: not empty, request a payout first"

        /** The messages of `POST buyer/users/mobile_phone/change` the screen explains. */
        const val WRONG_PASSWORD = "current_password: invalid"
        const val INVALID_NUMBER = "mobile_phone: is invalid"
        const val SAME_NUMBER = "mobile_phone: is the current one"
        const val TAKEN_NUMBER = "mobile_phone: already exists"
    }
}
