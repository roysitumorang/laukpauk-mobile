package id.laukpauk.ui.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.startup.MainRouter

/**
 * Notifikasi: the buyer's notifications (signed-in users only), newest first, with "Tandai semua dibaca". Tapping one
 * marks it read and opens its link (an order's Detail Transaksi), or its own detail when it has none.
 *
 * Reference implementation of the app's screen pattern: a ViewModel, made with its repository from the container, has
 * one UI state and one-time events; [NotificationScreen] draws the state and knows nothing of the app around it; this
 * function connects them and opens other screens.
 */
@Composable
fun ScreenHost.NotificationRoute() {
    val viewModel = viewModel { NotificationViewModel(container.notificationRepository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationScreen(
        state,
        onOpen = viewModel::open,
        onReadAll = viewModel::readAll,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        header = { BuyerHeader(this) },
    )
    OnEach(viewModel.events) { event ->
        when (event) {
            is NotificationEvent.Open -> openLinkOrDetail(event.notification)
            NotificationEvent.StatusChangeFailed ->
                toast(R.string.notification_status_change_failed)
        }
    }
    RequireSignIn { viewModel.start() }
}

/** An order's notification opens its Detail Transaksi; any other its own detail. */
private fun ScreenHost.openLinkOrDetail(notification: BuyerNotification) {
    val transactionId = MainRouter.transactionIdOf(notification.link())
    open(
        if (transactionId != null) {
            Screen.OrderDetail(transactionId)
        } else {
            Screen.NotificationDetail(notification.id.orEmpty())
        },
    )
}

