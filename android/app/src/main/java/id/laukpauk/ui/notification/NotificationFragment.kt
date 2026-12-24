package id.laukpauk.ui.notification

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.startup.MainRouter

/**
 * Notifikasi: the buyer's notifications (signed-in users only), newest first, with "Tandai semua dibaca". Tapping one
 * marks it read and opens its link (an order's Detail Transaksi), or its own detail when it has none.
 *
 * Reference implementation of the app's screen pattern: a ViewModel built by [ViewModelFactory] with its repository
 * from [AppContainer] exposes one UI state and one-time events; [NotificationScreen] draws the state and knows nothing
 * of the app around it; the Fragment connects them and navigates.
 */
class NotificationFragment : Fragment() {

    private val viewModel: NotificationViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { NotificationViewModel(c.notificationRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.state.collectAsStateWithLifecycle()
            NotificationScreen(
                state,
                onOpen = viewModel::open,
                onReadAll = viewModel::readAll,
                onRefresh = viewModel::refresh,
                onLoadMore = viewModel::loadMore,
                header = { BuyerHeader(this) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                is NotificationEvent.Open -> openLinkOrDetail(event.notification)
                NotificationEvent.StatusChangeFailed ->
                    Toast.makeText(requireContext(), R.string.notification_status_change_failed, Toast.LENGTH_SHORT).show()
            }
        }
        AuthGate.require(this) { viewModel.start() }
    }

    /** An order's notification opens its Detail Transaksi; any other its own detail. */
    private fun openLinkOrDetail(notification: BuyerNotification) {
        val transactionId = MainRouter.transactionIdOf(notification.link())
        if (transactionId != null) {
            val args = Bundle().apply { putString("transactionId", transactionId) }
            findNavController().navigate(R.id.transactionDetailFragment, args)
        } else {
            val args = Bundle().apply { putString("notificationId", notification.id) }
            findNavController().navigate(R.id.globalNotificationDetailFragment, args)
        }
    }
}
