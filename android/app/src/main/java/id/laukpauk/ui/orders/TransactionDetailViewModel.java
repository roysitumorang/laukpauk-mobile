package id.laukpauk.ui.orders;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.model.orders.TransactionResponses;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.CartRepository;
import id.laukpauk.data.repository.DeliveryRepository;
import id.laukpauk.data.repository.SettingRepository;
import id.laukpauk.data.repository.TransactionRepository;

/**
 * State of Detail Transaksi: the transaction ({@code GET buyer/transactions/:id}), the bank account (for BCA
 * transfers) and delivered-item count.
 */
public class TransactionDetailViewModel extends ViewModel {

    private final TransactionRepository repository;
    private final DeliveryRepository delivery;
    private final SettingRepository settings;
    private final CartRepository cart;
    private final String transactionId;

    private final MediatorLiveData<Resource<BuyerTransaction>> detail = new MediatorLiveData<>();
    private LiveData<Resource<BuyerTransaction>> detailSource;
    /** {bankAccountNumber, bankAccountOwner}; null until the settings answered. */
    private final MutableLiveData<String[]> bankAccount = new MutableLiveData<>();

    public TransactionDetailViewModel(TransactionRepository repository, DeliveryRepository delivery,
                                    SettingRepository settings, CartRepository cart, String transactionId) {
        this.repository = repository;
        this.delivery = delivery;
        this.settings = settings;
        this.cart = cart;
        this.transactionId = transactionId;
        loadBankAccount();
        load();
    }

    public LiveData<Resource<BuyerTransaction>> getDetail() {
        return detail;
    }

    public LiveData<String[]> getBankAccount() {
        return bankAccount;
    }

    private void loadBankAccount() {
        // bank_account_number and bank_account_holder of GET buyer/setting
        settings.getBuyerSetting(r -> {
            String number = r.isSuccess() && r.data != null ? r.data.bankAccountNumber : null;
            String holder = r.isSuccess() && r.data != null ? r.data.bankAccountHolder : null;
            bankAccount.setValue(new String[]{number, holder});
        });
    }

    public void load() {
        if (detailSource != null) {
            detail.removeSource(detailSource);
        }
        detailSource = repository.getBuyerTransaction(transactionId);
        detail.addSource(detailSource, detail::setValue);
    }

    /** "Pesanan Diterima": confirms the order arrived, with a complaint or none (empty). */
    public void orderReceived(String complaint, BaseRepository.ResultCallback<Boolean> callback) {
        repository.orderReceived(transactionId, complaint, callback);
    }

    public void reorder(BaseRepository.ResultCallback<TransactionResponses.Reorder> callback) {
        repository.reorder(transactionId, callback);
    }

    public void refreshCartCount() {
        cart.refreshCartCount();
    }
}
