package id.laukpauk.ui.account

import android.content.ClipboardManager
import android.content.Intent
import androidx.core.content.getSystemService
import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The Akun tab and what opens from it: wallet, points, referral code, contact. */
class AccountScreensTest : ScreenTest() {

    private val me = """{"data":{"id":"u1","name":"Budi","username":"budi","mobile_phone":"0812","referral_code":"BUDI99",
        "created_at":"2026-01-02T03:04:05+07:00","wallet":150000,"points":2500}}"""
    private val setting = """{"data":{"referral_points_enabled":true,"referrer_points_amount":20000,"referee_points":10000,
        "privacy_policy_url":" https://laukpauk.id/privasi ","minimum_payout_amount":50000,"whatsapp_phone_number":"+62 811"}}"""

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun account() {
        signIn()
        backend.answer("GET buyer/users/me", me)
        backend.answer("GET buyer/setting", setting)
    }

    private fun startedIntent(): Intent? = shadowOf(activity).nextStartedActivity

    // ------------------------------------------------------------------ Akun

    @Test
    fun `signed out, the tab offers to sign in`() {
        open(R.id.userAndDashboardFragment)
        assertTexts("Anda belum masuk. Silahkan masuk atau daftar untuk melihat akun anda.", "Masuk", "Daftar")
        tap("Daftar")
        assertEquals("registerFragment", screen)
        back()
        tap("Masuk")
        assertEquals("loginFragment", screen)
        backend.answer("GET buyer/users/me", me)
        backend.answer("POST buyer/users/sign_in", """{"data":{"id_token":"jwt","user":{"id":"u1","mobile_phone_confirmed_at":"x"}}}""", 201)
        type("0812", 0)
        type("rahasia", 1)
        tap("Login")
        assertEquals("userAndDashboardFragment", screen)
        assertTexts("Budi")
        assertNoTexts("Masuk")
    }

    @Test
    fun `the account`() {
        account()
        open(R.id.userAndDashboardFragment)
        assertTexts(
            "Budi", "BUDI99", "Dompet", "Rp. 150.000", "Voucher", "Belum Ada Voucher", "Poin", "Rp. 2.500",
            "Bagikan kode ini kepada siapa saja dan dapatkan uang belanja gratis Rp. 20.000",
        )
        backend.answer("GET buyer/users/me", me.replace("Budi", "Budi Santoso"))
        open(R.id.promoFragment)
        back()
        assertTexts("Budi Santoso")
    }

    @Test
    fun `what opens from the account`() {
        account()
        val opened = mapOf(
            "Dompet" to "walletHistoryFragment", "Voucher" to "voucherFragment", "Poin" to "pointsHistoryFragment",
            "Referal" to "referralCodeFragment", "Belanjaan Hari Ini" to "myOrdersFragment",
            "Atur Akun Saya" to "myProfileFragment", "Kode Referal" to "referralCodeFragment",
            "Hubungi Kami" to "contactUsFragment", "Histori Belanja Saya" to "myOrdersFragment",
        )
        open(R.id.userAndDashboardFragment)
        for ((text, destination) in opened) {
            tap(text)
            assertEquals(destination, screen)
            back()
        }
        tap("Privasi dan Kebijakan")
        assertEquals("https://laukpauk.id/privasi", startedIntent()?.dataString)
    }

    @Test
    fun `the account without a connection`() {
        signIn()
        open(R.id.userAndDashboardFragment)
        assertTexts("Data Akun Anda tidak Ditemukan")
        assertNoTexts("Masuk")
    }

    // ------------------------------------------------------------------ wallet

    private fun wallet(id: Int, type: Int, amount: Int, description: String = "") =
        """{"id":"$id","wallet_transfer_type":$type,"amount":$amount,"description":"$description","created_at":"2026-01-02T03:04:05+07:00"}"""

    private fun page(vararg rows: String, next: String = "") =
        """{"data":{"links":{"next":"$next"},"rows":[${rows.joinToString()}]}}"""

    @Test
    fun `the wallet's history`() {
        account()
        backend.answer("GET buyer/wallets?limit=25", page(wallet(1, 0, -5000, "Pesanan 1"), wallet(2, 1, 7000), next = backend.base + "buyer/wallets?page=2"))
        backend.answer("GET buyer/wallets?page=2", page(wallet(3, 4, 9000, "Ditolak bank")))
        backend.answer("GET buyer/wallets?limit=25&wallet_transfer_type=0", page())
        open(R.id.walletHistoryFragment)
        assertTexts("Histori Dompet", "Tarik saldo dompet ke rekening bank Anda.", "POTONGAN TRANSAKSI", "Pesanan 1", "-Rp. 5.000")
        assertTexts("PENGEMBALIAN DANA", "Tanpa Keterangan", "Rp. 7.000")
        assertTrue(texts().any { it.startsWith("Pada ") })
        tap("Potongan Transaksi")
        assertTexts("Tidak ada riwayat dompet")
        assertNoTexts("Pesanan 1")
        rotate()
        assertTexts("Tidak ada riwayat dompet")
        tap("Semua")
        assertTexts("Pesanan 1")
    }

    @Test
    fun `the wallet opens on the discounts from a link`() {
        account()
        backend.answer("GET buyer/wallets?limit=25&wallet_transfer_type=0", page(wallet(1, 0, -5000, "Pesanan 1")))
        open(R.id.walletHistoryFragment, "walletType" to "DISCOUNT")
        assertTexts("Pesanan 1")
    }

    private fun payout(status: Int) =
        """{"data":{"rows":[{"id":"p1","status":$status,"amount":60000,"bank_name":"BCA","bank_account_number":"123","transfer_reference":"TRX1"}]}}"""

    @Test
    fun `asking for a payout`() {
        account()
        backend.answer("GET buyer/wallets?limit=25", page())
        open(R.id.walletHistoryFragment)
        tap("Tarik Dana")
        assertTexts("Tarik Dana ke Rekening", "Minimal Rp. 50.000")
        type("10.000", 0)
        type("12a", 2)
        tap("Kirim")
        assertEquals(2, texts().count { it == "Wajib diisi" })
        assertTexts("Minimal Rp. 50.000", "Isi dengan angka saja")

        type("60000", 0)
        type("BCA", 1)
        type("123", 2)
        type("Budi", 3)
        backend.answer("POST buyer/payouts", """{"message":"amount: exceeds the wallet"}""", 422)
        tap("Kirim")
        assertTexts("Melebihi saldo dompet")
        backend.answer("POST buyer/payouts", """{"message":"boom"}""", 500)
        tap("Kirim")
        assertTexts("Tarik Dana ke Rekening")
        backend.answer("POST buyer/payouts", """{"data":{"id":"p1","amount":60000}}""", 201)
        backend.answer("GET buyer/payouts?limit=1", payout(0))
        tap("Kirim")
        assertTexts(
            "Permintaan penarikan terkirim. Penjual akan mentransfer ke rekening Anda.",
            "Penarikan Rp. 60.000 ke BCA 123 sedang diproses penjual.",
        )
        assertEquals(
            mapOf("amount" to 60000L, "bank_name" to "BCA", "bank_account_number" to "123", "bank_account_holder" to "Budi", "note" to ""),
            (backend.requests.last { it.line == "POST buyer/payouts" }.body as Map<*, *>)
                .mapValues { (_, v) -> if (v is Number) v.toLong() else v },
        )
        tap("Tarik Dana") // not while one is pending
        assertNoTexts("Tarik Dana ke Rekening")
    }

    @Test
    fun `a transferred and a rejected payout`() {
        account()
        backend.answer("GET buyer/payouts?limit=1", payout(1))
        open(R.id.walletHistoryFragment)
        assertTexts("Penarikan Rp. 60.000 ke BCA 123 sudah ditransfer (ref. TRX1).")
        backend.answer("GET buyer/payouts?limit=1", payout(2))
        tap("Pengembalian")
        assertTexts("Penarikan Rp. 60.000 ditolak: -. Saldo sudah dikembalikan ke dompet.")
    }

    // ------------------------------------------------------------------ points

    @Test
    fun `the points' history`() {
        account()
        fun point(id: Int, amount: Int, text: String) = """{"id":"$id","amount":$amount,"description":"$text"}"""
        backend.answer("GET buyer/points?limit=25", page(point(1, 500, "Belanja"), point(2, -300, "Dipakai")))
        backend.answer("GET buyer/points?limit=25&point_type=0", page(point(3, 700, "Dari teman")))
        open(R.id.pointsHistoryFragment)
        assertTexts("Histori Poin", "Poin Anda", "Rp. 500", "-Rp. 300", "Dipakai")
        tap("Referral")
        assertTexts("Dari teman", "Rp. 700")
        assertNoTexts("Dipakai")
        tap("Belanja")
        assertTexts("Tidak ada histori poin")
    }

    // ------------------------------------------------------------------ referral code, contact

    @Test
    fun `sharing the referral code`() {
        account()
        open(R.id.referralCodeFragment)
        assertTexts("Kode Referal Anda", "BUDI99")
        assertTrue(texts().any { it.endsWith("gratis sebesar Rp. 20.000") })
        tap("Salin")
        assertTexts("Kode Referal Tersalin !")
        assertEquals("BUDI99", app.getSystemService<ClipboardManager>()!!.primaryClip!!.getItemAt(0).text)
        tap("Bagikan")
        val sent = startedIntent()!!.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertTrue(sent.getStringExtra(Intent.EXTRA_TEXT)!!.startsWith("Temanmu *Budi* mengirimkan Kode Referal *BUDI99* senilai *Rp. 10.000*"))
    }

    @Test
    fun `no referral code while the points are off or the user is unknown`() {
        signIn()
        backend.answer("GET buyer/setting", """{"data":{"referral_points_enabled":false}}""")
        open(R.id.referralCodeFragment)
        assertTexts("Poin referal sedang tidak aktif.")
        back()
        backend.answer("GET buyer/setting", setting)
        open(R.id.referralCodeFragment)
        assertTexts("Akun Anda tidak Dikenal")
        assertNoTexts("Salin")
    }

    @Test
    fun `chatting with the store`() {
        backend.answer("GET buyer/setting", setting)
        open(R.id.contactUsFragment)
        assertTexts("Ada yang bisa kami bantu Mak ?")
        tap("Chat Kami dari WhatsApp")
        assertEquals("https://wa.me/62811", startedIntent()?.dataString)
    }

    @Test
    fun `no contact without a connection`() {
        open(R.id.contactUsFragment)
        assertTrue(texts().any { it.startsWith("Mohon maaf, server kami gagal") })
    }
}
