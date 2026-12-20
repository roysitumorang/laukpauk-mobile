package id.laukpauk.ui.account;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** "Tarik Dana" reads the amount as digits only. */
public class PayoutAmountTest {

    @Test
    public void readsDigitsOnly() {
        assertEquals(50000, WalletHistoryFragment.parseAmount("50.000"));
        assertEquals(75000, WalletHistoryFragment.parseAmount("Rp 75000"));
        assertEquals(0, WalletHistoryFragment.parseAmount(""));
        assertEquals(0, WalletHistoryFragment.parseAmount("99999999999999999999"));
    }
}
