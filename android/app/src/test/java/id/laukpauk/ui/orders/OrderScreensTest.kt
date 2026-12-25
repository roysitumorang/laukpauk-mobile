package id.laukpauk.ui.orders

import android.app.DatePickerDialog
import android.content.ClipboardManager
import android.content.DialogInterface
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.core.content.getSystemService
import androidx.core.view.children
import id.laukpauk.ScreenTest
import id.laukpauk.ui.nav.Screen
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog

/** Riwayat Transaksi, Detail Transaksi, its invoice and "Pesan Lagi". */
class OrderScreensTest : ScreenTest() {

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun order(id: String, status: Int, more: String = "") =
        """{"id":"$id","reference_number":"LP-$id","status":$status,"sub_status":$status,"payment_channel_name":"QRIS",
            "delivery_datetime":"2026-11-26T07:00:00+07:00","created_at":"2026-11-25T10:01:00+07:00","shopping_cost":50000,
            "delivery_estimated_cost":10000,"payment_amount":60000,"revised_payment_amount":60000,
            "delivery_street_address":"Jl. Melati 1"$more}"""

    private fun page(vararg rows: String, next: String = "") =
        """{"data":{"links":{"next":"$next"},"rows":[${rows.joinToString()}]}}"""

    private fun detail(order: String) {
        signIn()
        backend.answer("GET buyer/transactions/1", """{"data":$order}""")
        open(Screen.OrderDetail("1"))
    }

    private fun lastList() = backend.lines.last { it.startsWith("GET buyer/transactions?") }

    // ------------------------------------------------------------------ list

    @Test
    fun `all orders, and a search in the top bar`() {
        signIn()
        backend.answer("GET buyer/transactions?*", page(order("1", 4), order("2", 8)))
        open(Screen.Orders())
        assertTexts(
            "Cari Transaksi di sini", "Keranjang", "Notifikasi", "LP-1", "QRIS", "KAMIS, ETA jam 07:00",
            "25 November 2026 10:01", "Status Pesanan : Dalam Perjalanan", "Rp. 60.000", "Status Pesanan : Dibatalkan",
        )
        assertNoTexts("Riwayat Transaksi", "Hari Ini")
        assertEquals("GET buyer/transactions?limit=25", lastList())

        backend.answer("GET buyer/transactions?limit=25&q=LP-2", page(order("2", 8)))
        type(" LP-2 ")
        imeAction()
        assertTexts("LP-2")
        assertNoTexts("LP-1")
        rotate()
        assertNoTexts("LP-1")

        backend.answer("GET buyer/transactions?*", page())
        tap("Dibatalkan") // the search stays with another tab
        assertEquals("GET buyer/transactions?limit=25&status=8&q=LP-2", lastList())
        assertTexts("Riwayat Transaksi tidak Ditemukan")
        tap("Hapus pencarian")
        assertEquals("GET buyer/transactions?limit=25&status=8", lastList())
        assertTexts("Cari Transaksi di sini")
    }

    @Test
    fun `today's orders`() {
        signIn()
        backend.answer("GET buyer/transactions?*", page(order("1", 4)))
        open(Screen.Orders(isToday = true))
        val today = LocalDate.now().toString()
        assertEquals(2, texts().count { it == today })
        assertTrue(lastList(), "created_at_start=" in lastList() && "created_at_end=" in lastList())
        tap("Hapus tanggal")
        assertEquals("GET buyer/transactions?limit=25", lastList())
    }

    @Test
    fun `a status tab with dates, a page at a time`() {
        signIn()
        backend.answer("GET buyer/transactions?*", page())
        backend.answer("GET buyer/transactions?limit=25&status=7", page(order("1", 7), next = backend.base + "buyer/transactions?page=2"))
        open(Screen.Orders())
        tap("Selesai")
        assertTexts("LP-1", "Pesan Lagi", "Tanggal Awal", "Tanggal Akhir")
        tap("Tanggal Awal")
        (ShadowDialog.getLatestDialog() as DatePickerDialog).run {
            updateDate(2026, 10, 25)
            getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        }
        assertTexts("2026-11-25", "Tanggal Akhir")
        assertTrue(lastList(), "status=7" in lastList() && "created_at_start=2026-11-2" in lastList())
        rotate()
        assertTexts("2026-11-25")
        backend.answer("GET buyer/transactions?limit=25&status=8", page(order("9", 8)))
        tap("Dibatalkan")
        assertTrue(lastList(), "status=8" in lastList() && "created_at_start=2026-11-2" in lastList())
    }

    @Test
    fun `what opens from an order`() {
        signIn()
        backend.answer("GET buyer/transactions?*", page(order("1", 7)))
        open(Screen.Orders())
        tap("LP-1")
        assertEquals("OrderDetail", screen)
        assertEquals("1", argument("id"))
        back()
        tap("Pesan Lagi")
        assertEquals("RepeatOrder", screen)
        assertEquals("1", argument("id"))
    }

    @Test
    fun `an order that arrived`() {
        signIn()
        backend.answer("GET buyer/transactions?*", page(order("1", 4)))
        open(Screen.Orders())
        tap("Diterima", texts().count { it == "Diterima" } - 1)
        assertTexts("Pesanan Diterima", "Lakukan konfirmasi jika pesanan sudah diterima ya mak ...", "Belum Diterima")
        tap("Belum Diterima")
        assertTexts("LP-1")

        tap("Diterima", texts().count { it == "Diterima" } - 1)
        tap("OK")
        assertTexts("Gagal menandai pesanan sebagai SUDAH DITERIMA. Silahkan coba lagi!")
        backend.answer("PUT buyer/transactions/1/receive", """{"data":{"id":"1"}}""")
        tap("Diterima", texts().count { it == "Diterima" } - 1)
        type(" Kurang satu ")
        backend.answer("GET buyer/transactions?*", page(order("1", 4).replace("\"sub_status\":4", "\"sub_status\":6")))
        tap("OK")
        assertEquals(mapOf("complaint" to "Kurang satu"), backend.requests.last { it.line.startsWith("PUT") }.body)
        assertTexts("Komplain terkirim. Penjual akan menghubungi Anda.", "Status Pesanan : Dikomplain")
        assertEquals(1, texts().count { it == "Diterima" }) // the step, not the button
    }

    // ------------------------------------------------------------------ detail

    private val item = """{"id":"i1","product_variant_id":"v1","product_name":"Bayam","stock_unit":"ikat","quantity":2,
        "subtotal":10000,"revised_quantity":2,"revised_subtotal":10000,"buyer_note":"yang segar"}"""

    @Test
    fun `an order to pay with a code`() {
        detail(
            order(
                "1", 0,
                ""","buyer_note":"Pagar hijau","delivery_street_address_note":"Dekat masjid","payment_type":0,"payment_code":"88081",
                "payment_due_date":"2026-11-26T00:34:00+07:00","payment_instructions":{"title":"Cara bayar","steps":["Buka","Bayar"]},
                "voucher_type":1,"voucher_discount":5000,"points_discount":1000,"wallet_discount":2000,"items":[$item]""",
            ),
        )
        assertTexts(
            "Status : BELUM DIBAYAR", "LP-1", "QRIS", "Pagar hijau", "Bayam (2 ikat)", "Rp. 10.000", "Sedang di proses",
            "Catatan : yang segar", "Jl. Melati 1", "Dekat masjid", "Kamis, 26 November 2026, ETA Jam 07:00",
            "Total Belanja", "Rp. 50.000", "Potongan Voucher Belanja", "(Rp. 5.000)", "Potongan Poin", "(Rp. 1.000)",
            "Potongan Dompet", "(Rp. 2.000)", "Total Yang Harus Dibayar", "Rp. 60.000",
            "Kode pembayaran", "88081", "Bayar sebelum 26 November 2026 00:34", "Cara bayar\n1. Buka\n2. Bayar",
        )
        assertNoTexts("Pesan Lagi", "Note!", "Alasan Pembatalan", "Total Setelah Revisi", "Bayar sekarang")
        tap("Salin")
        assertTexts("Kode pembayaran disalin.")
        assertEquals("88081", app.getSystemService<ClipboardManager>()!!.primaryClip!!.getItemAt(0).text.toString())
    }

    @Test
    fun `an order to pay with QRIS or on a page`() {
        detail(order("1", 0, ""","payment_type":1,"payment_code":"QRIS1","payment_url":"https://pay.example/1""""))
        assertTexts("Pindai kode QRIS ini dengan aplikasi bank atau e-wallet", "Kode QRIS pembayaran", "Transaksi ini tidak memiliki item belanjaan")
        tap("Bayar sekarang")
        assertEquals("https://pay.example/1", shadowOf(activity).nextStartedActivity.dataString)
    }

    @Test
    fun `a revised order on its way`() {
        detail(
            order(
                "1", 4,
                ""","revision_refund":4000,"gift_name":"Piring","gift_description":"Cantik","voucher_type":0,"voucher_discount":3000,
                "items":[${item.replace("\"revised_quantity\":2", "\"revised_quantity\":1").replace("\"revised_subtotal\":10000", "\"revised_subtotal\":5000,\"revision_note\":\"sisa satu\"")},
                {"id":"i2","product_name":"Tempe","stock_unit":"papan","quantity":1,"subtotal":7000,"out_of_stock":true}]""",
            ).replace("\"revised_payment_amount\":60000", "\"revised_payment_amount\":56000"),
        )
        assertTexts(
            "Status : DALAM PERJALANAN", "Note!", "Hadiah", "Piring", "Cantik", "Disesuaikan: 1 ikat", "Rp. 5.000",
            "Catatan : yang segar · sisa satu", "Tempe (1 papan)", "Produk Tidak Tersedia", "Rp. 7.000",
            "Potongan Voucher Ongkir", "Total Setelah Revisi", "Rp. 56.000", "Selisih Revisi ke Dompet", "Rp. 4.000",
        )
        backend.answer("PUT buyer/transactions/1/receive", """{"data":{"id":"1"}}""")
        tap("Diterima")
        tap("OK")
        assertTexts("Berhasil menanda pesanan sebagai SUDAH DITERIMA !")
    }

    @Test
    fun `a cancelled order`() {
        detail(order("1", 8, ""","cancellation_refund":30000,"points_refund":500,"complaint":"Layu""""))
        assertTexts(
            "Alasan Pembatalan", "Tanpa Keterangan", "Dana dikembalikan ke dompet: Rp. 30.000", "Poin dikembalikan: 500",
            "Lihat rinciannya di Histori Dompet dan Histori Poin.", "Komplain Anda", "Layu",
        )
        assertNoTexts("Status : DIBATALKAN", "Pesan Lagi")
        backend.answer("GET buyer/transactions/1", """{"data":${order("1", 7)}}""")
        rotate()
        back()
        open(Screen.OrderDetail("1"))
        tap("Pesan Lagi")
        assertEquals("RepeatOrder", screen)
    }

    @Test
    fun `an order that isn't there`() {
        signIn()
        open(Screen.OrderDetail("1"))
        assertTexts("Detail transaksi tidak ditemukan")
        assertNoTexts("Lihat Invoice")
    }

    // ------------------------------------------------------------------ invoice

    private fun webView(view: View = activity.window.decorView): WebView? =
        view as? WebView ?: (view as? ViewGroup)?.children?.firstNotNullOfOrNull { webView(it) }

    @Test
    fun `the invoice`() {
        detail(order("1", 7))
        backend.answer("GET buyer/transactions/1/invoice", "<html>LP-1</html>")
        tap("Lihat Invoice")
        assertEquals("Invoice", screen)
        assertTexts("LP-1", "Cetak")
        assertEquals("<html>LP-1</html>", shadowOf(webView()).lastLoadDataWithBaseURL.data)
        back()
        backend.offline("GET buyer/transactions/1/invoice")
        tap("Lihat Invoice")
        assertTexts("Invoice tidak dapat dimuat. Coba lagi nanti.")
    }

    // ------------------------------------------------------------------ order again

    @Test
    fun `ordering again`() {
        signIn()
        backend.answer(
            "GET buyer/transactions/1",
            """{"data":${order("1", 7, ""","items":[$item,{"product_variant_id":"v2","product_name":"Tempe","stock_unit":"papan","quantity":1,"subtotal":7000},{"product_name":"Hilang","quantity":1}]""")}}""",
        )
        open(Screen.RepeatOrder("1"))
        assertTexts("Repeat Order", "Nomor Transaksi #LP-1", "Item Belanjaan", "Bayam 2 x ikat", "Rp. 10.000", "Catatan : yang segar", "Tempe 1 x papan")
        assertNoTexts("Hilang 1 x ")

        backend.answer("GET buyer/cart", """{"data":{"id":"c1","items":[]}}""")
        tap("Masukkan ke keranjang")
        assertTexts("Gagal menambahkan ke keranjang belanjaan, coba lagi!")
        backend.answer("POST buyer/cart", """{"data":{"id":"c1","items":[],"skipped_product_variant_ids":["v2"]}}""")
        tap("Masukkan ke keranjang")
        assertTexts("Berhasil menambahkan ke keranjang! Yang sudah tidak tersedia: Tempe.")
        backend.answer("POST buyer/cart", """{"data":{"id":"c1","items":[],"skipped_product_variant_ids":["v1","v2"]}}""")
        tap("Masukkan ke keranjang")
        assertTexts("Semua belanjaan ini sudah tidak tersedia atau stoknya habis.")
    }

    @Test
    fun `nothing to order again`() {
        signIn()
        backend.answer("GET buyer/transactions/1", """{"data":${order("1", 7)}}""")
        open(Screen.RepeatOrder("1"))
        assertTexts("Tidak ada belanjaan di dalam transaksi ini yang dapat dibelanja ulang.\nSilahkan belanja ulang seperti biasa!")
        assertNoTexts("Item Belanjaan")
    }
}
