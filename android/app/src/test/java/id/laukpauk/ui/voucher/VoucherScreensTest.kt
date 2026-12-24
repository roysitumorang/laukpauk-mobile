package id.laukpauk.ui.voucher

import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoucherScreensTest : ScreenTest() {

    private val voucher = """{"id":"v1","name":"Ongkir Hemat","code":"hemat","voucher_type":0,"discount":10000,
        "minimum_purchase":50000,"quota_per_buyer":2,"description":"Syarat berlaku",
        "effective_start_date":"2026-12-01T00:00:00+07:00","effective_end_date":"2026-12-31T00:00:00+07:00",
        "effective_start_time":"0001-01-01T08:00:00+07:00","effective_end_time":"0001-01-01T17:00:00+07:00",
        "excluded_products_count":3,
        "excluded_products":[{"product_name":" Telur "},null,{"product_name":" "},{"product_name":"Beras"}]}"""

    @Test
    fun `the list shows the vouchers and opens one`() {
        signIn()
        backend.answer("GET buyer/vouchers", """{"data":[$voucher,{"id":"v2","minimum_purchase":1000}]}""")
        backend.answer("GET buyer/vouchers/v1", """{"data":$voucher}""")
        open(R.id.voucherFragment)
        val texts = texts()
        assertEquals(1, texts.count { it == "Voucher Saya" })
        assertTrue(texts.toString(), "Berlaku hingga 31 Desember 2026" in texts)
        assertTrue(texts.toString(), "Min. Belanja Rp. 50.000 · Tidak berlaku untuk 3 produk" in texts)
        assertTrue(texts.toString(), "Min. Belanja Rp. 1.000" in texts)
        assertFalse("Anda tidak memiliki voucher aktif apapun" in texts)
    }

    @Test
    fun `no vouchers`() {
        signIn()
        backend.answer("GET buyer/vouchers", """{"data":null}""")
        open(R.id.voucherFragment, "appBarTitle" to "Pilih Voucher")
        assertTrue(texts().containsAll(listOf("Pilih Voucher", "Anda tidak memiliki voucher aktif apapun")))
    }

    @Test
    fun `a voucher's detail, and choosing it for checkout and back`() {
        signIn()
        backend.answer("GET buyer/vouchers/v1", """{"data":$voucher}""")
        open(R.id.detailVoucherFragment, "voucherId" to "v1")
        val expected = listOf(
            "Detail Voucher", "Ongkir Hemat", "ONGKIR", "Voucher untuk mengurangi ongkos kirim", "Rp. 10.000",
            "Kode Voucher", "HEMAT", "Minimum Belanja", "Rp. 50.000", "Maksimum Penggunaan", "2 Kali Penggunaan",
            "Masa Berlaku", "1 Desember 2026 s/d 31 Desember 2026, pukul 08:00 - 17:00 WIB",
            "Tidak Berlaku untuk Produk", "• Telur\n• Beras", "Deskripsi Voucher", "Syarat berlaku", "Gunakan Voucher",
        )
        assertEquals(expected, texts().filter { it in expected })

        tap("Gunakan Voucher")
        assertEquals("v1", container.voucherRepository.usedVoucherId())
        assertTrue("Voucher Ongkir Hemat digunakan!" in texts())
        rotate()
        tap("Batal Gunakan Voucher")
        assertNull(container.voucherRepository.usedVoucherId())
        assertTrue(texts().toString(), "Penggunaan voucher Ongkir Hemat dibatalkan!" in texts())
        assertTrue("Gunakan Voucher" in texts())
    }

    @Test
    fun `a voucher that isn't there`() {
        signIn()
        backend.answer("GET buyer/vouchers/v1", "{}", 404)
        open(R.id.detailVoucherFragment, "voucherId" to "v1")
        assertTrue("Detail Voucher Tidak Ditemukan" in texts())
        assertFalse("Gunakan Voucher" in texts())
    }
}
