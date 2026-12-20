package id.laukpauk.data.model.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import id.laukpauk.data.remote.ApiClient;

/** {@code POST buyer/payouts} and {@code GET buyer/payouts} → payouts. */
public class BuyerPayoutTest {

    @Test
    public void readsARequestedPayout() throws Exception {
        BuyerPayout p = ApiClient.createMoshi().adapter(BuyerPayout.One.class).fromJson(
                "{\"status_code\":201,\"message\":\"payout requested successfully\",\"data\":{\"id\":\"po1\",\"status\":0,"
                        + "\"amount\":60000,\"bank_name\":\"BCA\",\"bank_account_number\":\"1234567890\","
                        + "\"bank_account_holder\":\"Tamu Referal\",\"note\":null,\"transfer_reference\":null,"
                        + "\"rejection_reason\":null,\"created_at\":\"2026-12-10T09:00:00+07:00\"}}").data;
        assertEquals(BuyerPayout.STATUS_PENDING, p.status);
        assertEquals(60000, p.amount);
        assertEquals("1234567890", p.bankAccountNumber);
        assertNull(p.transferReference);
    }

    @Test
    public void readsTheLatestPayout() throws Exception {
        BuyerPayout.Page page = ApiClient.createMoshi().adapter(BuyerPayout.Envelope.class).fromJson(
                "{\"data\":{\"rows\":[{\"id\":\"po2\",\"status\":2,\"amount\":70000,\"bank_name\":\"BRI\","
                        + "\"bank_account_number\":\"1\",\"bank_account_holder\":\"A\","
                        + "\"rejection_reason\":\"Nama tidak cocok\"}]}}").data;
        assertEquals(BuyerPayout.STATUS_REJECTED, page.rows.get(0).status);
        assertEquals("Nama tidak cocok", page.rows.get(0).rejectionReason);
    }
}
