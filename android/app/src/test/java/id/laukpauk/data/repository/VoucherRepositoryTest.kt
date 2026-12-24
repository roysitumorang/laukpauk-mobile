package id.laukpauk.data.repository

import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.data.model.voucher.VoucherResponses
import org.junit.Assert.assertEquals
import org.junit.Test

/** The voucher screens read `GET buyer/vouchers`: the count is the length of `data`. */
class VoucherRepositoryTest {

    @Test
    fun rowsAreNeverNull() {
        assertEquals(0, VoucherRepository.rows(null).size)
        assertEquals(0, VoucherRepository.rows(VoucherResponses.BuyerVouchers()).size)
        val body = VoucherResponses.BuyerVouchers()
        body.data = listOf(voucher("a"), voucher("b"), voucher("c"))
        assertEquals(3, VoucherRepository.rows(body).size)
    }

    private fun voucher(id: String): Voucher {
        val v = Voucher()
        v.id = id
        return v
    }
}
