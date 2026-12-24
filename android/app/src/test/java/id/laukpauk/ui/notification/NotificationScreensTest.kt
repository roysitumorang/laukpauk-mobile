package id.laukpauk.ui.notification

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import id.laukpauk.data.Resource
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.ui.theme.LaukpaukTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotificationScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private var state by mutableStateOf(NotificationUiState())

    private fun show() = compose.setContent {
        LaukpaukTheme {
            NotificationScreen(
                state,
                onOpen = { calls += "open ${it.id}" },
                onReadAll = { calls += "read all" },
                onRefresh = { calls += "refresh" },
                onLoadMore = { calls += "more" },
            ) {}
        }
    }

    private fun notification(i: Int, read: Boolean = true) = previewNotification("$i", read).apply { subject = "No. $i" }

    private fun loaded(vararg rows: BuyerNotification) = NotificationUiState(rows.toList(), isLoading = false)

    @Test
    fun `rows open, and all can be marked read while one is unread`() {
        state = loaded(notification(1, read = false), notification(2))
        show()
        compose.onNodeWithText("No. 2").performClick()
        compose.onNodeWithText("Tandai semua dibaca").performClick()
        state = state.copy(isMarkingAllRead = true)
        compose.onNodeWithText("Tandai semua dibaca").performClick() // not twice
        state = loaded(notification(1), notification(2))
        compose.onNodeWithText("Tandai semua dibaca").assertDoesNotExist()
        assertEquals(listOf("open 2", "read all"), calls - "more")
    }

    @Test
    fun `scrolling to the end asks for the next page`() {
        state = loaded(*Array(25) { notification(it) })
        show()
        compose.waitForIdle()
        assertEquals(emptyList<String>(), calls)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(24)
        compose.waitForIdle()
        assertEquals(listOf("more"), calls)
    }

    @Test
    fun `an empty list says so and can be pulled down`() {
        state = loaded()
        show()
        compose.onNodeWithText("Belum ada notifikasi untuk Anda").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(listOf("refresh"), calls - "more")
    }

    @Test
    fun `the detail shows the notification, or that there is none`() {
        var detail by mutableStateOf<Resource<BuyerNotification>>(Resource.loading())
        compose.setContent { LaukpaukTheme { NotificationDetailScreen(detail, onBack = { calls += "back" }) } }
        compose.onNodeWithText("Notifikasi Tidak Terdaftar !").assertDoesNotExist()
        detail = Resource.success(previewNotification("1", true).apply { body = "Isi" })
        compose.onNodeWithText("Isi").assertIsDisplayed()
        detail = Resource.error(null, 404)
        compose.onNodeWithText("Notifikasi Tidak Terdaftar !").assertIsDisplayed()
        compose.onNodeWithContentDescription("Kembali").performClick()
        assertEquals(listOf("back"), calls)
    }
}
