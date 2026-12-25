package id.laukpauk.ui.product

import id.laukpauk.ScreenTest
import id.laukpauk.ui.nav.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductScreensTest : ScreenTest() {

    private val list = "GET buyer/products?limit=10"

    private fun product(name: String, price: Int = 5000, stock: Boolean = true, orders: Int = 0) =
        """{"id":"$name","name":"$name","description":"Segar $name","lowest_selling_price":$price,"ready_stock":$stock,"orders_30_days":$orders}"""

    private fun page(vararg rows: String) = """{"data":{"next":null,"rows":[${rows.joinToString(",")}]}}"""

    private val detail = """{"data":{"id":"p1","name":"Ayam Kampung","category_name":"Unggas","description":" ","ready_stock":true,
        "variants":[{"id":"v1","stock_unit":"kg","selling_price":50000},
            {"id":"v2","stock_unit":"ekor","selling_price":40000,"sale_price":36000,"discount_amount":4000,"discount_rate":10,
             "discount_type":1,"discount_minimum_quantity":3,"description":" Berat 1 kg "}],
        "other_products":[{"id":"p2","name":"Bebek"}],"bought_together":[{"id":"p3","name":"Kunyit"}]}}"""

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    @Test
    fun `the grid, its order and a search`() {
        backend.answer(list, page(product("Ayam", orders = 1200), product("Bebek", price = 0), product("Cabe", stock = false)))
        backend.answer("$list&sort_by=lowest_selling_price%3Aasc", page(product("Daun")))
        backend.answer("$list&q=egg&sort_by=lowest_selling_price%3Aasc", page(product("Egg")))
        open(Screen.AllProducts)
        assertTexts(
            "Semua Produk", "Rekomendasi", "Terlaris", "Termurah", "Terbaru", "Ayam", "Mulai", "Rp. 5.000",
            "1.200 pesanan dalam 30 hari", "Tidak ada daftar harga", "Stok tidak tersedia",
        )
        assertFalse("Segar Ayam" in texts() || "Beli" in texts()) // both are on the product's own screen
        tap("Termurah")
        assertTexts("Daun")
        assertFalse("Ayam" in texts())
        type("egg")
        imeAction()
        assertTexts("Egg")
        rotate()
        assertTexts("Egg")
        tap("Egg")
        assertEquals("ProductDetail", screen)
        assertEquals("Egg", argument("id"))
    }

    @Test
    fun `nothing in the grid, or nothing found`() {
        backend.answer(list, page())
        backend.answer("$list&q=x", page())
        open(Screen.AllProducts)
        assertTexts("Maaf Mak...Belum ada produk")
        type("x")
        imeAction()
        assertTexts("Maaf Mak...Produk yang dicari belum ada")
    }

    @Test
    fun `the detail, its units and other products`() {
        backend.answer("GET buyer/products/p1", detail)
        open(Screen.ProductDetail("p1"))
        assertTexts(
            "AYAM KAMPUNG", "UNGGAS", "Rp. 50.000", "Pilihan Satuan", "kg · Rp. 50.000", "ekor · Rp. 36.000",
            "Deskripsi Produk", "Deskripsi tidak ada", "Produk Serupa", "Bebek", "Sering dibeli bersamaan", "Kunyit", "Beli", "Yuhuuu…",
        )
        assertFalse("Berat 1 kg" in texts())
        tap("ekor · Rp. 36.000")
        assertTexts("Rp. 36.000", "Rp. 40.000", "Diskon 10 % untuk pembelian min. 3", "Berat 1 kg")
        assertEquals(1, backend.lines.count { it == "GET buyer/products/p1" })
        tap("Bebek")
        assertEquals("p2", argument("id"))
        assertTexts("Detail Produk Tidak Ditemukan")
        back()
        assertEquals("Home", screen)
    }

    @Test
    fun `a product out of stock without units can't be bought`() {
        backend.answer("GET buyer/products/p1", """{"data":{"id":"p1","name":"Ayam","ready_stock":false}}""")
        open(Screen.ProductDetail("p1"))
        assertTexts(
            "Stok tidak tersedia", "KATEGORI PRODUK TIDAK DIKETAHUI", "Mohon maaf, produk ini tidak memiliki daftar harga",
            "Maaf mak, tidak ada produk serupa…",
        )
        assertFalse("Beli" in texts())
        assertFalse("Sering dibeli bersamaan" in texts())
    }

    @Test
    fun `Beli puts the chosen unit in the cart`() {
        signIn()
        backend.answer("GET buyer/products/p1", detail)
        backend.answer("GET buyer/cart", """{"data":{"items":[]}}""")
        backend.answer("POST buyer/cart", """{"data":{"items":[]}}""")
        open(Screen.ProductDetail("p1"))
        tap("ekor · Rp. 36.000")
        tap("Beli")
        assertTexts("Berhasil ditambahkan ke dalam keranjang !")
        assertTrue("v2" in backend.requests.last { it.line == "POST buyer/cart" }.body.toString())
        backend.answer("POST buyer/cart", """{"message":"Stok habis"}""", 400)
        tap("Beli")
        assertTrue(texts().toString(), texts().any { it.startsWith("Item gagal ditambahkan ke dalam keranjang!") && it.endsWith("Stok habis") })
    }

    @Test
    fun `a guest signs in first, then the unit goes to the cart`() {
        backend.answer("GET buyer/products/p1", detail)
        backend.answer("GET buyer/cart", """{"data":{"items":[]}}""")
        backend.answer("POST buyer/cart", """{"data":{"items":[]}}""")
        open(Screen.ProductDetail("p1"))
        tap("Beli")
        assertEquals("Login", screen)
        assertFalse("POST buyer/cart" in backend.lines)
        signIn()
        activity.navController.previousBackStackEntry!!.savedStateHandle["login_successful"] = true
        back()
        assertEquals("ProductDetail", screen)
        assertTrue("v1" in backend.requests.last { it.line == "POST buyer/cart" }.body.toString())
    }

    private fun openSheet(product: String) {
        backend.answer("GET buyer/promotions/p", """{"data":{"id":"p","promotion_type":1,"items":[{"id":"i","product_id":"p1","product_name":"Ayam"}]}}""")
        backend.answer("GET buyer/products/p1", product)
        open(Screen.PromotionItem("p"))
        tap("Beli")
    }

    @Test
    fun `the unit sheet adds a unit and a quantity`() {
        signIn()
        backend.answer("GET buyer/cart", """{"data":{"items":[]}}""")
        backend.answer("POST buyer/cart", """{"data":{"items":[]}}""")
        openSheet(detail)
        assertTexts("Pilihan Satuan", "Ayam Kampung", "Unggas", "kg", "ekor", "Diskon 10 % untuk pembelian min. 3")
        assertTrue(texts().toString(), texts().any { it.contains("Rp. 36.000") })
        assertFalse("Beli" in texts())
        tap("1", index = 1)
        tap("4")
        tap("Beli")
        assertTexts("Berhasil ditambahkan ke dalam keranjang !")
        val sent = backend.requests.last { it.line == "POST buyer/cart" }.body.toString()
        assertTrue(sent, "v2" in sent && "4" in sent)
    }

    @Test
    fun `the unit sheet of a product without units`() {
        openSheet("""{"data":{"id":"p1","name":"Ayam","ready_stock":true}}""")
        assertTexts("Mohon maaf, produk ini tidak memiliki daftar harga")
        back()
    }

    @Test
    fun `the unit sheet sends a guest to Login`() {
        openSheet(detail)
        tap("kg")
        tap("Beli")
        assertEquals("Login", screen)
    }
}
