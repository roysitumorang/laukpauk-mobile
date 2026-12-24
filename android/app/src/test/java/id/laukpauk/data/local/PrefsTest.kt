package id.laukpauk.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrefsTest {

    private val file = FakeSharedPreferences()
    private val nothingOld = FakeSharedPreferences()

    @Test
    fun movesTheFirstVersionsFileOnce() {
        val old = FakeSharedPreferences(
            "flutter.authToken" to "jwt", "flutter.isAppStarted" to true, "flutter.count" to 7L,
            "flutter.ratio" to 0.5f, "flutter.small" to 3, "other" to "not the app's",
        )
        Prefs(file, old)
        val moved = mapOf("authToken" to "jwt", "isAppStarted" to true, "count" to 7L, "ratio" to 0.5f, "small" to 3)
        assertEquals(moved, file.values)
        assertTrue(old.values.isEmpty())

        Prefs(file, old).setString("authToken", "newer")
        Prefs(file, old)
        assertEquals("newer", file.values["authToken"])
    }

    @Test
    fun readsAndWrites() {
        val prefs = Prefs(file, nothingOld)
        assertNull(prefs.getString("s"))
        assertEquals("def", prefs.getString("s", "def"))
        prefs.setString("s", "x")
        assertEquals("x", prefs.getString("s"))
        assertTrue(prefs.contains("s"))
        prefs.setString("s", null)
        assertFalse(prefs.contains("s"))

        assertTrue(prefs.getBool("b", true))
        prefs.setBool("b", false)
        assertFalse(prefs.getBool("b", true))
        prefs.setString("b", "not a flag")
        assertTrue(prefs.getBool("b", true))
        prefs.remove("b")
        assertFalse(prefs.contains("b"))
    }

    @Test
    fun renameMovesAValueOfAnyType() {
        val values = listOf("x", true, 7L, 3, 0.5f)
        for (value in values) {
            file.values.clear()
            file.values["old"] = value
            Prefs(file, nothingOld).rename("old", "new")
            assertEquals(mapOf("new" to value), file.values)
        }
    }

    @Test
    fun renameKeepsAValueTheNewKeyAlreadyHas() {
        file.values.putAll(mapOf("old" to "a", "new" to "b"))
        val prefs = Prefs(file, nothingOld)
        prefs.rename("old", "new")
        prefs.rename("missing", "new")
        assertEquals(mapOf("new" to "b"), file.values)
    }
}
