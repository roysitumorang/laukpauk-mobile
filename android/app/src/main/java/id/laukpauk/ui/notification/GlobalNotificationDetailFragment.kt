package id.laukpauk.ui.notification

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import id.laukpauk.data.Resource
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.composeScreen

/**
 * One of the buyer's notifications (one without a link). Opening it marks it read. Argument: `notificationId` (string).
 */
class GlobalNotificationDetailFragment : Fragment() {

    private val viewModel: GlobalNotificationDetailViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val id = requireArguments().getString("notificationId")
        ViewModelFactory.of { GlobalNotificationDetailViewModel(c.notificationRepository, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val notification by viewModel.notification.observeAsState(Resource.loading())
            NotificationDetailScreen(notification, onBack = { findNavController().navigateUp() })
        }
}
