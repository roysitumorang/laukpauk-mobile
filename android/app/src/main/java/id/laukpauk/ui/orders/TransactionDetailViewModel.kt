package id.laukpauk.ui.orders;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.TransactionRepository;

/**
 * State of Detail Transaksi: the transaction ({@code GET buyer/transactions/:id}), the bank account (for BCA
 * transfers) and delivered-item count.
 */
public class TransactionDetailViewModel extends ViewModel {

    private final TransactionRepository repository;
    private final String transactionId;

    private final MediatorLiveData<Resource<BuyerTransaction>> detail = new MediatorLiveData<>();
    private LiveData<Resource<BuyerTransaction>> detailSource;
    public TransactionDetailViewModel(TransactionRepository repository, String transactionId) {
        this.repository = repository;
        this.transactionId = transactionId;
        load();
    }

    public LiveData<Resource<BuyerTransaction>> getDetail() {
        return detail;
    }

    public void load() {
        if (detailSource != null) {
            detail.removeSource(detailSource);
        }
        detailSource = repository.getBuyerTransaction(transactionId);
        detail.addSource(detailSource, detail::setValue);
    }

    /** Development builds: asks for the order's payment to be simulated (a test-mode payment gateway only). */
    public void simulatePayment(BaseRepository.ResultCallback<Boolean> callback) {
        repository.simulatePayment(transactionId, callback);
    }

    /** "Pesanan Diterima": confirms the order arrived, with a complaint or none (empty). */
    public void orderReceived(String complaint, BaseRepository.ResultCallback<Boolean> callback) {
        repository.orderReceived(transactionId, complaint, callback);
    }
}
