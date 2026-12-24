package id.laukpauk.ui.startup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A notification's `link` "/transactions/<id>" opens that transaction's detail. */
class NotificationLinkTest {

    @Test
    fun `reads the transaction of a link`() {
        val id = "01a1f1aa-c6a0-7c2e-9d11-5b0e3f1c2a7d"
        assertEquals(id, MainRouter.transactionIdOf("/transactions/$id"))
        assertNull(MainRouter.transactionIdOf("/transactions/"))
        assertNull(MainRouter.transactionIdOf("/transactions/a/b"))
        assertNull(MainRouter.transactionIdOf("/products/p1"))
        assertNull(MainRouter.transactionIdOf(null))
    }
}
