package id.laukpauk.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.data.remote.ApiClient;
import id.laukpauk.ui.startup.MainRouter;

/** GET buyer/notifications rows, the read-all answer, and the profile's unread_notifications (the badge). */
public class BuyerNotificationsTest {

    @Test
    public void readsAPageOfNotifications() throws Exception {
        BuyerNotification.Envelope e = ApiClient.createMoshi().adapter(BuyerNotification.Envelope.class).fromJson(
                "{\"data\":{\"links\":{\"next\":\"\"},\"info\":{\"total\":2},\"rows\":["
                        + "{\"id\":\"n1\",\"notification_type\":\"transaction\",\"subject\":\"Pesanan dikirim\","
                        + "\"body\":\"Pesanan LP1 sedang dikirim.\",\"photo\":null,\"photo_url\":null,"
                        + "\"params\":{\"id\":\"t1\",\"event\":\"shipped\",\"link\":\"/transactions/t1\"},"
                        + "\"created_at\":\"2026-12-10T10:00:00+07:00\",\"read_at\":null},"
                        + "{\"id\":\"n2\",\"notification_type\":\"other\",\"subject\":\"Promo\",\"body\":\"Diskon\","
                        + "\"photo\":\"p.jpg\",\"photo_url\":\"https://api.laukpauk.id/photos/p.jpg\",\"params\":null,"
                        + "\"created_at\":\"2026-12-09T10:00:00+07:00\",\"read_at\":\"2026-12-09T11:00:00+07:00\"}]}}");
        BuyerNotification order = e.data.rows.get(0);
        BuyerNotification message = e.data.rows.get(1);
        assertFalse(order.isRead());
        assertEquals("t1", MainRouter.INSTANCE.transactionIdOf(order.link()));
        assertTrue(message.isRead());
        assertNull(message.link());
        assertEquals("https://api.laukpauk.id/photos/p.jpg", message.photo);
        assertEquals("", e.data.links.next);
    }

    @Test
    public void readsTheReadAllAnswerAndTheBadge() throws Exception {
        BuyerNotification.ReadAll r = ApiClient.createMoshi().adapter(BuyerNotification.ReadAll.class)
                .fromJson("{\"message\":\"notifications marked as read successfully\",\"data\":{\"read\":4}}");
        assertEquals(4, r.data.read);
        UserDetail me = ApiClient.createMoshi().adapter(UserDetail.class)
                .fromJson("{\"id\":\"u1\",\"name\":\"Tamu\",\"unread_notifications\":5}");
        assertEquals(5, me.unreadNotifications);
    }
}
