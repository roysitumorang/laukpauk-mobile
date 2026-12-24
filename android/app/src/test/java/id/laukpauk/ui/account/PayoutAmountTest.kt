package id.laukpauk.ui.account

import org.junit.Assert.assertEquals
import org.junit.Test

class PayoutAmountTest {

    @Test
    fun `reads the digits only`() {
        assertEquals(50000, WalletHistoryViewModel.parseAmount("50.000"))
        assertEquals(75000, WalletHistoryViewModel.parseAmount("Rp 75000"))
        assertEquals(0, WalletHistoryViewModel.parseAmount(""))
        assertEquals(0, WalletHistoryViewModel.parseAmount("99999999999999999999"))
    }
}
