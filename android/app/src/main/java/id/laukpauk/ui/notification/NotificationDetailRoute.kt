package id.laukpauk.ui.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/**
 * One of the buyer's notifications (one without a link). Opening it marks it read.
 */
@Composable
fun ScreenHost.NotificationDetailRoute(screen: Screen.NotificationDetail) {
    val viewModel = viewModel { GlobalNotificationDetailViewModel(container.notificationRepository, screen.id) }
    val notification by viewModel.notification.collectAsStateWithLifecycle()
    NotificationDetailScreen(notification, onBack = this::back)
}

