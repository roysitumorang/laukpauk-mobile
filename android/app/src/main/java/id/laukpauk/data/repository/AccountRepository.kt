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

    /** Forgets the stored session and what belongs to it, and resets the badges; then answers true. */
    private fun forgetSession(callback: ResultCallback<Boolean>) {
        session.clearSignIn()
        cart.clearTransactionSession {
            notification.refreshUnreadCount()
            callback.onResult(Resource.success(true))
        }
    }

    /**
     * Sign-out: the device's push target is removed first, then the JWT is deleted on the backend
     * (`DELETE buyer/users/sign_out`); both calls need the still-valid JWT. Then the stored session is cleared, the
     * transaction session is removed and the badges reset, even when a call failed. Callback gets true when logged
     * out.
     */
    fun logout(callback: ResultCallback<Boolean>) {
        push.onSigningOut {
            enqueue(api.signOut(), { true }, ResultCallback<Boolean> { signedOut ->
                if (!signedOut.isSuccess) {
                    Log.w(TAG, "signOut failed: ${signedOut.message}")
                }
                forgetSession(callback)
            })
        }
    }

    /**
     * `PUT buyer/users/password` with both passwords base64-encoded like sign-in's. The backend deletes every JWT of
     * the buyer on success, so the device's push target is removed first, while the JWT still works, and saved again
     * when the change fails. On success the stored session is cleared like on sign-out and the callback gets true; a
     * failure carries the backend's message ([WRONG_CURRENT_PASSWORD], [REUSED_PASSWORD]).
     */
    fun changePassword(currentPassword: String?, newPassword: String?, callback: ResultCallback<Boolean>) {
        val request = body(
            "current_password", AuthRepository.base64(currentPassword),
            "new_password", AuthRepository.base64(newPassword),
        )
        push.onSigningOut {
            enqueue(api.changePassword(request), { true }, ResultCallback<Boolean> { changed ->
                if (changed.isSuccess) {
                    forgetSession(callback)
                } else {
                    push.onSignedIn()
                    callback.onResult(changed)
                }
            })
        }
    }

    /**
     * `DELETE buyer/users/me` with the password (base64-encoded). The backend deletes every JWT of the account, and
     * with them the device's push target. On success the stored session is cleared like on sign-out and the callback
     * gets true; a refusal carries the backend's message ([DELETE_WRONG_PASSWORD], ...).
     */
    fun deleteAccount(password: String?, callback: ResultCallback<Boolean>) {
        val request = body("password", AuthRepository.base64(password))
        enqueue(api.deleteAccount(request), { true }, ResultCallback<Boolean> { deleted ->
            if (deleted.isSuccess) {
                forgetSession(callback)
            } else {
                callback.onResult(deleted)
            }
        })
    }

    /**
     * `POST buyer/users/mobile_phone/change` with the new number and the current password (base64-encoded): a code to
     * send from the new number's WhatsApp. A refusal carries the backend's message ([WRONG_PASSWORD],
     * [INVALID_NUMBER], [SAME_NUMBER], [TAKEN_NUMBER]).
     */
    fun changeMobilePhone(newNumber: String, currentPassword: String?, callback: ResultCallback<WhatsappCode>) {
        val request = body(
            "mobile_phone", newNumber.trim(),
            "current_password", AuthRepository.base64(currentPassword),
        )
        enqueue(api.changeMobilePhone(request), { AuthRepository.codeOf(it) }, callback)
    }

    /**
     * `POST buyer/users/mobile_phone/change/confirm`, polled after mobile_phone/change. DONE once the code came from
     * the new number (the returned user is stored), WAITING before, EXPIRED once it expired or was replaced, REFUSED
     * with [TAKEN_NUMBER] when another account took the number meanwhile.
     */
    fun confirmMobilePhoneChange(challenge: String?, callback: ResultCallback<CodeWait<Boolean>>) {
        enqueue(api.confirmMobilePhoneChange(body("challenge", challenge)), { body ->
            if (AuthRepository.isWaiting(body)) {
                return@enqueue CodeWait.waiting()
            }
            Json.objectOrNull(body, "data")?.let { session.updateCurrentUser(it) }
            CodeWait.done(true)
        }) { r ->
            val taken = r.code == 422 && r.message == TAKEN_NUMBER
            callback.onResult(
                if (taken) Resource.success(CodeWait.refused(TAKEN_NUMBER)) else AuthRepository.codeWaitError(r)
            )
        }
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
