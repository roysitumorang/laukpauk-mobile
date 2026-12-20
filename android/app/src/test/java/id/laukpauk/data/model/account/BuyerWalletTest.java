package id.laukpauk.data.model.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.List;

import id.laukpauk.data.remote.ApiClient;

/** {@code GET buyer/wallets} → the wallet history rows. */
public class BuyerWalletTest {

    @Test
    public void readsAPageOfWalletRows() throws Exception {
        BuyerWallet.Page page = ApiClient.createMoshi().adapter(BuyerWallet.Envelope.class).fromJson(
                "{\"status_code\":200,\"data\":{\"links\":{\"next\":\"https://sadia.id/v1/buyer/wallets?page=2\"},"
                        + "\"rows\":[{\"id\":\"w2\",\"user_id\":\"u1\",\"wallet_transfer_type\":1,\"transaction_id\":\"t1\","
                        + "\"transaction_reference_number\":\"LP1\",\"amount\":50000,"
                        + "\"description\":\"Pengembalian dana transaksi LP1 yang dibatalkan\","
                        + "\"created_at\":\"2026-12-10T09:00:00.123+07:00\"},"
                        + "{\"id\":\"w1\",\"wallet_transfer_type\":0,\"transaction_id\":null,\"amount\":-10000,"
                        + "\"description\":\"Potongan dompet transaksi LP0\",\"created_at\":\"2026-12-09T10:00:00+07:00\"}]}}")
                .data;
        List<BuyerWallet> rows = page.rows;
        assertEquals(2, rows.size());
        assertEquals(BuyerWallet.TYPE_CANCELLATION_REFUND, rows.get(0).walletTransferType);
        assertEquals(50000, rows.get(0).amount);
        assertEquals("LP1", rows.get(0).transactionReferenceNumber);
        assertEquals(BuyerWallet.TYPE_PAYMENT, rows.get(1).walletTransferType);
        assertEquals(-10000, rows.get(1).amount);
        assertNull(rows.get(1).transactionReferenceNumber);
        assertEquals("https://sadia.id/v1/buyer/wallets?page=2", page.links.next);
    }
}
