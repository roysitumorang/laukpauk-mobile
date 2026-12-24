package id.laukpauk.data.repository

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.BuyerPayout
import id.laukpauk.data.model.account.BuyerPoint
import id.laukpauk.data.model.account.BuyerWallet
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.data.remote.UserApi
import id.laukpauk.util.Json
import java.io.File
import kotlinx.coroutines.flow.filterNotNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody

/** The signed-in user's profile, wallet, vouchers and points. */
class UserRepository(deps: RepositoryDeps, private val vouchers: VoucherRepository) : BaseRepository(deps) {

    private val api: UserApi = api(UserApi::class.java)

    /** The signed-in buyer (`GET buyer/users/me`); data is null on an empty answer. */
    suspend fun getDetailUser(): Resource<UserDetail> = load({ api.me() }) { it?.data }

    /** How many vouchers the buyer has for the cart grand total (see [VoucherRepository.countForCart]). */
    suspend fun getVoucherCount(): Resource<Long> = vouchers.countForCart()

    /**
     * The buyer's wallet history (`GET buyer/wallets`), newest first: the page at [next], null for the first
     * [PAGE_LIMIT]; [types] filters it ([BuyerWallet.TYPE_PAYMENT], ...), null = all.
     */
    suspend fun getWallets(types: List<Int>?, next: String? = null): Resource<Paged<BuyerWallet>> =
        load({ if (next == null) api.wallets(PAGE_LIMIT, types) else api.walletsPage(next) }) {
            Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next)
        }

    /**
     * The buyer's points history (`GET buyer/points`), newest first: the page at [next], null for the first
     * [PAGE_LIMIT]; [pointType] filters it ([BuyerPoint.TYPE_REFERRAL], [BuyerPoint.TYPE_SHOPPING]), null = all.
     */
    suspend fun getPoints(pointType: Int?, next: String? = null): Resource<Paged<BuyerPoint>> =
        load({ if (next == null) api.points(PAGE_LIMIT, pointType) else api.pointsPage(next) }) {
            Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next)
        }

    /** "Tarik Dana" (`POST buyer/payouts`): the payout, or the backend's message. */
    suspend fun requestPayout(
        amount: Long,
        bankName: String,
        bankAccountNumber: String,
        bankAccountHolder: String,
        note: String,
    ): Resource<BuyerPayout> {
        val body = body(
            "amount", amount,
            "bank_name", bankName.trim(),
            "bank_account_number", bankAccountNumber.trim(),
            "bank_account_holder", bankAccountHolder.trim(),
            "note", note.trim(),
        )
        return send({ api.requestPayout(body) }) { it?.data }
    }

    /** The buyer's latest payout (`GET buyer/payouts?limit=1`); null when there is none. */
    suspend fun latestPayout(): Resource<BuyerPayout> = load({ api.payouts(1) }) { it?.data?.rows?.firstOrNull() }

    /** `PUT buyer/users/me` with the name and username; the photo stays. True when saved. */
    suspend fun updateProfile(name: String, username: String): Resource<Boolean> =
        send({ api.updateMe(body("name", name.trim(), "username", username.trim())) }) { it?.data != null }

    /**
     * A new profile photo: uploaded first (`POST buyer/photos/users`), then saved with the buyer's name and username
     * (`PUT buyer/users/me`). True when saved.
     */
    suspend fun updateProfilePhoto(image: File, name: String, username: String): Resource<Boolean> =
        toTheEnd {
            val photo = image.asRequestBody("application/octet-stream".toMediaType())
            val uploaded = send({ api.uploadPhoto(photo) }) { Json.str(Json.objectOrNull(it, "data"), "filename") }
            val filename = uploaded.data
            when {
                !uploaded.isSuccess -> Resource.error(uploaded.message, uploaded.code)
                filename.isNullOrEmpty() -> Resource.error("photo: not saved", 0)
                else -> send({
                    api.updateMe(body("name", name.trim(), "username", username.trim(), "photo", filename))
                }) { it?.data != null }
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
