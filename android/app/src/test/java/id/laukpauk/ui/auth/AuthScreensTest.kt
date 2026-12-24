package id.laukpauk.ui.auth

import android.content.ClipboardManager
import androidx.core.content.getSystemService
import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast
import java.time.OffsetDateTime

/** Signing in, registering, confirming the phone, unlocking and resetting the password. */
class AuthScreensTest : ScreenTest() {

    private val code get() = code(OffsetDateTime.now().plusMinutes(5))
    private val waiting = """{"message":"waiting for the code from whatsapp"}"""

    private fun code(until: OffsetDateTime) =
        """{"challenge":"c1","code":"123456","channel":"whatsapp","link":"https://wa.me/1","expired_at":"$until"}"""

    private fun signedIn(confirmed: Boolean) =
        """{"data":{"id_token":"jwt","user":{"id":"u1","mobile_phone_confirmed_at":${if (confirmed) "\"x\"" else "null"}}}}"""

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun pass(seconds: Int) = repeat(seconds * 10 / 7 + 1) { idle() }

    private fun sent(path: String) = backend.requests.last { it.line == path }.body.toString()

    private fun logIn(status: Int = 201, answer: String) {
        backend.answer("POST buyer/users/sign_in", answer, status)
        open(R.id.loginFragment)
        type("0812", 0)
        type("rahasia", 1)
        tap("Login")
    }

    @Test
    fun `signing in returns to the screen before`() {
        backend.answer("POST buyer/users/sign_in", signedIn(true), 201)
        open(R.id.promoFragment)
        open(R.id.loginFragment)
        assertTexts("Nomor HP", "Password", "Belum punya akun? Registrasi", "disini", "Lupa Password")
        type("0812", 0)
        type("rahasia", 1)
        tap("Login")
        assertEquals("promoFragment", screen)
        assertEquals("jwt", container.session.authToken)
        assertEquals(true, activity.navController.currentBackStackEntry!!.savedStateHandle["login_successful"])
    }

    @Test
    fun `an unconfirmed phone is asked for a code, which can be skipped`() {
        backend.answer("POST buyer/users/mobile_phone/confirmation", """{"data":$code}""")
        logIn(answer = signedIn(false))
        assertEquals("registrationOtpFragment", screen)
        assertTexts("Konfirmasi Nomor HP", "123 456", "Kirim lewat WhatsApp", "Lewati")
        assertNoTexts("Minta Kode")
        tap("Lewati")
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `confirming the phone`() {
        signIn()
        backend.answer("POST buyer/users/mobile_phone/confirmation", """{"data":$code}""")
        backend.answer("POST buyer/users/mobile_phone/confirm", waiting, 202)
        open(R.id.registrationOtpFragment)
        pass(3)
        assertTexts("123 456")
        backend.answer("POST buyer/users/mobile_phone/confirm", """{"data":{"mobile_phone_confirmed_at":"x"}}""")
        pass(3)
        assertEquals("homePageFragment", screen)
        assertEquals("Nomor HP berhasil dikonfirmasi !", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `the result waits until the user is back in the app, and Telegram's code is copied`() {
        signIn()
        backend.answer("POST buyer/users/mobile_phone/confirmation", """{"data":${code.replace("whatsapp", "telegram")}}""")
        backend.answer("POST buyer/users/mobile_phone/confirm", waiting, 202)
        open(R.id.registrationOtpFragment)
        tap("Kirim lewat Telegram")
        assertEquals("https://wa.me/1", shadowOf(activity).nextStartedActivity.dataString)
        assertEquals("123456", app.getSystemService<ClipboardManager>()!!.primaryClip!!.getItemAt(0).text)
        controller.pause().stop()
        backend.answer("POST buyer/users/mobile_phone/confirm", """{"data":{"mobile_phone_confirmed_at":"x"}}""")
        pass(3)
        assertEquals("registrationOtpFragment", screen)
        controller.restart().start().resume()
        pass(3)
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `a phone that can't be asked for a code can try again`() {
        signIn()
        open(R.id.registrationOtpFragment)
        assertTexts("Sistem gagal melakukan operasi. Silahkan ulangi lagi!", "Minta Kode")
        backend.answer("POST buyer/users/mobile_phone/confirmation", """{"message":"already confirmed"}""")
        tap("Minta Kode")
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `a wrong password offers to reset it`() {
        logIn(401, """{"message":"wrong"}""")
        assertTexts("Autentikasi User", "Lupa Password", "Tutup")
        assertTrue(texts().any { it.startsWith("Kombinasi nomor telepon dan password tidak sesuai !") && it.endsWith("memulihkan password anda !") })
        tap("Lupa Password")
        assertEquals("forgotPasswordFragment", screen)
        assertTexts("0812")
        back()
        assertEquals("loginFragment", screen)
        assertTexts("0812")
    }

    @Test
    fun `one more wrong password, and a locked account that is unlocked`() {
        logIn(401, """{"message":"you have one more attempt before your account is locked"}""")
        assertTrue(texts().any { "Satu kali lagi gagal" in it })
        tap("Tutup")
        backend.answer("POST buyer/users/sign_in", """{"message":"your account has been locked due to too many failed attempts"}""", 401)
        tap("Login")
        tap("Buka Kunci")
        assertEquals("unlockFragment", screen)
        assertTexts("Buka Kunci Akun", "0812")

        backend.answer("POST buyer/users/unlock/request", """{"data":$code}""")
        backend.answer("POST buyer/users/unlock", waiting, 202)
        tap("Minta Kode")
        assertTexts("123 456")
        assertNoTexts("Minta Kode", "0812")
        backend.answer("POST buyer/users/unlock", """{"message":"account unlocked successfully"}""")
        pass(3)
        assertEquals("loginFragment", screen)
        assertEquals("Akun anda sudah dibuka. Silahkan login kembali.", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `no connection`() {
        open(R.id.loginFragment)
        type("0812", 0)
        type("rahasia", 1)
        tap("Login")
        assertTexts("Sistem gagal melakukan operasi. Silahkan ulangi lagi!", "Login", "0812")
        assertEquals("loginFragment", screen)
    }

    @Test
    fun `signing in with a code too`() {
        logIn(202, """{"message":"otp required","data":$code}""")
        assertTexts("Kode Masuk", "123 456", "Ganti nomor HP atau password")
        assertNoTexts("Nomor HP", "Login")
        backend.answer("POST buyer/users/sign_in/whatsapp", signedIn(true), 201)
        pass(3)
        assertEquals("homePageFragment", screen)
        assertTrue("c1" in sent("POST buyer/users/sign_in/whatsapp"))
        assertEquals("jwt", container.session.authToken)
    }

    @Test
    fun `an expired code offers a new one, and the account can be changed`() {
        logIn(202, """{"message":"otp required","data":${code(OffsetDateTime.now())}}""")
        pass(3)
        assertTexts("Kode Masuk", "OK")
        tap("OK")
        assertTexts("Minta Kode Baru")
        assertNoTexts("123 456")
        backend.answer("POST buyer/users/sign_in", """{"message":"otp required","data":$code}""", 202)
        tap("Minta Kode Baru")
        assertTexts("123 456")
        tap("Ganti nomor HP atau password")
        assertTexts("0812", "Login")
        assertNoTexts("123 456")
        val asked = backend.requests.size
        pass(5)
        assertFalse(backend.requests.drop(asked).any { it.line == "POST buyer/users/sign_in/whatsapp" })
    }

    private fun register(confirm: String = "rahasia1") {
        open(R.id.registerFragment)
        assertTexts("Nama Lengkap", "Username", "Nomor HP", "Password", "Konfirmasi Password", "Kode Referal (Opsional)")
        listOf("Budi", "budi", "0812", "rahasia1", confirm, "REF").forEachIndexed { i, text -> type(text, i) }
        tap("Registrasi")
    }

    @Test
    fun `registering signs in and asks to confirm the phone`() {
        backend.answer("POST buyer/users", """{"data":{"id":"u1"}}""", 201)
        backend.answer("POST buyer/users/sign_in", signedIn(false), 201)
        register()
        assertEquals("registrationOtpFragment", screen)
        val body = sent("POST buyer/users")
        assertTrue(body, listOf("Budi", "budi", "0812", "REF").all { it in body })
    }

    @Test
    fun `registering with a refusal, another confirmation, or without signing in`() {
        register(confirm = "lain")
        assertTexts("Gagal Registrasi ! Konfirmasi password tidak sama dengan password.")
        tap("OK")
        assertFalse("POST buyer/users" in backend.lines)
        backend.answer("POST buyer/users", """{"message":"username: already exists"}""", 422)
        type("rahasia1", 4)
        tap("Registrasi")
        assertTrue(texts().any { it.startsWith("Gagal Registrasi !") })
        tap("OK")
        assertTexts("Budi", "0812")
        backend.answer("POST buyer/users", """{"data":{"id":"u1"}}""", 201)
        tap("Registrasi")
        assertTexts("Registrasi berhasil ! Silahkan masuk dengan nomor HP dan password anda.")
        tap("OK")
        assertEquals("loginFragment", screen)
    }

    @Test
    fun `resetting the password`() {
        open(R.id.forgotPasswordFragment, "login" to "0812")
        assertTexts("0812", "Password Baru (minimal 8 karakter)", "Ulangi Password Baru")
        type("pendek", 1)
        tap("Minta Kode")
        assertTexts("Password baru minimal 8 karakter !")
        type("panjang-sekali", 1)
        type("lain", 2)
        tap("Minta Kode")
        assertTexts("Ulangi password baru dengan password yang sama !")
        backend.answer("POST buyer/users/password_reset", """{"data":$code}""")
        backend.answer("POST buyer/users/password_reset/confirm", waiting, 202)
        type("panjang-sekali", 2)
        tap("Minta Kode")
        assertTexts("123 456")
        assertNoTexts("0812", "Minta Kode")
        backend.answer("POST buyer/users/password_reset/confirm", """{"message":"ditolak"}""", 400)
        pass(3)
        assertTexts("ditolak", "0812", "Minta Kode")
        backend.answer("POST buyer/users/password_reset/confirm", "{}")
        tap("Minta Kode")
        pass(3)
        assertEquals("loginFragment", screen)
        assertEquals("Password anda sudah diganti. Silahkan login dengan password baru.", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `links between the screens replace them`() {
        open(R.id.loginFragment)
        tap("disini")
        assertEquals("registerFragment", screen)
        tap("Lupa Password")
        assertEquals("forgotPasswordFragment", screen)
        tap("Login")
        assertEquals("loginFragment", screen)
        back()
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `an unfinished confirmation`() {
        open(R.id.oTPNotCompletedFragment)
        assertTexts("OTP Belum Terverifikasi", "Verifikasi OTP")
        tap("Home")
        assertEquals("homePageFragment", screen)
        open(R.id.oTPNotCompletedFragment)
        tap("Verifikasi OTP")
        assertEquals("registrationOtpFragment", screen)
    }
}
