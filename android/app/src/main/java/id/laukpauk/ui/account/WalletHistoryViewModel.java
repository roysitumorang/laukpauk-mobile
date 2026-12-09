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
import id.laukpauk.data.repository.UserRepository;

/** HistoriDompet: the wallet history ({@code GET buyer/wallets}) in tabs Semua / Potongan Transaksi / Pengembalian. */
public class WalletHistoryViewModel extends ViewModel {

    /** The tabs' {@code wallet_transfer_type}s, in order: all, spent on transactions, refunds. */
    @SuppressWarnings("unchecked")
    static final List<Integer>[] TAB_TYPES = new List[]{null, Collections.singletonList(BuyerWallet.TYPE_PAYMENT),
            Arrays.asList(BuyerWallet.TYPE_CANCELLATION_REFUND, BuyerWallet.TYPE_REVISION_REFUND,
                    BuyerWallet.TYPE_PAYOUT_REJECTED)};

    private final UserRepository repository;
    private final MutableLiveData<Integer> type = new MutableLiveData<>(0);
    private final MediatorLiveData<Resource<List<BuyerWallet>>> history = new MediatorLiveData<>();
    private LiveData<Resource<List<BuyerWallet>>> source;
    private boolean loaded;

    public WalletHistoryViewModel(UserRepository repository, int initialType) {
        this.repository = repository;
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

    public void load() {
        loaded = true;
        if (source != null) {
            history.removeSource(source);
        }
        Integer j = type.getValue();
        source = repository.getWallets(TAB_TYPES[j == null || j < 0 || j >= TAB_TYPES.length ? 0 : j]);
        history.addSource(source, history::setValue);
    }
}
