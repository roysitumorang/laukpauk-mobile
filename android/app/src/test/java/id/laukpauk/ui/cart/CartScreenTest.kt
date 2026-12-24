package id.laukpauk.ui.cart

import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keranjang: the lines, their quantity and note, what is ordered, and the way to checkout. */
class CartScreenTest : ScreenTest() {

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private val spinach = """{"id":"i1","product_variant_id":"v1","quantity":2,"product_id":"p1","product_name":"Bayam",
        "stock_unit":"ikat","selling_price":5000,"product_ready_stock":true}"""
    private val tempe = """{"id":"i2","product_variant_id":"v2","quantity":3,"note":"yang baru","product_id":"p2","product_name":"Tempe",
        "stock_unit":"papan","selling_price":7000,"sale_price":6000,"discount_amount":1000,"product_ready_stock":true}"""
    private val gone = """{"id":"i3","product_variant_id":"v3","quantity":1,"product_id":"p3","product_name":"Cumi",
        "stock_unit":"kg","selling_price":90000,"product_ready_stock":false}"""

    private fun cart(vararg items: String, more: String = "") = """{"data":{"id":"c1","items":[${items.joinToString()}]$more}}"""

    private fun openCart(vararg items: String, more: String = "") {
        backend.answer("GET buyer/cart", cart(*items, more = more))
        open(R.id.cartFragment)
    }

    @Suppress("UNCHECKED_CAST")
    private fun saved() = (backend.requests.last { it.line == "POST buyer/cart" }.body as Map<String, Any?>)["items"] as List<Map<String, Any?>>

    @Test
    fun `the lines and what is ordered`() {
        signIn()
        openCart(spinach, tempe, gone)
        assertTexts(
            "Keranjang", "Pilih semua (3)", "Rp. 10.000", "@ikat Rp. 5.000", "Rp. 18.000", "@papan Rp. 6.000", "Rp. 7.000",
            "yang baru", "Tambah Catatan", "Stok habis, hapus atau ganti item ini sebelum checkout",
            "Total (5 barang)", "Rp. 28.000",
        )
        tap("Tempe", 0) // its checkbox
        assertTexts("Total (2 barang)")
        rotate()
        assertTexts("Total (2 barang)")
        tap("Cumi", 0) // out of stock
        assertTexts("Total (2 barang)")
        tap("Pilih semua (3)")
        assertTexts("Total (5 barang)")
        tap("Pilih semua (3)")
        assertTexts("Total (0 barang)", "Rp. 0")
        tap("Checkout") // disabled
        assertEquals("cartFragment", screen)
        tap("Tempe", 1)
        assertEquals("productDetailFragment", screen)
        assertEquals("p2", argument("productId"))
    }

    @Test
    fun `changing the quantity`() {
        signIn()
        openCart(spinach)
        backend.answer("POST buyer/cart", cart(spinach.replace("\"quantity\":2", "\"quantity\":3")))
        tap("+")
        assertEquals(3L, (saved().single()["quantity"] as Number).toLong())
        assertTexts("Total (3 barang)", "Rp. 15.000")
        tap("3")
        assertTexts("Bayam", "Jumlah (ikat). Isi 0 untuk menghapus item ini.")
        backend.answer("POST buyer/cart", cart(spinach.replace("\"quantity\":2", "\"quantity\":12")))
        type("12")
        tap("Simpan Perubahan")
        assertEquals(12L, (saved().single()["quantity"] as Number).toLong())
        assertTexts("Total (12 barang)")
        backend.answer("POST buyer/cart", """{"message":"stock: not enough"}""", 422)
        tap("+")
        assertTexts("Gagal mengubah keranjang ! stock: not enough", "Total (12 barang)")
    }

    @Test
    fun `deleting a line`() {
        signIn()
        openCart(spinach.replace("\"quantity\":2", "\"quantity\":1"), tempe)
        tap("−", 0)
        assertTexts("Konfirmasi Hapus Keranjang!", "Apakah anda yakin akan menghapus produk Bayam dari keranjang ?")
        tap("Tidak")
        tap("1")
        type("0")
        tap("Simpan Perubahan")
        backend.answer("POST buyer/cart", cart(tempe))
        tap("Ya")
        assertEquals(listOf("v2"), saved().map { it["product_variant_id"] })
        assertNoTexts("Bayam")
        assertTexts("Tempe")
        tap("Konfirmasi Hapus Keranjang!") // the bin
        assertTexts("Apakah anda yakin akan menghapus produk Tempe dari keranjang ?")
    }

    @Test
    fun `notes`() {
        signIn()
        openCart(spinach, tempe)
        backend.answer("POST buyer/cart", cart(spinach.replace("\"quantity\":2", "\"quantity\":2,\"note\":\"segar\""), tempe))
        tap("Tambah Catatan")
        type(" segar ")
        tap("Simpan Perubahan")
        assertEquals("segar", saved().first()["note"])
        assertTexts("segar", "yang baru")
        assertNoTexts("Tambah Catatan")
        tap("Edit Keranjang Item", 1)
        assertTexts("yang baru")
        val before = backend.lines.size
        tap("Simpan Perubahan") // unchanged
        assertEquals(before, backend.lines.size)
    }

    @Test
    fun `emptying the cart`() {
        signIn()
        openCart(spinach, more = ""","gift":{"id":"g1","name":"Piring","description":"Cantik"}""")
        assertTexts("Kamu dapat hadiah", "Piring", "Cantik")
        tap("Bersihkan Keranjang")
        assertTexts("Benarkah anda akan menghapus seluruh item belanjaan anda di keranjang?")
        backend.answer("POST buyer/cart", cart())
        tap("Ya, lanjutkan !")
        assertTexts("Belanja Yuk")
        assertNoTexts("Checkout", "Kamu dapat hadiah", "Bayam")
        tap("Belanja Yuk")
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `products bought together`() {
        signIn()
        backend.answer("GET buyer/products/bought_together*", """{"data":{"rows":[{"id":"p9","name":"Tahu"}]}}""")
        openCart(spinach)
        assertTexts("Sering dibeli bersamaan", "Tahu")
        tap("Tahu")
        assertEquals("p9", argument("productId"))
    }

    @Test
    fun `no connection`() {
        signIn()
        open(R.id.cartFragment)
        assertTexts("Gagal memuat keranjang, tarik ke bawah untuk mencoba lagi.", "Belanja Yuk")
    }

    @Test
    fun `checkout signs in again first, then asks where to deliver`() {
        signIn()
        openCart(spinach)
        container.session.clearSignIn()
        tap("Checkout")
        assertEquals("loginFragment", screen)
        backend.answer("POST buyer/users/sign_in", """{"data":{"id_token":"jwt","user":{"id":"u1","mobile_phone_confirmed_at":"x"}}}""", 201)
        backend.answer(
            "GET buyer/delivery_addresses?limit=100",
            """{"data":{"rows":[{"id":"a1","label":"Rumah","street_address":"Jl. Melati 1","destination_latitude":"3.5","destination_longitude":"98.6"}]}}""",
        )
        backend.answer("GET buyer/delivery_plans/now", """{"data":{"delivery_times":["${java.time.OffsetDateTime.now().plusHours(20).withNano(0)}"]}}""")
        type("0812", 0)
        type("rahasia", 1)
        tap("Login")
        assertEquals("cartFragment", screen)
        tap("Rumah")
        tap("Buka")
        tap("OK")
        assertEquals("checkoutFragment", screen)
    }

    @Test
    fun `checkout needs a confirmed phone`() {
        signIn()
        openCart(spinach)
        tap("Checkout")
        assertEquals("registrationOtpFragment", screen)
        tap("Lewati")
        assertEquals("cartFragment", screen)
        assertTexts("Konfirmasi nomor HP mamak dulu untuk checkout.")
    }
}
