package id.laukpauk.data.local

import id.laukpauk.BuildConfig
import id.laukpauk.util.Json
import java.time.OffsetDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStoreTest {

    private val file = FakeSharedPreferences()

    private fun store(old: FakeSharedPreferences = FakeSharedPreferences()) = SessionStore(Prefs(file, old))

    private fun inHours(hours: Long): String = OffsetDateTime.now().plusHours(hours).toString()

    @Test
    fun aSignInIsKeptUntilItExpires() {
        val session = store()
        assertEquals("", session.authToken)
        session.saveSignIn("jwt", inHours(1), Json.of("id", "u1", "name", "Budi"))
        assertEquals("jwt", store().authToken)
        assertEquals("u1", session.currentUserID)
        session.saveSignIn("jwt", inHours(-1), Json.of("id", "u1"))
        assertEquals("", session.authToken)
        // without an expiry, or with one that can't be read, the token is used until the backend refuses it
        for (expiredAt in listOf(null, "", "soon")) {
            session.saveSignIn("jwt", expiredAt, Json.of("id", "u1"))
            assertEquals("$expiredAt", "jwt", session.authToken)
        }
    }

    @Test
    fun aRefusedTokenForgetsTheSessionOnce() {
        val session = store()
        session.saveSignIn("jwt", null, Json.of("id", "u1"))
        assertFalse("another token", session.expireSignIn("older"))
        assertEquals("jwt", session.authToken)
        assertTrue(session.expireSignIn("jwt"))
        assertEquals("", session.authToken)
        assertFalse("already forgotten", session.expireSignIn("jwt"))

        // no token was sent because the stored one had expired
        session.saveSignIn("jwt", inHours(-1), Json.of("id", "u1"))
        assertTrue(session.expireSignIn(""))
        assertFalse("authToken" in file.values)
    }

    @Test
    fun signingOutKeepsTheRest() {
        val session = store()
        session.usedVoucher = "v1"
        session.saveSignIn("jwt", inHours(1), Json.of("id", "u1", "mobile_phone_confirmed_at", "2026-12-01T00:00:00Z"))
        session.clearSignIn()
        assertEquals("", session.authToken)
        assertFalse(session.isMobilePhoneConfirmed)
        assertEquals("u1", session.currentUserID)
        assertEquals("v1", session.usedVoucher)
        session.clearUsedVoucher()
        assertNull(session.usedVoucher)
    }

    @Test
    fun phoneConfirmation() {
        val session = store()
        assertFalse(session.isMobilePhoneConfirmed)
        session.saveSignIn("jwt", null, Json.of("id", "u1", "mobile_phone_confirmed_at", null))
        assertFalse(session.isMobilePhoneConfirmed)
        session.updateCurrentUser(Json.of("id", "u1", "mobile_phone_confirmed_at", "2026-12-01T00:00:00Z"))
        assertTrue(session.isMobilePhoneConfirmed)
        assertEquals("jwt", session.authToken)
    }

    @Test
    fun registrationOtp() {
        assertFalse(store().isRegistrationOtpPassed)
        store().skipRegistrationOtp()
        assertTrue(store().isRegistrationOtpPassed)
    }

    @Test
    fun savedSchedule() {
        assertNull(store().savedDeliveryScheduleMap())
        for (broken in listOf("", "nope{", "[1]")) {
            file.values["savedDeliverySchedule"] = broken
            assertNull(broken, store().savedDeliveryScheduleMap())
        }
        file.values["savedDeliverySchedule"] = """{"code":"c1","is_full":false}"""
        assertEquals(mapOf("code" to "c1", "is_full" to false), store().savedDeliveryScheduleMap())
    }

    /** A phone that still has the first version: its user stays signed in and keeps the delivery address. */
    @Test
    fun updatesFromTheFirstVersion() {
        val session = store(
            FakeSharedPreferences(
                "flutter.authToken" to "jwt",
                "flutter.idUser" to "u1",
                "flutter.lewatiOTPRegistrasi" to true,
                "flutter.isAlamatDeliveryDanJadwalDeliverySet" to true,
                "flutter.savedLatitude" to "-6.1",
                "flutter.savedLongitude" to "106.8",
                "flutter.savedAlamat" to "Jl. Melati 1",
                "flutter.savedJadwalDeliveryCode" to "c1",
                "flutter.savedJadwalDeliveryMap" to """{"kode":"c1","sessi":"Pagi","setOn":"x"}""",
                "flutter.coppiedAlamat" to "Jl. Mawar 2",
                "flutter.historiPencarian" to "[]",
                "flutter.cartCode" to "abc",
            )
        )
        assertEquals("jwt", session.authToken)
        assertEquals("u1", session.currentUserID)
        assertTrue(session.isRegistrationOtpPassed)
        assertTrue(session.isDeliveryAddressAndScheduleSet)
        assertEquals("-6.1", session.savedLatitude)
        assertEquals("106.8", session.savedLongitude)
        assertEquals(mapOf("code" to "c1", "session" to "Pagi"), session.savedDeliveryScheduleMap())
        assertEquals(
            setOf(
                "authToken", "userId", "skipRegistrationOtp", "isDeliveryAddressAndScheduleSet", "savedLatitude",
                "savedLongitude", "savedAddress", "savedDeliveryScheduleCode", "savedDeliverySchedule",
                "copiedAddress", "searchHistory",
            ),
            file.values.keys,
        )
    }

    @Test
    fun buildNumber() {
        assertEquals(BuildConfig.VERSION_CODE.toString(), store().buildNumber)
    }
}
