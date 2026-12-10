package id.laukpauk.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** The bell badge from a push's data: every backend push carries unread_notifications; "badge" pushes show nothing. */
public class PushBadgeTest {

    private static Map<String, String> data(String... keysAndValues) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            m.put(keysAndValues[i], keysAndValues[i + 1]);
        }
        return m;
    }

    @Test
    public void readsTheBadgeOfAPush() {
        Map<String, String> order = data("id", "t1", "event", "shipped", "link", "/transactions/t1",
                "unread_notifications", "3");
        assertEquals(Integer.valueOf(3), PushNotifications.unreadNotifications(order));
        assertFalse(PushNotifications.isBadgeOnly(order));

        Map<String, String> badge = data("type", "badge", "unread_notifications", "0");
        assertEquals(Integer.valueOf(0), PushNotifications.unreadNotifications(badge));
        assertTrue(PushNotifications.isBadgeOnly(badge));

        assertNull(PushNotifications.unreadNotifications(data("notifikasi", "update")));
        assertNull(PushNotifications.unreadNotifications(data("unread_notifications", "x")));
    }
}
