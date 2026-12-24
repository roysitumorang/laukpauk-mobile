package id.laukpauk.ui.promo

import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromoScreensTest : ScreenTest() {

    private val chicken = """{"id":"i1","promotion_id":"p1","product_id":"a","product_name":"Ayam Kampung","stock_unit":"ekor",
        "product_category_name":"Unggas","selling_price":80000,"promo_price":60000,"max_quantity_per_buyer":2,"description":"Segar"}"""
    private val egg = """{"id":"i2","promotion_id":"p1","product_id":"b","product_name":"Telur","selling_price":30000,
        "promo_price":30000,"max_quantity_per_buyer":1,"bought":true}"""
    private val promotion = """{"id":"p1","promotion_type":1,"name":"Akhir Tahun","description":"Selama persediaan ada",
        "items":[$chicken,$egg]}"""

    @Test
    fun `the grid shows the items, filters them and opens one`() {
        backend.answer("GET buyer/promotions", """{"data":[$promotion]}""")
        backend.answer("GET buyer/promotions/p1", """{"data":$promotion}""")
        open(R.id.promoFragment)
        var texts = texts()
        for (text in listOf(
            "Cari Produk Promo Di Sini", "Hemat 25.0 %", "Maks. 2 per pembeli", "Ayam Kampung · ekor", "Segar", "Rp. 60.000",
            "Rp. 80.000", "Sudah dibeli", "Telur",
        )) {
            assertTrue("$text in $texts", text in texts)
        }
        assertEquals(1, texts.count { it.startsWith("Hemat") })
        assertEquals(2, texts.count { it == "Beli" })

        type("TEL")
        imeAction()
        texts = texts()
        assertTrue("Telur" in texts)
        assertFalse("Ayam Kampung · ekor" in texts)
        rotate()
        assertFalse("Ayam Kampung · ekor" in texts())
        assertTrue("TEL" in texts())

        tap("Telur")
        assertEquals("detailPromoItemFragment", screen)
        assertTrue("TELUR" in texts())
        assertEquals(1, backend.lines.count { it == "GET buyer/promotions" })
    }

    @Test
    fun `Beli asks for the product's units`() {
        backend.answer("GET buyer/promotions", """{"data":[$promotion]}""")
        open(R.id.promoFragment)
        tap("Beli")
        assertTrue(backend.lines.toString(), "GET buyer/products/a" in backend.lines)
        assertEquals("promoFragment", screen)
    }

    @Test
    fun `the detail of the first item when none is asked for`() {
        backend.answer("GET buyer/promotions/p1", """{"data":$promotion}""")
        open(R.id.detailPromoItemFragment, "promotionId" to "p1")
        val expected = listOf(
            "AYAM KAMPUNG", "UNGGAS", "Beli", "Akhir Tahun", "Rp. 60.000", "Khusus ekor · Maks. 2 per pembeli",
            "Keterangan Promo", "Selama persediaan ada", "Yuhuuu…", "Akan kami hubungi jika ada selisih timbangan ya…",
            "Deskripsi Produk", "Tidak ada deskripsi produk", "Catatan Promo Produk", "Segar",
        )
        assertEquals(expected, texts().filter { it in expected })
        tap("Beli")
        assertTrue("GET buyer/products/a" in backend.lines)
    }

    @Test
    fun `the detail of the item asked for`() {
        backend.answer("GET buyer/promotions/p1", """{"data":$promotion}""")
        open(R.id.detailPromoItemFragment, "promotionId" to "p1", "idPromotionItem" to "i2")
        assertTrue("TELUR" in texts())
        assertTrue("Khusus  · Sudah dibeli" in texts())
    }

    @Test
    fun `a promotion that has ended`() {
        backend.answer("GET buyer/promotions/p1", """{"data":null}""")
        open(R.id.detailPromoItemFragment, "promotionId" to "p1")
        assertTrue("Detail Produk Tidak Ditemukan" in texts())
        assertFalse("Beli" in texts())
    }
}
