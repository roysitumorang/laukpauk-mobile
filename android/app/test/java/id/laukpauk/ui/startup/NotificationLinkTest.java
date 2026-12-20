package id.laukpauk.ui.startup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** A notification's {@code link} "/transactions/<id>" opens that transaction's detail. */
public class NotificationLinkTest {

    @Test
    public void readsTheTransactionOfALink() {
        assertEquals("01a1f1aa-c6a0-7c2e-9d11-5b0e3f1c2a7d",
                MainRouter.transactionIdOf("/transactions/01a1f1aa-c6a0-7c2e-9d11-5b0e3f1c2a7d"));
        assertNull(MainRouter.transactionIdOf("/transactions/"));
        assertNull(MainRouter.transactionIdOf("/transactions/a/b"));
        assertNull(MainRouter.transactionIdOf("/products/p1"));
        assertNull(MainRouter.transactionIdOf(null));
    }
}
