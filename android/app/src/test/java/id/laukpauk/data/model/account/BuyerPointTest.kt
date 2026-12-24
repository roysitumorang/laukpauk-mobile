package id.laukpauk.data.model.account

import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `GET buyer/points` → the points history rows. */
class BuyerPointTest {

    @Test
    fun readsAPageOfPoints() {
        val page = parseJson<BuyerPoint.Envelope>(
            """{"status_code":200,"data":{"links":{"next":""},"info":{"total":2},"rows":[
                {"id":"p2","point_type":2,"amount":-1000,"description":"Potongan poin transaksi LP1",
                "transaction_reference_number":"LP1","created_at":"2026-12-09T10:00:00+07:00"},
                {"id":"p1","point_type":0,"amount":7500,"description":"Poin referal transaksi LP1",
                "transaction_id":null,"created_at":"2026-12-09T10:00:00+07:00"}]}}""",
        ).data!!
        val rows = page.rows!!
        assertEquals(2, rows.size)
        assertEquals(BuyerPoint.TYPE_SPENT, rows!![0]!!.pointType)
        assertEquals(-1000, rows!![0]!!.amount)
        assertEquals("LP1", rows!![0]!!.transactionReferenceNumber)
        assertEquals(BuyerPoint.TYPE_REFERRAL, rows!![1]!!.pointType)
        assertEquals("Poin referal transaksi LP1", rows!![1]!!.description)
        assertNull(rows!![1]!!.transactionReferenceNumber)
        assertEquals("", page.links!!.next)
    }
}
