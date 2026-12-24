package id.laukpauk.ui.checkout

import androidx.activity.ComponentDialog
import id.laukpauk.R
import id.laukpauk.ScreenTest
import id.laukpauk.data.model.delivery.DeliverySchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.shadows.ShadowDialog
import java.time.OffsetDateTime

/** Checkout, its voucher and payment sheets, and the screen after the order. */
class CheckoutScreensTest : ScreenTest() {

    private val tomorrow = OffsetDateTime.now().plusHours(20).withNano(0).toString()

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun answerSetting(vouchers: Boolean = true) =
        backend.answer("GET buyer/setting", """{"data":{"voucher_enabled":$vouchers,"delivery_cost_per_km":2000}}""")

    private fun answerMe(wallet: Int = 0, points: Int = 0) = backend.answer(
        "GET buyer/users/me",
        """{"data":{"id":"u1","name":"Budi","mobile_phone":"0812","wallet":$wallet,"points":$points}}""",
    )

    private fun answerPlan(vararg times: String) =
        backend.answer("GET buyer/delivery_plans/now", """{"data":{"delivery_times":[${times.joinToString { "\"$it\"" }}]}}""")

    /** A signed-in buyer with 50.000 of goods, 5 km from the store, who chose where and when. */
    private fun prepare() {
        container.session.saveSignIn("jwt", null, mapOf("id" to "u1", "mobile_phone_confirmed_at" to "x"))
        container.deliveryRepository.save(
            true, "3.5", "98.6", tomorrow, "Jl. Melati 1",
            mapOf(
                DeliverySchedule.KEY_CODE to tomorrow, DeliverySchedule.KEY_DELIVERY_TIME to tomorrow,
                DeliverySchedule.KEY_DAY to "Besok", DeliverySchedule.KEY_SESSION to "Pagi",
                DeliverySchedule.KEY_TIME_RANGE to "07:00 - 09:00",
            ),
        ) {}
        backend.answer(
            "GET buyer/cart",
            """{"data":{"id":"c1","items":[{"id":"i1","product_variant_id":"v1","quantity":5,"product_id":"p1","product_name":"Bayam",
                "stock_unit":"ikat","selling_price":10000,"product_ready_stock":true,"note":"segar"}]}}""",
        )
        backend.answer(
            "GET buyer/delivery_addresses?limit=100",
            """{"data":{"rows":[{"id":"a1","street_address":"Jl. Melati 1, Medan","distance_km":5,"destination_latitude":"3.5","destination_longitude":"98.6"}]}}""",
        )
        answerPlan(tomorrow)
        answerSetting()
        answerMe()
    }

    private fun openCheckout() {
        prepare()
        open(R.id.checkoutFragment)
    }

    @Test
    fun `the form and the totals`() {
        prepare()
        answerMe(wallet = 15000)
        open(R.id.checkoutFragment)
        assertTexts(
            "Checkout", "TOTAL", "Rp. 45.000", "Budi", "0812", "Jl. Melati 1, Medan", "Jadwal Pengiriman", "Pengantaran Besok Pagi",
            "Estimasi Jam 07:00 - 09:00 WIB", "Jl. Melati 1", "Total Harga (5 Barang)", "Rp. 50.000", "Potongan Dompet", "(Rp. 15.000)",
            "Total Ongkos Kirim", "Rp. 10.000", "Ongkir dihitung dari jarak pengantaran 5 KM dengan tarif Rp. 2.000 per km.",
            "Gunakan Voucher", "Gunakan Poin", "Rp. 0",
        )
        assertNoTexts("Batal Pakai Voucher", "Potongan Voucher", "Potongan Poin", "Potongan Kode Promo", "Ongkir Normal")
        type("Budi Santoso", 0)
        rotate()
        assertTexts("Budi Santoso", "Rp. 45.000")
        type(" ", 0)
        tap("Bayar")
        assertTexts("Anda harus melengkapi terlebih dahulu data - data yang diperlukan")
    }

    /** The checkbox beside "Gunakan Poin". */
    private fun tapPoints() {
        activity.findViewById<android.view.View>(R.id.cbPoint).performClick()
        idle()
    }

    @Test
    fun `points and a voucher exclude each other`() {
        prepare()
        answerMe(points = 60000)
        backend.answer(
            "GET buyer/vouchers?purchase=50000",
            """{"data":[
                {"id":"w1","name":"Hemat","code":"HMT","voucher_type":1,"discount":5000,"minimum_purchase":40000,"record_status":1},
                {"id":"w2","name":"Ongkir","code":"ONG","voucher_type":0,"discount":8000,"minimum_purchase":0,"record_status":1},
                {"id":"w3","name":"Besar","code":"BSR","voucher_type":1,"discount":9000,"minimum_purchase":90000,"record_status":1}]}""",
        )
        open(R.id.checkoutFragment)
        tapPoints()
        assertTexts("Terpakai Hanya Rp. 50.000", "Potongan Poin", "(Rp. 50.000)", "Rp. 10.000")

        tap("Gunakan Voucher")
        assertTexts("Voucher Kamu", "Voucher aktif untuk minimal belanja Rp. 50.000 :", "Hemat", "Ongkir")
        tap("Hemat")
        assertTexts("HMT  Hemat", "Ganti", "Batal Pakai Voucher", "Potongan Voucher", "(Rp. 5.000)", "Rp. 55.000")
        assertNoTexts("Potongan Poin")

        tap("Ganti")
        tap("Ongkir")
        assertTexts("Ongkir Normal", "(Rp. 8.000)", "Rp. 2.000", "Rp. 52.000")

        tap("Ganti")
        tap("Besar")
        assertTexts("Voucher Tidak Dapat Digunakan", "Voucher ini hanya bisa digunakan untuk belanja minimal Rp. 90.000.")
        tap("OK")
        assertTexts("ONG  Ongkir")

        tapPoints()
        assertNoTexts("ONG  Ongkir", "Potongan Voucher")
        tapPoints()
        tap("Gunakan Voucher")
        tap("Hemat")
        tap("Batal Pakai Voucher")
        assertNoTexts("Potongan Voucher")
        assertTexts("Rp. 60.000")
    }

    @Test
    fun `no vouchers`() {
        openCheckout()
        tap("Gunakan Voucher")
        assertTexts("Tidak ada voucher yang bisa anda gunakan.")
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        answerSetting(vouchers = false)
        back()
        open(R.id.checkoutFragment)
        assertNoTexts("Gunakan Voucher")
        assertTexts("Gunakan Poin")
    }

    /** The promo code is the last field. */
    private fun promo(code: String) = type(code, 4)

    @Test
    fun `promo codes`() {
        openCheckout()
        backend.answer("GET buyer/promotions/HEMAT", """{"data":{"id":"r1","code":"HEMAT","discount":7000}}""")
        backend.answer("GET buyer/promotions/HEMA", """{"message":"not found"}""", 404)
        backend.answer("GET buyer/promotions/HABIS", """{"message":"kuota habis"}""", 422)
        promo("HEMA")
        assertTexts("Kode promo tidak berlaku", "Rp. 60.000")
        promo("HEMAT")
        assertTexts("Kode promo berlaku, potongan Rp. 7.000", "Potongan Kode Promo", "(Rp. 7.000)", "Rp. 53.000")
        rotate()
        assertTexts("Kode promo berlaku, potongan Rp. 7.000", "HEMAT")
        promo("HABIS")
        assertTexts("kuota habis", "Rp. 60.000")
        promo("a b")
        assertTexts("Kode promo tidak berlaku")
        promo("")
        assertNoTexts("Kode promo tidak berlaku", "Potongan Kode Promo")
    }

    private fun openPayment() {
        openCheckout()
        backend.answer("GET buyer/payment_channels?amount=60000", """{"data":[{"id":"q1","name":"QRIS","channel_code":"QRIS"},{"id":"b1","name":"BCA Virtual Account","channel_code":"BCA"}]}""")
        type("Pagar hijau", 3)
        tap("Bayar")
        assertTexts("Metode Pembayaran", "QRIS", "BCA Virtual Account")
        assertNoTexts("Buat Orderan")
    }

    @Test
    fun `placing the order`() {
        openPayment()
        tap("BCA Virtual Account")
        backend.answer("POST buyer/transactions", """{"message":"delivery_datetime: closed"}""", 422)
        tap("Buat Orderan")
        assertTexts("delivery_datetime: closed")
        tap("Coba Lagi")
        backend.answer(
            "POST buyer/transactions",
            """{"data":{"id":"t1","reference_number":"LP-1","status":0,"payment_amount":60000,"payment_channel_name":"BCA Virtual Account",
                "payment_type":0,"payment_code":"88081"}}""",
            201,
        )
        tap("Buat Orderan")
        assertEquals("orderSuccessFragment", screen)
        assertEquals(
            mapOf(
                "cart_id" to "c1", "items" to listOf(mapOf("cart_item_id" to "i1", "buyer_note" to "segar")),
                "recipient_name" to "Budi", "recipient_mobile_phone" to "0812", "buyer_note" to "Pagar hijau",
                "delivery_address_id" to "a1", "delivery_datetime" to tomorrow, "points_discounted" to false,
                "wallet_discounted" to false, "payment_channel_id" to "b1",
            ),
            (backend.requests.last { it.line == "POST buyer/transactions" }.body as Map<*, *>).filterKeys { it != "wallet_amount" },
        )
        assertTexts(
            "Yeayy! Orderan berhasil. Pesanan sedang diproses ya mak...!",
            "No. Pesanan: LP-1\nTotal Bayar: Rp. 60.000\nMetode Pembayaran: BCA Virtual Account", "88081",
        )
        assertFalse(container.deliveryRepository.current().isSet)
        rotate()
        assertEquals("orderSuccessFragment", screen)
        assertTexts("88081")
        tap("Lihat Detail Transaksi")
        assertEquals("transactionDetailFragment", screen)
        assertEquals("t1", argument("transactionId"))
        back()
        back()
        assertEquals("homePageFragment", screen) // not Checkout again
    }

    @Test
    fun `an order that is already paid`() {
        prepare()
        activity.navController.navigate(
            R.id.orderSuccessFragment,
            android.os.Bundle().apply { putString("transaction", """{"id":"t1","reference_number":"LP-1","payment_amount":0}""") },
        )
        assertTexts("No. Pesanan: LP-1\nPesanan sudah lunas.")
        assertTrue(container.deliveryRepository.current().isSet)
        tap("Belanja Lagi")
        assertRestarted()
    }

    @Test
    fun `a closed schedule`() {
        prepare()
        answerPlan()
        open(R.id.checkoutFragment)
        assertTexts("Yah, jadwal pengantarannya sudah ditutup mak! Pilih jadwal pengantaran lainnya yuk ...")
        tap("Pilih Jadwal Lain")
        assertTexts("Tambah Alamat Baru")
        assertFalse(container.deliveryRepository.current().isSet)
        tap("Tutup")
        back()
        prepare()
        answerPlan()
        open(R.id.checkoutFragment)
        tap("Lain Kali")
        assertRestarted()
    }

    /** Back at the start of the app. */
    private fun assertRestarted() = assertTrue(screen, screen == "splashScreenFragment" || screen == "introPageFragment")

    @Test
    fun `another address and schedule`() {
        openCheckout()
        tap("Ubah Alamat dan Jadwal")
        assertTexts("Jika anda mengganti alamat / jam delivery, seluruh pesanan di keranjang akan terhapus otomatis.")
        tap("Lanjutkan")
        assertTexts("Tambah Alamat Baru")
        tap("Tutup")
        assertFalse(container.deliveryRepository.current().isSet)
    }

    @Test
    fun `nothing to order`() {
        prepare()
        backend.answer("GET buyer/cart", """{"data":{"items":[]}}""")
        open(R.id.checkoutFragment)
        assertTexts("Anda tidak dapat checkout karena total belanja anda Rp 0. Tambahkan produk ke keranjang dulu ya!")
        tap("OK")
        assertRestarted()
    }
}
