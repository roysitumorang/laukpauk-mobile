package id.laukpauk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import androidx.navigation.ui.setupWithNavController
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import id.laukpauk.databinding.ActivityMainBinding
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.auth.AuthFlow
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.delivery.DeliveryFlowDialogs
import id.laukpauk.ui.delivery.DeliveryFlowViewModel
import id.laukpauk.ui.startup.AppDialogs
import id.laukpauk.ui.startup.AppViewModel
import id.laukpauk.ui.startup.MainRouter
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The app's single Activity. Every screen is a Fragment destination of `res/navigation/nav_graph.xml`, hosted in a
 * NavHostFragment; the five top-level screens are reachable from the bottom navigation.
 *
 * Android 15/16: the window is always edge-to-edge (the opt-out is ignored for targetSdk 36+). This Activity applies the
 * system-bar, display-cutout and keyboard insets once for every screen. Back navigation, including the predictive back
 * gesture, is handled by the NavController.
 */
class MainActivity : AppCompatActivity() {

    lateinit var navController: NavController
        private set

    private val container by lazy { AppContainer.from(this) }

    private val viewModel: AppViewModel by viewModels {
        val updates = AppUpdateManagerFactory.create(applicationContext)
        ViewModelFactory.of { AppViewModel(container.session, container.cartRepository, updates) }
    }

    /** The answer changes nothing here: without the permission the system shows no notifications. */
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme) // the manifest starts with LaunchTheme (launch background)
        super.onCreate(savedInstanceState)
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding)
        navController = binding.navHost.getFragment<NavHostFragment>().navController
        binding.bottomNav.setupWithNavController(navController)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.isVisible = destination.id in TAB_SCREENS
        }
        binding.dialogs.setContent {
            LaukpaukTheme {
                DeliveryFlowDialogs(DeliveryFlowViewModel.of(this), navController)
                AppDialogs(viewModel, onUpdate = { openUrl(PLAY_URL) })
            }
        }
        if (savedInstanceState == null) {
            MainRouter.handle(navController, intent)
        }
        container.apiClient.sessionExpired().observe(this) { isExpired ->
            if (isExpired && container.apiClient.takeSessionExpired()) {
                onSessionExpired()
            }
        }
        watchSchedule()
        askNotificationPermission()
    }

    private fun applyInsets(binding: ActivityMainBinding) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // dark icons on the white bars
        WindowCompat.getInsetsController(window, window.decorView).run {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.statusScrim.updateLayoutParams { height = bars.top }
            view.setPadding(bars.left, 0, bars.right, maxOf(bars.bottom, keyboard.bottom))
            WindowInsetsCompat.CONSUMED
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
    private fun onSessionExpired() {
        container.pushRepository.onSessionExpired()
        container.cartRepository.clearTransactionSession {}
        container.notificationRepository.refreshUnreadCount()
        Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show()
        if (navController.currentDestination?.id?.let { AuthFlow.isAuthScreen(it) } == true) {
            return
        }
        navController.navigate(
            R.id.homePageFragment, null, navOptions { popUpTo(navController.graph.id) { inclusive = true } },
        )
        navController.navigate(R.id.loginFragment)
    }

    /** Back in the foreground: the badge is read from the profile again (pushes may have been missed or blocked). */
    override fun onResume() {
        super.onResume()
        container.notificationRepository.refreshUnreadCount()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        MainRouter.handle(navController, intent)
    }

    private companion object {
        const val PLAY_URL = "https://play.google.com/store/apps/details?id=id.laukpauk"
        const val WATCH_INTERVAL_MILLIS = 5000L

        /** The bottom navigation is visible only on these. */
        val TAB_SCREENS = setOf(
            R.id.homePageFragment, R.id.myOrdersFragment, R.id.recipeFragment, R.id.promoFragment,
            R.id.userAndDashboardFragment, R.id.productListFragment, R.id.allProductsFragment,
            R.id.productDetailFragment, R.id.detailPromoItemFragment, R.id.recipeDetailFragment,
            R.id.repeatOrderFragment, R.id.notificationFragment, R.id.globalNotificationDetailFragment,
        )
    }
}
