package id.laukpauk.ui.account

import android.content.Intent
import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.time.OffsetDateTime

/** Profil Saya: the profile, the phone number, the password, signing out and deleting the account. */
class MyProfileScreenTest : ScreenTest() {

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun answerMe(name: String = "Budi", username: String = "budi", phone: String = "0812") = backend.answer(
        "GET buyer/users/me",
        """{"data":{"id":"u1","name":"$name","username":"$username","mobile_phone":"$phone","referral_code":"BUDI99",
            "created_at":"2026-01-02T03:04:05+07:00"}}""",
    )

    private fun openProfile() {
        signIn()
        answerMe()
        open(R.id.myProfileFragment)
    }

    private fun ok() = tap(app.getString(android.R.string.ok))

    private fun sent(line: String) = backend.requests.last { it.line == line }.body as Map<*, *>

    private fun menu() = tap(texts().first { it == "More options" || it == "Opsi lainnya" })

    @Test
    fun `the profile`() {
        openProfile()
        assertTexts(
            "Profil Saya", "BUDI", "BUDI99", "Bergabung pada 2 JANUARI 2026", "Budi", "budi",
            "Nomor telepon anda saat ini : 0812",
        )
        assertNoTexts("Simpan Perubahan Foto Profil", "Simpan Password Baru")
    }

    @Test
    fun `no profile without a connection`() {
        signIn()
        open(R.id.myProfileFragment)
        assertTexts("Data Akun Anda tidak Ditemukan")
        assertNoTexts("Foto Profil")
    }

    @Test
    fun `saving the name and username`() {
        openProfile()
        type("Budi Santoso", 0)
        type("budis", 1)
        rotate()
        assertTexts("Budi Santoso", "budis")
        backend.answer("PUT buyer/users/me", """{"message":"username: already exists"}""", 422)
        tap("Simpan Perubahan Data Anda")
        assertTexts("Username itu sudah dipakai akun lain.")
        ok()
        assertTexts("Budi Santoso", "budis")
        backend.answer("PUT buyer/users/me", """{"data":{"id":"u1"}}""")
        answerMe("Budi S", "budis")
        tap("Simpan Perubahan Data Anda")
        assertEquals(mapOf("name" to "Budi Santoso", "username" to "budis"), sent("PUT buyer/users/me"))
        assertTexts("BUDI S", "Budi S", "budis")
    }

    @Test
    fun `changing the password signs out`() {
        openProfile()
        type("lama1234", 4)
        type("baru123", 5)
        type("baru123", 6)
        assertNoTexts("Simpan Password Baru")
        type("baru1234", 5)
        type("baru1234", 6)
        backend.answer("PUT buyer/users/password", """{"message":"current_password: invalid"}""", 422)
        tap("Simpan Password Baru")
        assertTexts("Password lama anda salah !")
        ok()
        backend.answer("PUT buyer/users/password", """{"message":"ok"}""")
        tap("Simpan Password Baru")
        assertTexts("Berhasil memperbaharui password anda ! Silakan masuk lagi dengan password baru.")
        ok()
        assertEquals("loginFragment", screen)
        assertEquals("", container.session.authToken)
        back()
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `changing the phone number`() {
        openProfile()
        tap("Minta Kode") // disabled while empty
        assertTrue(backend.lines.none { "mobile_phone" in it })
        type("0899", 2)
        type("rahasia", 3)
        backend.answer("POST buyer/users/mobile_phone/change", """{"message":"mobile_phone: already exists"}""", 422)
        tap("Minta Kode")
        assertTexts("Nomor HP itu sudah dipakai akun lain.")
        ok()
        val until = OffsetDateTime.now().plusMinutes(5)
        backend.answer(
            "POST buyer/users/mobile_phone/change",
            """{"data":{"challenge":"c1","code":"123456","channel":"whatsapp","link":"https://wa.me/1","expired_at":"$until"}}""",
        )
        backend.answer("POST buyer/users/mobile_phone/change/confirm", """{"message":"waiting for the code from whatsapp"}""", 202)
        tap("Minta Kode")
        assertTexts("Nomor baru: 0899", "Kirim kode ini dari WhatsApp nomor HP baru anda:", "123 456")
        assertNoTexts("Minta Kode")
        tap("Batal")
        assertNoTexts("123 456")

        type("rahasia", 3)
        tap("Minta Kode")
        backend.answer("POST buyer/users/mobile_phone/change/confirm", """{"data":{"id":"u1","mobile_phone":"0899"}}""")
        answerMe(phone = "0899")
        repeat(4) { idle() }
        assertTexts("Nomor HP anda sudah diganti.")
        ok()
        assertTexts("Nomor telepon anda saat ini : 0899", "Minta Kode")
        assertNoTexts("123 456")
    }

    @Test
    fun `signing out`() {
        openProfile()
        tap("Keluar")
        assertEquals("homePageFragment", screen)
        assertEquals("", container.session.authToken)
        assertTrue("DELETE buyer/users/sign_out" in backend.lines)
    }

    @Test
    fun `deleting the account`() {
        openProfile()
        menu()
        tap("Hapus Akun")
        tap("Hapus Akun Saya")
        assertTexts("Isi password Anda.")
        type("rahasia")
        backend.answer("DELETE buyer/users/me", """{"message":"wallet: not empty, request a payout first"}""", 422)
        tap("Hapus Akun Saya")
        assertTexts("Saldo dompet Anda belum Rp0. Tarik dulu saldo Anda lewat Histori Dompet, lalu hapus akun.")
        ok()
        assertEquals("myProfileFragment", screen)

        menu()
        tap("Hapus Akun")
        type("rahasia")
        backend.answer("DELETE buyer/users/me", """{"message":"deleted"}""")
        tap("Hapus Akun Saya")
        assertTexts("Akun Anda sudah dihapus.")
        ok()
        assertEquals("homePageFragment", screen)
        assertEquals("", container.session.authToken)
    }

    @Test
    fun `deleting the account on the web page`() {
        openProfile()
        menu()
        tap("Hapus Akun")
        tap("Hapus lewat situs")
        val intent: Intent = shadowOf(activity).nextStartedActivity
        assertTrue(intent.dataString!!.endsWith("/hapus-akun"))
    }
}
