package id.laukpauk.data.repository

import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.remote.parseJson
import id.laukpauk.ui.startup.MainRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** GET buyer/notifications rows, the read-all answer, and the profile's unread_notifications (the badge). */
class BuyerNotificationsTest {

    @Test
    fun readsAPageOfNotifications() {
        val e = parseJson<BuyerNotification.Envelope>(
            """{"data":{"links":{"next":""},"info":{"total":2},"rows":[
                {"id":"n1","notification_type":"transaction","subject":"Pesanan dikirim",
                "body":"Pesanan LP1 sedang dikirim.","photo":null,"photo_url":null,
                "params":{"id":"t1","event":"shipped","link":"/transactions/t1"},
                "created_at":"2026-12-10T10:00:00+07:00","read_at":null},
                {"id":"n2","notification_type":"other","subject":"Promo","body":"Diskon",
                "photo":"p.jpg","photo_url":"https://api.laukpauk.id/photos/p.jpg","params":null,
                "created_at":"2026-12-09T10:00:00+07:00","read_at":"2026-12-09T11:00:00+07:00"}]}}""",
        )
        val order = e.data!!.rows!![0]!!
        val message = e.data!!.rows!![1]!!
        assertFalse(order.isRead)
        assertEquals("t1", MainRouter.transactionIdOf(order.link()))
        assertTrue(message.isRead)
        assertNull(message.link())
        assertEquals("https://api.laukpauk.id/photos/p.jpg", message.photo)
        assertEquals("", e.data!!.links!!.next)
    }

    @Test
    fun readsTheReadAllAnswerAndTheBadge() {
        val r = parseJson<BuyerNotification.ReadAll>(
            """{"message":"notifications marked as read successfully","data":{"read":4}}""",
        )
        assertEquals(4, r.data!!.read)
        val me = parseJson<UserDetail>("""{"id":"u1","name":"Tamu","unread_notifications":5}""")
        assertEquals(5, me.unreadNotifications)
    }
}
