package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.BuyerPayout
import id.laukpauk.data.model.account.BuyerPoint
import id.laukpauk.data.model.account.BuyerWallet
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.data.remote.UserApi
import id.laukpauk.util.Json
import java.io.File
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody

/** The signed-in user's profile, wallet, vouchers and points. */
class UserRepository(deps: RepositoryDeps, private val vouchers: VoucherRepository) : BaseRepository(deps) {

    private val api: UserApi = api(UserApi::class.java)

    /** The signed-in buyer (`GET buyer/users/me`); data is null on an empty answer. */
    fun getDetailUser(): LiveData<Resource<UserDetail>> = load(api.me()) { it?.data }

    /** The wallet balance: `wallet` of `GET buyer/users/me`. */
    fun getWalletTotal(): LiveData<Resource<Long>> = load(api.me()) { it?.data?.walletOrZero() ?: 0L }

    /** The buyer's points: `points` of `GET buyer/users/me`. */
    fun getPoint(): LiveData<Resource<Long>> = load(api.me()) { it?.data?.pointsOrZero() ?: 0L }

    /** How many vouchers the buyer has for the cart grand total (see [VoucherRepository.countForCart]). */
    fun getVoucherCount(): LiveData<Resource<Int>> {
        val live = MutableLiveData<Resource<Int>>(Resource.loading())
        vouchers.countForCart { r ->
            live.value = if (r.isSuccess) Resource.success(r.data?.toInt() ?: 0) else Resource.error(r.message, r.code)
        }
        return live
    }

    /**
     * The buyer's wallet history (`GET buyer/wallets`), newest first, [PAGE_LIMIT] at a time; [types] filters it
     * ([BuyerWallet.TYPE_PAYMENT], ...), null = all.
     */
    fun getWallets(types: List<Int>?): PagedList<BuyerWallet> = PagedList { next, callback ->
        enqueue(
            if (next == null) api.wallets(PAGE_LIMIT, types) else api.walletsPage(next),
            { Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next) },
            callback,
        )
    }

    /**
     * The buyer's points history (`GET buyer/points`), newest first, [PAGE_LIMIT] at a time; [pointType] filters it
     * ([BuyerPoint.TYPE_REFERRAL], [BuyerPoint.TYPE_SHOPPING]), null = all.
     */
    fun getPoints(pointType: Int?): PagedList<BuyerPoint> = PagedList { next, callback ->
        enqueue(
            if (next == null) api.points(PAGE_LIMIT, pointType) else api.pointsPage(next),
            { Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next) },
            callback,
        )
    }

    /** "Tarik Dana" (`POST buyer/payouts`): the payout, or the backend's message. */
    fun requestPayout(
        amount: Long,
        bankName: String,
        bankAccountNumber: String,
        bankAccountHolder: String,
        note: String,
        callback: ResultCallback<BuyerPayout>,
    ) {
        val body = body(
            "amount", amount,
            "bank_name", bankName.trim(),
            "bank_account_number", bankAccountNumber.trim(),
            "bank_account_holder", bankAccountHolder.trim(),
            "note", note.trim(),
        )
        enqueue(api.requestPayout(body), { it?.data }, callback)
    }

    /** The buyer's latest payout (`GET buyer/payouts?limit=1`); null when there is none. */
    fun latestPayout(callback: ResultCallback<BuyerPayout>) {
        enqueue(api.payouts(1), { it?.data?.rows?.firstOrNull() }, callback)
    }

    /** `PUT buyer/users/me` with the name and username; the photo stays. True when saved. */
    fun updateProfile(name: String, username: String, callback: ResultCallback<Boolean>) {
        enqueue(api.updateMe(body("name", name.trim(), "username", username.trim())), { it?.data != null }, callback)
    }

    /**
     * A new profile photo: uploaded first (`POST buyer/photos/users`), then saved with the buyer's name and username
     * (`PUT buyer/users/me`). True when saved.
     */
    fun updateProfilePhoto(image: File, name: String, username: String, callback: ResultCallback<Boolean>) {
        val photo = image.asRequestBody("application/octet-stream".toMediaType())
        enqueue(api.uploadPhoto(photo), { Json.str(Json.objectOrNull(it, "data"), "filename") }) { r ->
            val filename = r.data
            when {
                !r.isSuccess -> callback.onResult(Resource.error(r.message, r.code))
                filename.isNullOrEmpty() -> callback.onResult(Resource.error("photo: not saved", 0))
                else -> enqueue(
                    api.updateMe(body("name", name.trim(), "username", username.trim(), "photo", filename)),
                    { it?.data != null },
                    callback,
                )
            }
        }
    }

    companion object {
        /** Rows per page of the buyer's history lists. */
        const val PAGE_LIMIT = 25

        /** `POST buyer/payouts`'s messages the app explains. */
        const val PAYOUT_PENDING = "payout: a pending one exists"
        const val PAYOUT_EXCEEDS_WALLET = "amount: exceeds the wallet"

        /** The message of `PUT buyer/users/me` for a username another account has. */
        const val TAKEN_USERNAME = "username: already exists"
    }
}
