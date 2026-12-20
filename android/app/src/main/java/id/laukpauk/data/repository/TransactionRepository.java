package id.laukpauk.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.orders.BuyerTransactionResponses;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.Paged;
import id.laukpauk.data.remote.TransactionApi;

/**
 * The buyer's transactions: {@code GET buyer/transactions} (list, detail) and receiving one.
 */
public class TransactionRepository extends BaseRepository {

    private final TransactionApi api;

    public TransactionRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(TransactionApi.class);
    }

    /** Rows per page of {@code GET buyer/transactions}. */
    public static final int PAGE_LIMIT = 25;

    /**
     * {@code GET buyer/transactions}: the first page. {@code status} 0..8 or null (all); {@code start} / {@code end}
     * the creation dates (RFC 3339) or null.
     */
    public void getBuyerTransactions(@Nullable Integer status, @Nullable String start, @Nullable String end,
                                     ResultCallback<Paged<BuyerTransaction>> callback) {
        enqueue(api.buyerTransactions(PAGE_LIMIT, status, start, end), TransactionRepository::page, callback);
    }

    /** The page at {@code next} ({@code data.links.next} of the previous page). */
    public void getBuyerTransactionsPage(String next, ResultCallback<Paged<BuyerTransaction>> callback) {
        enqueue(api.buyerTransactionsPage(next), TransactionRepository::page, callback);
    }

    /** Rows and next-page URL of a {@code GET buyer/transactions} page. */
    public static Paged<BuyerTransaction> page(@Nullable BuyerTransactionResponses.Page body) {
        BuyerTransactionResponses.PageData data = body == null ? null : body.data;
        if (data == null) {
            return Paged.empty();
        }
        List<BuyerTransaction> rows = new ArrayList<>();
        if (data.rows != null) {
            for (BuyerTransaction t : data.rows) {
                if (t != null) {
                    rows.add(t);
                }
            }
        }
        return new Paged<>(rows, data.links == null ? null : data.links.next);
    }

    /** {@code GET buyer/transactions/:id}: the transaction with its items; ERROR 404 when it is not there. */
    public LiveData<Resource<BuyerTransaction>> getBuyerTransaction(String transactionId) {
        return load(api.buyerTransaction(transactionId),
                (BuyerTransactionResponses.One body) -> body == null ? null : body.data);
    }

    /**
     * {@code PUT buyer/transactions/:id/receive}: confirms a shipped transaction arrived, with the complaint (trimmed;
     * empty for a plain receipt). SUCCESS(true) when the server saved it.
     */
    public void orderReceived(String transactionId, String complaint, ResultCallback<Boolean> callback) {
        enqueue(api.receive(transactionId, body("complaint", complaint == null ? "" : complaint.trim())),
                (BuyerTransactionResponses.One body) -> body != null && body.data != null, callback);
    }

    /**
     * Development builds: asks the backend to pay the unpaid order as if the buyer paid (a test-mode payment gateway
     * only). SUCCESS(true) once asked; the order turns paid a little later. ERROR 422 with the backend's reason.
     */
    public void simulatePayment(String transactionId, ResultCallback<Boolean> callback) {
        enqueue(api.simulatePayment(transactionId), (Void body) -> true, callback);
    }

    /** The invoice page (HTML) of one of the buyer's transactions. */
    public void invoice(String transactionId, ResultCallback<String> callback) {
        enqueue(api.invoice(transactionId), body -> {
            if (body == null) {
                return "";
            }
            try {
                return body.string();
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
        }, callback);
    }
}
