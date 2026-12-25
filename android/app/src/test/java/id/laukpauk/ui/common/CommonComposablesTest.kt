package id.laukpauk.ui.common

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import id.laukpauk.ui.theme.LaukpaukTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The shared Compose components, run on the JVM with Robolectric. */
@RunWith(RobolectricTestRunner::class)
class CommonComposablesTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun header(address: String?, cart: Int, unread: Int) = compose.setContent {
        LaukpaukTheme {
            BuyerHeader(
                address, cart, unread,
                onAddress = { calls += "address" },
                onCart = { calls += "cart" },
                onNotifications = { calls += "notifications" },
                search = { HeaderSearchButton({ calls += "search" }, it) },
            )
        }
    }

    @Test
    fun `the header shows the address, shortened, and counters up to 9+`() {
        header("Jl. Kebon Jeruk Raya No. 27, Jakarta Barat", 9, 10)
        compose.onNodeWithText("Jl. Kebon Jeruk Raya No. 27, J ...").assertIsDisplayed().performClick()
        compose.onNodeWithText("9").assertIsDisplayed()
        compose.onNodeWithText("9+").assertIsDisplayed()
        compose.onNodeWithText("Cari Produk di sini").performClick()
        compose.onNodeWithContentDescription("Keranjang").performClick()
        compose.onNodeWithContentDescription("Notifikasi").performClick()
        assertEquals(listOf("address", "search", "cart", "notifications"), calls)
    }

    @Test
    fun `no address row without an address, and no counters at zero`() {
        header(null, 0, 0)
        compose.onNodeWithText("Diantarin ke mana ?").assertDoesNotExist()
        compose.onNodeWithText("0").assertDoesNotExist()
    }

    @Test
    fun `the search field searches from the keyboard and the button, and clears`() {
        val query = TextFieldState()
        compose.setContent {
            LaukpaukTheme {
                SearchField(query, { calls += "search $it" }, hint = "Cari resep") { calls += "clear" }
            }
        }
        compose.onNodeWithText("Cari resep").assertIsDisplayed()
        compose.onNodeWithContentDescription("Hapus pencarian").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("ayam")
        compose.onNodeWithText("Cari resep").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.onNodeWithContentDescription("Cari").performClick()
        compose.onNodeWithContentDescription("Hapus pencarian").performClick()
        assertEquals(listOf("search ayam", "search ayam", "clear"), calls)
        assertEquals("", query.text.toString())
    }

    @Test
    fun `the top bar goes back`() {
        compose.setContent { LaukpaukTheme { TopBar("Detail Transaksi", onBack = { calls += "back" }) } }
        compose.onNodeWithText("Detail Transaksi").assertIsDisplayed()
        compose.onNodeWithContentDescription("Kembali").performClick()
        assertEquals(listOf("back"), calls)
    }
}
