package id.laukpauk.ui.search

import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchScreenTest : ScreenTest() {

    private fun products(vararg names: String, next: String = "") = names.joinToString(
        ",", """{"data":{"next":${if (next.isEmpty()) "null" else "\"$next\""},"rows":[""", "]}}",
    ) { """{"id":"$it","name":"$it","product_category_name":"Lauk","lowest_selling_price":5000}""" }

    private val search = "GET buyer/products?limit=10&q="

    @Test
    fun `browsing shows the first products and the screen's sections`() {
        backend.answer("GET buyer/products?limit=10", products("Ayam", "Bebek"))
        backend.answer(
            "GET buyer/contents?screen=1&limit=100",
            """{"data":[
                {"id":"c1","title":"Terlaris","content_type":0,"items":[{"product":{"id":"x","name":"Tahu"}}]},
                {"id":"c2","title":"Info","content_type":1,"link":"promotions","items":[
                  {"id":"b1","photo_url":"https://cdn/b.webp","link_id":"p9","caption":"Diskon akhir tahun untuk semua pembeli"}]}]}""",
        )
        open(R.id.searchFragment)
        val texts = texts()
        for (text in listOf("Produk", "Lihat semua", "Ayam", "Bebek", "Terlaris", "Tahu", "Info", "Diskon akhir tahun untuk semua.. read more")) {
            assertTrue("$text in $texts", text in texts)
        }
        tap("Tahu")
        assertEquals("productDetailFragment", screen)
        assertEquals("x", argument("productId"))
        back()
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `a banner opens what its section links to`() {
        backend.answer(
            "GET buyer/contents?screen=1&limit=100",
            """{"data":[{"id":"c2","title":"Info","content_type":1,"link":"promotions","items":[
                  {"id":"b1","photo_url":"https://cdn/b.webp","link_id":"p9","caption":"Diskon"}]}]}""",
        )
        open(R.id.searchFragment)
        tap("Diskon")
        assertEquals("detailPromoItemFragment", screen)
        assertEquals("p9", argument("promotionId"))
    }

    @Test
    fun `typing shows matching products, or that there are none`() {
        backend.answer(search + "tahu", products("Tahu Putih", "Tahu Sutra"))
        backend.answer(search + "zzz", products())
        open(R.id.searchFragment)
        type("tahu")
        assertTrue(texts().toString(), texts().containsAll(listOf("Tahu Putih", "Tahu Sutra", "PRODUK", "Hapus pencarian")))
        type("zzz")
        assertTrue("Produk \"zzz\" tidak ditemukan. Coba cari lagi ya .." in texts())
        type(" ")
        assertTrue(texts().toString(), texts().any { it.startsWith("Yuk, cari produk yang ingin kamu beli disini ..") })
        type("tahu")
        rotate()
        assertTrue("Tahu Putih" in texts())
        tap("Tahu Putih")
        assertEquals("productDetailFragment", screen)
        assertEquals("Tahu Putih", argument("productId"))
        back()
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `clearing the field goes back to browsing`() {
        open(R.id.searchFragment)
        type("tahu")
        tap("Hapus pencarian")
        assertFalse("tahu" in texts())
        assertTrue(texts().toString(), "Produk" in texts())
    }

    @Test
    fun `a guest's searches are kept on the phone`() {
        open(R.id.searchFragment)
        assertFalse("Histori Pencarian" in texts())
        type("tempe")
        imeAction()
        tap("Hapus pencarian")
        assertTrue(texts().toString(), texts().containsAll(listOf("Histori Pencarian", "tempe")))
        tap("tempe")
        assertTrue(search + "tempe" in backend.lines)
        tap("Hapus pencarian")
        tap("Hapus pencarian ini")
        assertFalse("Histori Pencarian" in texts())
    }

    @Test
    fun `a buyer's searches are on the server`() {
        signIn()
        val rows = """{"data":{"rows":[{"id":"h1","keyword":"ikan","last_searched_at":"kemarin"}]}}"""
        backend.answer("GET buyer/search_histories", rows)
        open(R.id.searchFragment)
        assertTrue(texts().containsAll(listOf("ikan", "kemarin")))
        backend.answer("GET buyer/search_histories", """{"data":{"rows":[]}}""")
        backend.answer("DELETE buyer/search_histories", "{}")
        tap("Hapus")
        assertFalse("ikan" in texts())
    }
}
