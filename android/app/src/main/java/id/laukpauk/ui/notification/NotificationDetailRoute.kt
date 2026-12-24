package id.laukpauk.ui.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.data.Resource
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/**
 * One of the buyer's notifications (one without a link). Opening it marks it read.
 */
@Composable
fun ScreenHost.NotificationDetailRoute(screen: Screen.NotificationDetail) {
    val viewModel = viewModel { GlobalNotificationDetailViewModel(container.notificationRepository, screen.id) }
    val notification by viewModel.notification.observeAsState(Resource.loading())
    NotificationDetailScreen(notification, onBack = this::back)
}

