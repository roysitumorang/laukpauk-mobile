package id.laukpauk

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.AdapterView
import android.widget.EditText
import android.widget.TextView
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.core.view.children
import androidx.navigation.NavDestination
import id.laukpauk.data.remote.ApiClient
import id.laukpauk.data.repository.FakeBackend
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/** The app with a backend in memory; what a test doesn't answer is offline. */
class FakeBackendApp : LaukpaukApp() {
    val backend = FakeBackend().apply { strict = false }

    override fun createContainer() = AppContainer(this) { ApiClient(it, backend.http) }
}

/** `Login` for [Screen.Login]. */
internal fun NavDestination.screenName(): String =
    route!!.substringBefore('/').substringBefore('?').substringAfterLast('.')

/**
 * Tests a screen in the running app: `answer(...)`, [open] it, then look at the [texts] on it and [tap] them. Works the
 * same for screens in XML and in Compose, so that a test can be written before a screen is converted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = FakeBackendApp::class)
abstract class ScreenTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    protected val app get() = RuntimeEnvironment.getApplication() as FakeBackendApp
    protected val backend get() = app.backend
    protected val container get() = app.appContainer()
    protected lateinit var controller: ActivityController<MainActivity>
    protected val activity: MainActivity get() = controller.get()

    /** The name of the [Screen] that shows, e.g. `Login`. */
    protected val screen: String get() = activity.navController.currentDestination!!.screenName()

    protected val host: ScreenHost
        get() = activity.navController.let {
            ScreenHost(activity, it, it.currentBackStackEntry!!, Messages(CoroutineScope(Dispatchers.Main)))
        }

    /** An argument of the screen that shows. */
    protected fun argument(name: String): String? =
        activity.navController.currentBackStackEntry!!.arguments?.getString(name)

    @Before
    fun startApp() {
        compose.mainClock.autoAdvance = false // the banners never stop moving
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        activity.navController.navigate(Screen.Home)
        idle()
    }

    @After
    fun stopApp() {
        controller.pause().stop().destroy()
    }

    protected fun signIn() = container.session.saveSignIn("jwt", null, mapOf("id" to "u1"))

    protected fun idle() {
        repeat(3) {
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(240))
            compose.mainClock.advanceTimeBy(240)
        }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        // not waitForIdle(), which waits 2 seconds for a Compose screen on an XML one
        shadowOf(Looper.getMainLooper()).idle()
    }

    protected fun open(screen: Screen) {
        activity.navController.navigate(screen)
        idle()
    }

    protected fun back() {
        activity.onBackPressedDispatcher.onBackPressed()
        idle()
    }

    protected fun rotate() {
        controller.recreate()
        idle()
    }

    /** The visible texts and content descriptions, from top to bottom; those of an open dialog or menu when there is one. */
    protected fun texts(): List<String> {
        idle()
        return nodes().mapNotNull { it.text }.filter { it.isNotEmpty() }
    }

    /** Taps the text, or the nearest thing around it that can be tapped. */
    protected fun tap(text: String, index: Int = 0) {
        idle()
        val found = nodes().filter { it.text == text }
        val node = found.getOrNull(index) ?: throw AssertionError("no \"$text\" in ${texts()}")
        node.tap()
        idle()
    }

    /** Types into the nth field of the screen. */
    protected fun type(text: String, field: Int = 0) {
        idle()
        nodes().filter { it.type != null }[field].type!!(text)
        idle()
    }

    /** The keyboard's action key (e.g. search) in the nth field. */
    protected fun imeAction(field: Int = 0) {
        nodes().filter { it.ime != null }[field].ime!!()
        idle()
    }

    private class Node(
        val text: String?,
        val tap: () -> Unit,
        val type: ((String) -> Unit)? = null,
        val ime: (() -> Unit)? = null,
    )

    private fun nodes(): List<Node> {
        // the last open dialog, sheet or menu, else the activity
        val windows = WindowInspector.getGlobalWindowViews().filter { it.isAttachedToWindow && it.visibility == View.VISIBLE }
        val window = windows.lastOrNull { it !== activity.window.decorView } ?: windows.last()
        return mutableListOf<Node>().also { collect(window, it) }
    }

    private fun collect(view: View, into: MutableList<Node>) {
        if (view.visibility != View.VISIBLE) {
            return
        }
        when (view) {
            is RootForTest -> collect(view.semanticsOwner.unmergedRootSemanticsNode, into)
            is EditText -> into += Node(
                view.text.toString().ifEmpty { view.hint?.toString() },
                { view.performClick() },
                {
                    view.requestFocus()
                    view.setText(it)
                },
                { view.onEditorAction(view.imeOptions) },
            )
            is TextView -> into += Node(
                view.text.toString().ifEmpty { view.contentDescription?.toString().orEmpty() },
                { tap(view) },
            )
            else -> if (view.contentDescription != null) into += Node(view.contentDescription.toString(), { tap(view) })
        }
        if (view is ViewGroup) {
            view.children.forEach { collect(it, into) }
        }
    }

    private fun tap(view: View) {
        // a row of a menu
        val row = generateSequence(view) { it.parent as? View }.firstOrNull { it.parent is AdapterView<*> }
        if (row != null) {
            val list = row.parent as AdapterView<*>
            val position = list.getPositionForView(row)
            list.performItemClick(row, position, list.getItemIdAtPosition(position))
            return
        }
        val target = generateSequence(view) { it.parent as? View }.firstOrNull { it.isClickable }
            // a label beside the picture that is tapped
            ?: (view.parent as ViewGroup).children.firstOrNull { it.hasOnClickListeners() }
            ?: throw AssertionError("nothing to tap at $view")
        if (target.isEnabled) {
            target.performClick()
        }
    }

    private fun collect(node: SemanticsNode, into: MutableList<Node>) {
        val config = node.config
        val field = config.getOrNull(SemanticsProperties.EditableText)
        val text = field?.text ?: config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
            ?: config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("")
        if (text != null || field != null) {
            into += Node(
                text,
                { tap(node) },
                config.getOrNull(SemanticsActions.SetText)?.action?.let { set ->
                    { t ->
                        config.getOrNull(SemanticsActions.RequestFocus)?.action?.invoke()
                        set(AnnotatedString(t))
                    }
                },
                config.getOrNull(SemanticsActions.OnImeAction)?.action?.let { act -> { act() } },
            )
        }
        node.children.forEach { collect(it, into) }
    }

    private fun tap(node: SemanticsNode) {
        val target = generateSequence(node) { it.parent }.firstOrNull { SemanticsActions.OnClick in it.config }
            ?: throw AssertionError("nothing to tap at ${node.config}")
        if (SemanticsProperties.Disabled !in target.config) {
            target.config[SemanticsActions.OnClick].action!!()
        }
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun offline() = NoNetwork.install()
    }
}
