package id.laukpauk.ui.orders;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.model.orders.BuyerTransactionItem;
import id.laukpauk.data.repository.BaseRepository;
import id.laukpauk.data.repository.CartRepository;
import id.laukpauk.data.repository.TransactionRepository;

/**
 * State of Repeat Order: the old transaction ({@code GET buyer/transactions/:id}), its number and items, and adding
 * the items to the cart ({@code POST buyer/cart}).
 */
public class RepeatOrderViewModel extends ViewModel {

    private final TransactionRepository transaction;
    private final CartRepository cart;
    private final String transactionId;

    private final MediatorLiveData<Resource<BuyerTransaction>> detail = new MediatorLiveData<>();
    private LiveData<Resource<BuyerTransaction>> detailSource;
    private final MutableLiveData<Boolean> processing = new MutableLiveData<>(false);

    public RepeatOrderViewModel(TransactionRepository transaction, CartRepository cart, String transactionId) {
        this.transaction = transaction;
        this.cart = cart;
        this.transactionId = transactionId;
        refresh();
    }

    public LiveData<Resource<BuyerTransaction>> getDetail() {
        return detail;
    }

    public LiveData<Boolean> getProcessing() {
        return processing;
    }

    /** Loads (or, on pull-to-refresh, reloads) the transaction. */
    public void refresh() {
        if (detailSource != null) {
            detail.removeSource(detailSource);
        }
        detailSource = transaction.getBuyerTransaction(transactionId);
        detail.addSource(detailSource, detail::setValue);
    }

    /** What "Masukkan ke keranjang" did: the names of the items left out, and whether any item was added. */
    public static final class Added {
        public final List<String> skippedNames;
        public final boolean anyAdded;

        Added(List<String> skippedNames, boolean anyAdded) {
            this.skippedNames = skippedNames;
            this.anyAdded = anyAdded;
        }
    }

    /**
     * Adds every item of the transaction to the cart, its quantity on top of what is already there and its note;
     * items that are gone or out of stock are left out ({@code skip_unavailable}). SUCCESS when the cart was saved.
     */
    public void addToCart(BaseRepository.ResultCallback<Added> callback) {
        Resource<BuyerTransaction> res = detail.getValue();
        if (Boolean.TRUE.equals(processing.getValue()) || res == null || res.data == null || res.data.items == null) {
            return;
        }
        Map<String, Long> quantities = new LinkedHashMap<>();
        Map<String, String> notes = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        for (BuyerTransactionItem item : res.data.items) {
            if (item == null || item.productVariantId == null || item.quantity <= 0) {
                continue;
            }
            names.put(item.productVariantId, item.productName == null ? "" : item.productName);
            Long q = quantities.get(item.productVariantId);
            quantities.put(item.productVariantId, (q == null ? 0 : q) + item.quantity);
            if (item.buyerNote != null && !item.buyerNote.trim().isEmpty()) {
                notes.put(item.productVariantId, item.buyerNote.trim());
            }
        }
        if (quantities.isEmpty()) {
            return;
        }
        processing.setValue(true);
        cart.addAvailableVariants(quantities, notes, result -> {
            processing.setValue(false);
            if (!result.isSuccess()) {
                callback.onResult(Resource.<Added>error(result.message, result.code));
                return;
            }
            List<String> skipped = new ArrayList<>();
            int skippedOfOrder = 0;
            if (result.data != null && result.data.skippedProductVariantIds != null) {
                for (String id : result.data.skippedProductVariantIds) {
                    String name = names.get(id);
                    if (name != null) {
                        skippedOfOrder++;
                        if (!name.isEmpty() && !skipped.contains(name)) {
                            skipped.add(name);
                        }
                    }
                }
            }
            callback.onResult(Resource.success(new Added(skipped, skippedOfOrder < quantities.size())));
        });
    }
}
