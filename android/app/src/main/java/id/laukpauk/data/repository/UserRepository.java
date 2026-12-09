package id.laukpauk.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.util.Json;
import okhttp3.RequestBody;
import okhttp3.MediaType;
import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.model.account.BuyerWallet;
import id.laukpauk.data.model.account.BuyerPayout;
import id.laukpauk.data.model.account.BuyerPoint;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.remote.UserApi;

/** The signed-in user's profile, wallet, vouchers and points (legacy UserModel / ProfilSayaModel / PointModel). */
public class UserRepository extends BaseRepository {


    private final UserApi api;
    private final VoucherRepository vouchers;

    public UserRepository(RepositoryDeps deps, VoucherRepository vouchers) {
        super(deps);
        this.api = api(UserApi.class);
        this.vouchers = vouchers;
    }

    /** The signed-in buyer ({@code GET buyer/users/me}); data is null on an empty answer. */
    public LiveData<Resource<UserDetail>> getDetailUser() {
        return load(api.me(), UserRepository::me);
    }

    public void getDetailUser(ResultCallback<UserDetail> callback) {
        enqueue(api.me(), UserRepository::me, callback);
    }

    /** The wallet balance: {@code wallet} of {@code GET buyer/users/me}. */
    public LiveData<Resource<Long>> getWalletTotal() {
        return load(api.me(), (AccountResponses.Me body) -> {
            UserDetail user = me(body);
            return user == null ? 0L : user.walletOrZero();
        });
    }

    @Nullable
    static UserDetail me(@Nullable AccountResponses.Me body) {
        return body == null ? null : body.data;
    }

    /** How many vouchers the buyer has for the cart grand total (see {@link VoucherRepository#countForCart}). */
    public LiveData<Resource<Integer>> getVoucherCount() {
        MutableLiveData<Resource<Integer>> live = new MutableLiveData<>(Resource.loading());
        vouchers.countForCart(r -> live.setValue(r.isSuccess()
                ? Resource.success(r.data == null ? 0 : r.data.intValue())
                : Resource.<Integer>error(r.message, r.code)));
        return live;
    }

    /** The buyer's points: {@code points} of {@code GET buyer/users/me}. */
    public LiveData<Resource<Long>> getPoint() {
        return load(api.me(), (AccountResponses.Me body) -> {
            UserDetail user = me(body);
            return user == null ? 0L : user.pointsOrZero();
        });
    }

    /**
     * The buyer's wallet history ({@code GET buyer/wallets}), every page, newest first; {@code types} filters it
     * ({@link BuyerWallet#TYPE_PAYMENT}, ...), null = all.
     */
    public LiveData<Resource<List<BuyerWallet>>> getWallets(@Nullable List<Integer> types) {
        MutableLiveData<Resource<List<BuyerWallet>>> live = new MutableLiveData<>(Resource.loading());
        enqueue(api.wallets(100, types), body -> body, r -> walletsPage(r, new ArrayList<>(), live));
        return live;
    }

    private void walletsPage(Resource<BuyerWallet.Envelope> r, List<BuyerWallet> all,
                             MutableLiveData<Resource<List<BuyerWallet>>> live) {
        if (!r.isSuccess()) {
            live.setValue(Resource.error(r.message, r.code));
            return;
        }
        BuyerWallet.Page page = r.data == null ? null : r.data.data;
        if (page != null && page.rows != null) {
            for (BuyerWallet w : page.rows) {
                if (w != null) {
                    all.add(w);
                }
            }
        }
        String next = page == null || page.links == null ? null : page.links.next;
        if (next == null || next.trim().isEmpty() || page.rows == null || page.rows.isEmpty()) {
            live.setValue(Resource.success(all));
            return;
        }
        enqueue(api.walletsPage(next), body -> body, n -> walletsPage(n, all, live));
    }

    /**
     * The buyer's points history ({@code GET buyer/points}), every page, newest first; {@code pointType} filters it
     * ({@link BuyerPoint#TYPE_REFERRAL}, {@link BuyerPoint#TYPE_SHOPPING}), null = all.
     */
    public LiveData<Resource<List<BuyerPoint>>> getPoints(@Nullable Integer pointType) {
        MutableLiveData<Resource<List<BuyerPoint>>> live = new MutableLiveData<>(Resource.loading());
        enqueue(api.points(100, pointType), body -> body, r -> pointsPage(r, new ArrayList<>(), live));
        return live;
    }

    private void pointsPage(Resource<BuyerPoint.Envelope> r, List<BuyerPoint> all,
                            MutableLiveData<Resource<List<BuyerPoint>>> live) {
        if (!r.isSuccess()) {
            live.setValue(Resource.error(r.message, r.code));
            return;
        }
        BuyerPoint.Page page = r.data == null ? null : r.data.data;
        if (page != null && page.rows != null) {
            for (BuyerPoint p : page.rows) {
                if (p != null) {
                    all.add(p);
                }
            }
        }
        String next = page == null || page.links == null ? null : page.links.next;
        if (next == null || next.trim().isEmpty() || page.rows == null || page.rows.isEmpty()) {
            live.setValue(Resource.success(all));
            return;
        }
        enqueue(api.pointsPage(next), body -> body, n -> pointsPage(n, all, live));
    }

    /** {@code POST buyer/payouts}'s messages the app explains. */
    public static final String PAYOUT_PENDING = "payout: a pending one exists";
    public static final String PAYOUT_EXCEEDS_WALLET = "amount: exceeds the wallet";

    /** "Tarik Dana" ({@code POST buyer/payouts}): the payout, or the backend's message. */
    public void requestPayout(long amount, String bankName, String bankAccountNumber, String bankAccountHolder,
                              String note, ResultCallback<BuyerPayout> callback) {
        enqueue(api.requestPayout(body("amount", amount, "bank_name", bankName.trim(),
                        "bank_account_number", bankAccountNumber.trim(), "bank_account_holder", bankAccountHolder.trim(),
                        "note", note.trim())),
                (BuyerPayout.One body) -> body == null ? null : body.data, callback);
    }

    /** The buyer's latest payout ({@code GET buyer/payouts?limit=1}); null when there is none. */
    public void latestPayout(ResultCallback<BuyerPayout> callback) {
        enqueue(api.payouts(1), (BuyerPayout.Envelope body) -> body == null || body.data == null
                || body.data.rows == null || body.data.rows.isEmpty() ? null : body.data.rows.get(0), callback);
    }

    /** The message of {@code PUT buyer/users/me} for a username another account has. */
    public static final String TAKEN_USERNAME = "username: already exists";

    /** {@code PUT buyer/users/me} with the name and username; the photo stays. True when saved. */
    public void updateProfile(String name, String username, ResultCallback<Boolean> callback) {
        enqueue(api.updateMe(body("name", name.trim(), "username", username.trim())),
                (AccountResponses.Me body) -> me(body) != null, callback);
    }

    /**
     * A new profile photo: uploaded first ({@code POST buyer/photos/users}), then saved with the buyer's name and
     * username ({@code PUT buyer/users/me}). True when saved.
     */
    public void updateProfilePhoto(java.io.File image, String name, String username, ResultCallback<Boolean> callback) {
        enqueue(api.uploadPhoto(RequestBody.create(image, MediaType.get("application/octet-stream"))),
                body -> Json.str(Json.objectOrNull(body, "data"), "filename", ""), r -> {
                    if (!r.isSuccess() || r.data == null || r.data.isEmpty()) {
                        callback.onResult(r.isSuccess() ? Resource.error("photo: not saved", 0) : Resource.error(r.message, r.code));
                        return;
                    }
                    enqueue(api.updateMe(body("name", name.trim(), "username", username.trim(), "photo", r.data)),
                            (AccountResponses.Me body) -> me(body) != null, callback);
                });
    }
}
