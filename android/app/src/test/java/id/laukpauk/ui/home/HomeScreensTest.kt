package id.laukpauk.ui.home

import id.laukpauk.ScreenTest
import id.laukpauk.ui.nav.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScreensTest : ScreenTest() {

    private fun product(name: String, price: Int = 5000) =
        """{"id":"$name","name":"$name","description":"Segar","lowest_selling_price":$price,"ready_stock":true}"""

    private fun page(vararg rows: String) = """{"data":{"next":null,"rows":[${rows.joinToString(",")}]}}"""

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun answerHome() {
        backend.answer("GET buyer/banners", """{"data":[{"id":"b","name":"Selamat datang","description":"Belanja hemat"},{"id":"h","name":"Hidden","visible":false}]}""")
        backend.answer("GET buyer/product_categories?limit=100", """{"data":{"links":{"next":""},"rows":[{"id":"k1","name":"Sayur"},{"id":"k2","name":"Buah"}]}}""")
        backend.answer("GET buyer/products?limit=10", page(product("Bayam"), product("Kangkung", price = 0)))
        backend.answer(
            "GET buyer/contents?screen=0&limit=8",
            """{"data":[{"id":"c1","title":"Terlaris","content_type":0,"items":[{"product":${product("Tahu")}}]},
                {"id":"c2","title":"Info","content_type":1,"link":"recipes","items":[{"id":"b1","photo_url":"https://cdn/b.webp","link_id":"r9","caption":"Resep baru"}]},
                {"id":"c3","title":"Kosong","content_type":0,"items":[]}]}""",
        )
    }

    @Test
    fun `a guest's home`() {
        answerHome()
        open(Screen.Home)
        assertTexts(
            "Selamat datang", "Belanja hemat", "Dompet", "Voucher", "Poin", "Kode", "Referal", "Sayur", "Buah", "Produk",
            "Lihat semua", "Bayam", "Mulai Rp. 5.000", "Kangkung", "Tidak ada daftar harga", "Terlaris", "Lihat Semua", "Tahu", "Info",
            "Resep baru", "Kosong",
        )
        assertNoTexts("Beli", "Segar", "Hidden", "Beli lagi", "Untuk Anda", "Terakhir dilihat", "Mengambil data ...")
        tap("Resep baru")
        assertEquals("RecipeDetail", screen)
        assertEquals("r9", argument("id"))
        back()
        assertEquals("Home", screen)
        assertTexts("Bayam")
        tap("Bayam")
        assertEquals("Bayam", argument("id"))
    }

    @Test
    fun `a buyer's wallet and histories`() {
        signIn()
        answerHome()
        backend.answer("GET buyer/users/me", """{"data":{"wallet":25000,"points":1500}}""")
        backend.answer("GET buyer/cart", """{"data":{"total":60000}}""")
        backend.answer("GET buyer/vouchers?purchase=60000", """{"data":[{"id":"v1"},{"id":"v2"}]}""")
        backend.answer("GET buyer/products/buy_again?limit=10", page(product("Telur")))
        backend.answer("GET buyer/products/for_you?limit=10", page(product("Daging")))
        backend.answer("GET buyer/products/recently_viewed?limit=10", page(product("Udang")))
        open(Screen.Home)
        assertTexts("Rp. 25.000", "Rp. 1.500", "Beli lagi", "Telur", "Untuk Anda", "Daging", "Terakhir dilihat", "Udang", "Hapus")
        assertTrue(texts().toString(), texts().any { it.endsWith(" Voucher") })

        backend.answer("DELETE buyer/products/recently_viewed", "{}")
        backend.answer("GET buyer/products/recently_viewed?limit=10", page())
        tap("Hapus")
        assertNoTexts("Terakhir dilihat", "Udang")
        tap("Dompet")
        assertEquals("WalletHistory", screen)
    }

    @Test
    fun `a category opens its products, which can be searched`() {
        answerHome()
        backend.answer("GET buyer/products?limit=100&product_category_id=k1", page(product("Bayam"), product("Sawi")))
        backend.answer("GET buyer/products?limit=100&product_category_id=k2", page())
        open(Screen.Home)
        tap("Buah")
        assertEquals("Home", screen)
        assertTexts("Kategori Produk Tidak Ada")
        tap("Sayur")
        assertEquals("ProductList", screen)
        assertTexts("Cari di Sayur", "Sayur", "Bayam", "Sawi", "Mulai Rp. 5.000")
        assertNoTexts("Beli")
        // searches the category's own products: "Kangkung" is another category's, and nothing is asked of the backend
        val requests = backend.lines.size
        type("kangkung")
        imeAction()
        assertTexts("Tidak ada produk. Yuk mak, cari - cari lagi produk lainnya dan dapatkan produk yang mamak cari!")
        type("SAW")
        imeAction()
        assertTexts("SAW", "Sawi")
        assertNoTexts("Bayam")
        assertEquals(requests, backend.lines.size)
        rotate()
        assertNoTexts("Bayam")
        type("x")
        imeAction()
        assertTexts("Tidak ada produk. Yuk mak, cari - cari lagi produk lainnya dan dapatkan produk yang mamak cari!")
    }

    @Test
    fun `a category's products in another order`() {
        fun url(sort: String) = "GET buyer/products?limit=100&product_category_id=k1$sort"
        answerHome()
        backend.answer(url(""), page(product("Bayam"), product("Sawi"), product("Selada")))
        backend.answer(url("&sort_by=lowest_selling_price%3Aasc"), page(product("Selada"), product("Sawi"), product("Bayam")))
        open(Screen.Home)
        tap("Sayur")
        assertTexts("Rekomendasi", "Terlaris", "Termurah", "Terbaru")
        type("s")
        imeAction()
        fun shown() = texts().filter { it in listOf("Bayam", "Sawi", "Selada") }
        assertEquals(listOf("Sawi", "Selada"), shown())
        tap("Termurah")
        assertEquals("the search stays", listOf("Selada", "Sawi"), shown())
        rotate()
        assertEquals(listOf("Selada", "Sawi"), shown())

        backend.offline(url("&sort_by=id%3Adesc"))
        tap("Terbaru")
        assertTexts("Gagal mengurutkan produk. Silahkan coba lagi!")
        assertEquals(listOf("Selada", "Sawi"), shown())
        val requests = backend.lines.size
        tap("Rekomendasi")
        assertEquals(listOf("Sawi", "Selada"), shown())
        assertEquals(requests, backend.lines.size)
    }

    @Test
    fun `a section's products`() {
        answerHome()
        backend.answer("GET buyer/contents/c1", """{"data":{"id":"c1","title":"Terlaris","content_type":0,"items":[{"product":${product("Tempe")}}]}}""")
        open(Screen.Home)
        tap("Lihat Semua")
        assertEquals("ProductList", screen)
        assertTexts("TERLARIS", "Tempe")
        assertNoTexts("Termurah")
        tap("Tempe")
        assertEquals("Tempe", argument("id"))
    }

    @Test
    fun `all products, and nothing loaded`() {
        open(Screen.Home)
        assertTexts("Yahh! Belum ada produk untuk mu mak. Maaf ya mak...")
        tap("Lihat semua")
        assertEquals("AllProducts", screen)
    }

    @Test
    fun `all categories with a filter`() {
        backend.answer("GET buyer/product_categories?limit=100", """{"data":{"links":{"next":""},"rows":[{"id":"k1","name":"Sayur"},{"id":"k2","name":"Buah"}]}}""")
        backend.answer("GET buyer/products?limit=100&product_category_id=k2", page(product("Apel")))
        open(Screen.Categories)
        assertTexts("Semua Kategori Produk", "Sayur", "Buah")
        type("zzz")
        imeAction()
        assertTexts("Kategori Produk Tidak Ada")
        type("BU")
        imeAction()
        assertTexts("bu", "Buah")
        assertNoTexts("Sayur")
        tap("Buah")
        assertEquals("ProductList", screen)
        assertTexts("Apel")
    }

    @Test
    fun `the gifts valid now show once per launch`() {
        signIn()
        backend.answer("GET buyer/gifts", """{"data":[{"id":"g","name":"Tas belanja","minimum_purchase":100000},{"id":"h","name":"Payung"}]}""")
        container.giftRepository.wasAlerted = false
        open(Screen.Home)
        assertNoTexts("Tas belanja")
        repeat(4) { idle() }
        assertTexts("2 hadiah untukmu", "Tas belanja", "Belanja minimal Rp. 100.000")
        tap("Tutup")
        assertNoTexts("Tas belanja")
        open(Screen.Home)
        repeat(5) { idle() }
        assertNoTexts("Tas belanja")
    }
}
