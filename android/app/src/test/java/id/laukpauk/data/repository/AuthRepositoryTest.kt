package id.laukpauk.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/** The login and password as they are sent. */
class AuthRepositoryTest {

    @Test
    fun passwordIsStandardBase64OfItsUtf8Bytes() {
        assertEquals("cmFoYXNpYTEyMw==", AuthRepository.base64("rahasia123"))
        assertEquals("cMOkc3N3w7ZyZA==", AuthRepository.base64("pässwörd"))
        assertEquals("Pz4/Pg==", AuthRepository.base64("?>?>"))
    }

    @Test
    fun emptyOrMissingPasswordEncodesToEmptyText() {
        assertEquals("", AuthRepository.base64(""))
        assertEquals("", AuthRepository.base64(null))
    }

    @Test
    fun loginValue_phoneNumbersBecomeE164() {
        for (typed in listOf("081234567890", "6281234567890", "81234567890", "+62 812-3456-7890", " 0812 3456 7890 ")) {
            assertEquals(typed, "+6281234567890", AuthRepository.loginValue(typed))
        }
    }

    @Test
    fun loginValue_usernameIsLowerCased() {
        assertEquals("budi", AuthRepository.loginValue(" Budi "))
        assertEquals("", AuthRepository.loginValue(null))
    }
}
