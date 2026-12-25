package id.laukpauk.data.repository

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionResponses
import id.laukpauk.data.remote.TransactionApi
import kotlinx.coroutines.flow.filterNotNull

/** The buyer's transactions: `GET buyer/transactions` (list, detail) and receiving one. */
class TransactionRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: TransactionApi = api(TransactionApi::class.java)

    /**
     * `GET buyer/transactions`: the first page. [status] 0..8 or null (all); [start] / [end] the creation dates
     * (RFC 3339) or null; [query] a part of the invoice number, "" for all.
     */
    suspend fun getBuyerTransactions(
        status: Int?,
        start: String?,
        end: String?,
        query: String = "",
    ): Resource<Paged<BuyerTransaction>> =
        load({ api.buyerTransactions(PAGE_LIMIT, status, start, end, query.ifEmpty { null }) }) { page(it) }

    /** The page at [next] (`data.links.next` of the previous page). */
    suspend fun getBuyerTransactionsPage(next: String): Resource<Paged<BuyerTransaction>> =
        load({ api.buyerTransactionsPage(next) }) { page(it) }

    /** `GET buyer/transactions/:id`: the transaction with its items; ERROR 404 when it is not there. */
    suspend fun getBuyerTransaction(transactionId: String): Resource<BuyerTransaction> =
        load({ api.buyerTransaction(transactionId) }) { it?.data }

    /**
     * `PUT buyer/transactions/:id/receive`: confirms a shipped transaction arrived, with the complaint (trimmed;
     * empty for a plain receipt). SUCCESS(true) when the server saved it.
     */
    suspend fun orderReceived(transactionId: String, complaint: String?): Resource<Boolean> {
        val body = body("complaint", complaint.orEmpty().trim())
        return send({ api.receive(transactionId, body) }) { it?.data != null }
    }

    /**
     * Development builds: asks the backend to pay the unpaid order as if the buyer paid (a test-mode payment gateway
     * only). SUCCESS(true) once asked; the order turns paid a little later. ERROR 422 with the backend's reason.
     */
    suspend fun simulatePayment(transactionId: String): Resource<Boolean> =
        send({ api.simulatePayment(transactionId) }) { true }

    /** The invoice page (HTML) of one of the buyer's transactions. */
    suspend fun invoice(transactionId: String): Resource<String> =
        load({ api.invoice(transactionId) }) { it?.string().orEmpty() }

    companion object {
        /** Rows per page of `GET buyer/transactions`. */
        const val PAGE_LIMIT = 25

        /** Rows and next-page URL of a `GET buyer/transactions` page. */
        fun page(body: BuyerTransactionResponses.Page?): Paged<BuyerTransaction> =
            Paged(body?.data?.rows.orEmpty().filterNotNull(), body?.data?.links?.next)
    }
}
