package id.laukpauk.ui.account

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.ImagePicker
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.common.sendCode
import id.laukpauk.util.ServerPath

/**
 * Photo, profile data, phone number and password changes, signing out and deleting the account. A new number is
 * confirmed by sending a code from its WhatsApp (`POST buyer/users/mobile_phone/change`, then `change/confirm` polled).
 */
class MyProfileFragment : Fragment() {

    private val viewModel: MyProfileViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { MyProfileViewModel(c.userRepository, c.accountRepository, c.apiClient.okHttp()) }
    }
    private lateinit var imagePicker: ImagePicker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        imagePicker = ImagePicker(this) { viewModel.pick(it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val user by viewModel.user.state.collectAsStateWithLifecycle()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val code by viewModel.codes.code.collectAsStateWithLifecycle()
            MyProfileScreen(
                user,
                state,
                viewModel.fields,
                code,
                ProfileActions(
                    onBack = { findNavController().navigateUp() },
                    onSignOut = viewModel::signOut,
                    onDelete = viewModel::openDeletion,
                    onPickPhoto = imagePicker::show,
                    onSavePhoto = viewModel::savePhoto,
                    onSaveProfile = viewModel::saveProfile,
                    onChangeNumber = viewModel::changeNumber,
                    onSendCode = ::sendCode,
                    onCancelNumber = viewModel.codes::stop,
                    onChangePassword = viewModel::changePassword,
                ),
            )
            state.deletion?.let {
                DeletionDialog(it, viewModel::deleteAccount, ::openDeletionPage, viewModel::closeDeletion)
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner, ::handle)
        AuthGate.require(this) { viewModel.user.start() }
    }

    /** The backend's page `<API host>/hapus-akun`, for an account without a password too (with a WhatsApp code). */
    private fun openDeletionPage() {
        viewModel.closeDeletion()
        openUrl(ServerPath.baseURL() + "/hapus-akun")
    }

    private fun handle(event: ProfileEvent) {
        val nav = findNavController()
        when (event) {
            is ProfileEvent.Tell -> Messages.info(this, getString(event.title), getString(event.message)) {
                if (event.then != null && isAdded) handle(event.then)
            }
            // home with nothing behind it
            ProfileEvent.OpenHome ->
                nav.navigate(R.id.homePageFragment, null, navOptions { popUpTo(R.id.homePageFragment) { inclusive = true } })
            // and Login on top of it
            ProfileEvent.OpenLogin -> {
                nav.navigate(R.id.homePageFragment, null, navOptions { popUpTo(nav.graph.id) { inclusive = true } })
                nav.navigate(R.id.loginFragment)
            }
        }
    }
}
