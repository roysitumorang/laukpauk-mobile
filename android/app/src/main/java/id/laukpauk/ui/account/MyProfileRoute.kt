package id.laukpauk.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.common.rememberImagePicker
import id.laukpauk.ui.common.sendCode
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.openHome
import id.laukpauk.util.ServerPath

/**
 * Photo, profile data, phone number and password changes, signing out and deleting the account. A new number is
 * confirmed by sending a code from its WhatsApp (`POST buyer/users/mobile_phone/change`, then `change/confirm` polled).
 */
@Composable
fun ScreenHost.MyProfileRoute() {
    val viewModel = viewModel {
        MyProfileViewModel(container.userRepository, container.accountRepository, container.apiClient.okHttp())
    }
    val pickImage = rememberImagePicker(viewModel::pick)
    val user by viewModel.user.state.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val code by viewModel.codes.code.collectAsStateWithLifecycle()
    MyProfileScreen(
        user,
        state,
        viewModel.fields,
        code,
        ProfileActions(
            onBack = this::back,
            onSignOut = viewModel::signOut,
            onDelete = viewModel::openDeletion,
            onPickPhoto = pickImage,
            onSavePhoto = viewModel::savePhoto,
            onSaveProfile = viewModel::saveProfile,
            onChangeNumber = viewModel::changeNumber,
            onSendCode = this::sendCode,
            onCancelNumber = viewModel.codes::stop,
            onChangePassword = viewModel::changePassword,
        ),
    )
    state.deletion?.let {
        DeletionDialog(it, viewModel::deleteAccount, { openDeletionPage(viewModel) }, viewModel::closeDeletion)
    }
    OnEach(viewModel.events) { handle(it) }
    RequireSignIn { viewModel.user.start() }
}

/** The backend's page `<API host>/hapus-akun`, for an account without a password too (with a WhatsApp code). */
private fun ScreenHost.openDeletionPage(viewModel: MyProfileViewModel) {
    viewModel.closeDeletion()
    openUrl(ServerPath.baseURL() + "/hapus-akun")
}

private fun ScreenHost.handle(event: ProfileEvent) {
    when (event) {
        is ProfileEvent.Tell -> info(getString(event.title), getString(event.message)) {
            if (event.then != null) handle(event.then)
        }
        ProfileEvent.OpenHome -> nav.openHome()
        // on top of it
        ProfileEvent.OpenLogin -> {
            nav.openHome()
            open(Screen.Login)
        }
    }
}

