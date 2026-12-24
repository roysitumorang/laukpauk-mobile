package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionResponses
import id.laukpauk.data.remote.TransactionApi
import java.io.IOException

/** The buyer's transactions: `GET buyer/transactions` (list, detail) and receiving one. */
class TransactionRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: TransactionApi = api(TransactionApi::class.java)

    /**
     * `GET buyer/transactions`: the first page. [status] 0..8 or null (all); [start] / [end] the creation dates
     * (RFC 3339) or null.
     */
    fun getBuyerTransactions(
        status: Int?,
        start: String?,
        end: String?,
        callback: ResultCallback<Paged<BuyerTransaction>>,
    ) {
        enqueue(api.buyerTransactions(PAGE_LIMIT, status, start, end), { page(it) }, callback)
    }

    /** The page at [next] (`data.links.next` of the previous page). */
    fun getBuyerTransactionsPage(next: String, callback: ResultCallback<Paged<BuyerTransaction>>) {
        enqueue(api.buyerTransactionsPage(next), { page(it) }, callback)
    }

    /** `GET buyer/transactions/:id`: the transaction with its items; ERROR 404 when it is not there. */
    fun getBuyerTransaction(transactionId: String): LiveData<Resource<BuyerTransaction>> =
        load(api.buyerTransaction(transactionId)) { it?.data }

    /**
     * `PUT buyer/transactions/:id/receive`: confirms a shipped transaction arrived, with the complaint (trimmed;
     * empty for a plain receipt). SUCCESS(true) when the server saved it.
     */
    fun orderReceived(transactionId: String, complaint: String?, callback: ResultCallback<Boolean>) {
        val body = body("complaint", complaint.orEmpty().trim())
        enqueue(api.receive(transactionId, body), { it?.data != null }, callback)
    }

    /**
     * Development builds: asks the backend to pay the unpaid order as if the buyer paid (a test-mode payment gateway
     * only). SUCCESS(true) once asked; the order turns paid a little later. ERROR 422 with the backend's reason.
     */
    fun simulatePayment(transactionId: String, callback: ResultCallback<Boolean>) {
        enqueue(api.simulatePayment(transactionId), { true }, callback)
    }

    /** The invoice page (HTML) of one of the buyer's transactions. */
    fun invoice(transactionId: String, callback: ResultCallback<String>) {
        enqueue(api.invoice(transactionId), { body ->
            try {
                body?.string().orEmpty()
            } catch (e: IOException) {
                throw IllegalStateException(e.message, e)
            }
        }, callback)
    }

    companion object {
        /** Rows per page of `GET buyer/transactions`. */
        const val PAGE_LIMIT = 25

        /** Rows and next-page URL of a `GET buyer/transactions` page. */
        @JvmStatic
        fun page(body: BuyerTransactionResponses.Page?): Paged<BuyerTransaction> =
            Paged(body?.data?.rows.orEmpty().filterNotNull(), body?.data?.links?.next)
    }
}
