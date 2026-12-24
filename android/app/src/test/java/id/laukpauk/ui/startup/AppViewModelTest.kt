package id.laukpauk.ui.startup

import android.os.Looper
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import id.laukpauk.di.AppContainer
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** An update in the Play store is told once. */
@RunWith(RobolectricTestRunner::class)
class AppViewModelTest {

    private val play = FakeAppUpdateManager(RuntimeEnvironment.getApplication())
    private val container = AppContainer(RuntimeEnvironment.getApplication())

    private fun viewModel() = AppViewModel(container.session, container.cartRepository, play).also {
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `an update is told until it is closed`() {
        assertEquals(false, viewModel().hasUpdate.value)
        play.setUpdateAvailable(1000)
        val viewModel = viewModel()
        assertEquals(true, viewModel.hasUpdate.value)
        viewModel.closeUpdate()
        assertEquals(false, viewModel.hasUpdate.value)
    }

    @Test
    fun `the permission is asked once`() {
        val viewModel = viewModel()
        assertEquals(listOf(true, false), List(2) { viewModel.takePermissionRequest() })
    }
}
