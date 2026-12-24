package id.laukpauk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.delivery.DeliveryFlowDialogs
import id.laukpauk.ui.delivery.DeliveryFlowViewModel
import id.laukpauk.ui.nav.AppNavHost
import id.laukpauk.ui.nav.BottomBar
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.isAuthScreen
import id.laukpauk.ui.nav.openHome
import id.laukpauk.ui.startup.AppDialogs
import id.laukpauk.ui.startup.AppViewModel
import id.laukpauk.ui.startup.MainRouter
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The app's single Activity: every [Screen] in a [AppNavHost], with the bottom navigation below the top-level ones and
 * the app's dialogs over them.
 *
 * Android 15/16: the window is always edge-to-edge (the opt-out is ignored for targetSdk 36+). This Activity keeps every
 * screen inside the system bars, the display cutout and above the keyboard. Back navigation, including the predictive
 * back gesture, is handled by the NavController.
 */
class MainActivity : ComponentActivity() {

    lateinit var navController: NavHostController
        private set

    private val container by lazy { AppContainer.from(this) }

    private val viewModel: AppViewModel by viewModels {
        val updates = AppUpdateManagerFactory.create(applicationContext)
        viewModelFactory { initializer { AppViewModel(container.session, container.cartRepository, updates) } }
    }

    /** Links and tapped notifications, for [MainRouter]. */
    private val intents = Channel<Intent>(Channel.UNLIMITED)

    /** The answer changes nothing here: without the permission the system shows no notifications. */
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme) // the manifest starts with LaunchTheme (launch background)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // dark icons on the white bars
        WindowCompat.getInsetsController(window, window.decorView).run {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        if (savedInstanceState == null) {
            intents.trySend(intent)
        }
        setContent { LaukpaukTheme { App() } }
        watchSchedule()
        askNotificationPermission()
    }

    @Composable
    private fun App() {
        val nav = rememberNavController().also { navController = it }
        val scope = rememberCoroutineScope()
        val messages = remember { Messages(scope) }
        Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding()) {
            Box(Modifier.weight(1f)) {
                AppNavHost(this@MainActivity, nav, messages)
                SnackbarHost(messages.snackbar, Modifier.align(Alignment.BottomCenter))
            }
            BottomBar(nav)
        }
        messages.Dialogs()
        DeliveryFlowDialogs(DeliveryFlowViewModel.of(this), nav)
        AppDialogs(viewModel, onUpdate = { openUrl(PLAY_URL) })
        LaunchedEffect(nav) {
            for (intent in intents) MainRouter.handle(nav, intent)
        }
        val isSessionExpired by container.apiClient.sessionExpired().observeAsState(false)
        LaunchedEffect(isSessionExpired) {
            if (isSessionExpired && container.apiClient.takeSessionExpired()) {
                onSessionExpired(nav)
            }
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && viewModel.takePermissionRequest()) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                notificationPermission.launch(permission)
            }
        }
    }

    /** Tells when the saved delivery schedule expires while the app is open. */
    private fun watchSchedule() = lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(WATCH_INTERVAL_MILLIS)
                viewModel.checkSchedule()
            }
        }
    }

    /**
     * The backend refused the stored session (ApiClient already forgot it): cleared like a sign-out, then Login on top
     * of Home with nothing else behind it, unless an auth screen is already showing.
     */
    private fun onSessionExpired(nav: NavController) {
        container.pushRepository.onSessionExpired()
        container.cartRepository.clearTransactionSession {}
        container.notificationRepository.refreshUnreadCount()
        Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show()
        if (nav.currentDestination?.isAuthScreen != true) {
            nav.openHome()
            nav.navigate(Screen.Login)
        }
    }

    /** Back in the foreground: the badge is read from the profile again (pushes may have been missed or blocked). */
    override fun onResume() {
        super.onResume()
        container.notificationRepository.refreshUnreadCount()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intents.trySend(intent)
    }

    private companion object {
        const val PLAY_URL = "https://play.google.com/store/apps/details?id=id.laukpauk"
        const val WATCH_INTERVAL_MILLIS = 5000L
    }
}
