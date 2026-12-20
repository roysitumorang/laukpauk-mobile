package id.laukpauk.ui.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.account.BuyerWallet;
import id.laukpauk.data.model.account.BuyerPayout;
import id.laukpauk.data.repository.PagedList;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.SettingRepository;
import id.laukpauk.data.repository.UserRepository;

/** HistoriDompet: the wallet history ({@code GET buyer/wallets}) in tabs Semua / Potongan Transaksi / Pengembalian. */
public class WalletHistoryViewModel extends ViewModel {

    /** The tabs' {@code wallet_transfer_type}s, in order: all, spent on transactions, refunds. */
    @SuppressWarnings("unchecked")
    static final List<Integer>[] TAB_TYPES = new List[]{null, Collections.singletonList(BuyerWallet.TYPE_PAYMENT),
            Arrays.asList(BuyerWallet.TYPE_CANCELLATION_REFUND, BuyerWallet.TYPE_REVISION_REFUND,
                    BuyerWallet.TYPE_PAYOUT_REJECTED)};

    private final UserRepository repository;
    private final SettingRepository settings;
    /** The latest payout ("Tarik Dana"), for the card above the history; null without one. */
    private final MutableLiveData<BuyerPayout> payout = new MutableLiveData<>();
    /** The setting's minimum_payout_amount; 0 until it is read. */
    private final MutableLiveData<Long> minimumPayout = new MutableLiveData<>(0L);
    private final MutableLiveData<Integer> type = new MutableLiveData<>(0);
    private final MediatorLiveData<Resource<List<BuyerWallet>>> history = new MediatorLiveData<>();
    private PagedList<BuyerWallet> source;
    private boolean loaded;

    public WalletHistoryViewModel(UserRepository repository, SettingRepository settings, int initialType) {
        this.repository = repository;
        this.settings = settings;
        type.setValue(initialType);
    }

    public LiveData<Integer> getType() {
        return type;
    }

    public LiveData<Resource<List<BuyerWallet>>> getHistory() {
        return history;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public void selectType(int value) {
        Integer current = type.getValue();
        if (current == null || current != value) {
            type.setValue(value);
            load();
        }
    }

    public LiveData<BuyerPayout> getPayout() {
        return payout;
    }

    public LiveData<Long> getMinimumPayout() {
        return minimumPayout;
    }

    /** "Tarik Dana": on success the history, the wallet and the payout card are reloaded. */
    public void requestPayout(long amount, String bankName, String bankAccountNumber, String bankAccountHolder,
                              String note, BaseRepository.ResultCallback<BuyerPayout> callback) {
        repository.requestPayout(amount, bankName, bankAccountNumber, bankAccountHolder, note, result -> {
            if (result.isSuccess()) {
                load();
            }
            callback.onResult(result);
        });
    }

    /** First open, a tab change and pull-to-refresh: the history, the latest payout and the minimum. */
    public void load() {
        loaded = true;
        repository.latestPayout(r -> payout.setValue(r.isSuccess() ? r.data : payout.getValue()));
        settings.getBuyerSetting(r -> {
            if (r.isSuccess() && r.data != null) {
                minimumPayout.setValue(r.data.minimumPayoutAmount);
            }
        });
        if (source != null) {
            history.removeSource(source.rows());
        }
        Integer j = type.getValue();
        source = repository.getWallets(TAB_TYPES[j == null || j < 0 || j >= TAB_TYPES.length ? 0 : j]);
        history.addSource(source.rows(), history::setValue);
    }

    /** The next page, when the buyer scrolls to the end of the list. */
    public void loadMore() {
        if (source != null) {
            source.loadMore();
        }
    }
}
