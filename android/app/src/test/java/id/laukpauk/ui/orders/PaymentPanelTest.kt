package id.laukpauk.ui.orders

import id.laukpauk.data.model.orders.BuyerTransaction
import org.junit.Assert.assertEquals
import org.junit.Test

class PaymentPanelTest {

    private fun instructions(title: String?, vararg steps: String) =
        instructions(
            BuyerTransaction.PaymentInstructions().also {
                it.title = title
                it.steps = steps.toList()
            },
        )

    @Test
    fun `numbers the steps under the title`() {
        assertEquals(
            "Cara bayar QRIS\n1. Buka aplikasi bank\n2. Pindai kode\n3. Konfirmasi",
            instructions("Cara bayar QRIS", "Buka aplikasi bank", "Pindai kode", "Konfirmasi"),
        )
        assertEquals("1. Bayar", instructions("", "Bayar"))
    }

    @Test
    fun `empty without steps`() {
        assertEquals("", instructions(null))
        assertEquals("", instructions("Cara bayar"))
    }
}
