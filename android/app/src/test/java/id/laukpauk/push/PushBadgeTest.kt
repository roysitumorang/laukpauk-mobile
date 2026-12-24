package id.laukpauk.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bell badge from a push's data: every backend push carries unread_notifications; "badge" pushes show nothing. */
class PushBadgeTest {

    @Test
    fun `reads the badge of a push`() {
        val order = mapOf("id" to "t1", "event" to "shipped", "link" to "/transactions/t1", "unread_notifications" to "3")
        assertEquals(3, PushNotifications.unreadNotifications(order))
        assertFalse(PushNotifications.isBadgeOnly(order))

        val badge = mapOf("type" to "badge", "unread_notifications" to "0")
        assertEquals(0, PushNotifications.unreadNotifications(badge))
        assertTrue(PushNotifications.isBadgeOnly(badge))

        assertNull(PushNotifications.unreadNotifications(mapOf("title" to "Info")))
        assertNull(PushNotifications.unreadNotifications(mapOf("unread_notifications" to "x")))
    }
}
