package id.laukpauk.ui.startup

import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.R
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.theme.LaukpaukTheme

/** The dialogs of [AppViewModel]; [onUpdate] opens the Play store. */
@Composable
fun AppDialogs(viewModel: AppViewModel, onUpdate: () -> Unit) {
    val hasUpdate by viewModel.hasUpdate.collectAsStateWithLifecycle()
    val isScheduleExpired by viewModel.isScheduleExpired.collectAsStateWithLifecycle()
    if (hasUpdate) {
        UpdateDialog(
            onUpdate = {
                viewModel.closeUpdate()
                onUpdate()
            },
            viewModel::closeUpdate,
        )
    }
    if (isScheduleExpired) {
        ExpiredDialog(viewModel::closeExpired)
    }
}

@Composable
private fun Logo() = AssetImage("laukpauk-icon.png", null, Modifier.size(50.dp))

/** Not closed by tapping beside it or with Back. */
@Composable
private fun UpdateDialog(onUpdate: () -> Unit, onLater: () -> Unit) = AlertDialog(
    {},
    { TextButton(onUpdate) { Text(stringResource(R.string.startup_update_update)) } },
    dismissButton = { TextButton(onLater) { Text(stringResource(R.string.startup_update_later)) } },
    icon = { Logo() },
    title = { Text(stringResource(R.string.startup_update_title), textAlign = TextAlign.Center) },
    text = { Text(stringResource(R.string.startup_update_message), textAlign = TextAlign.Center) },
)

@Composable
private fun ExpiredDialog(onClose: () -> Unit) = AlertDialog(
    {},
    { TextButton(onClose) { Text(stringResource(R.string.delivery_ok)) } },
    icon = { Logo() },
    title = { Text(stringResource(R.string.delivery_expired_title), textAlign = TextAlign.Center) },
    text = { Text(stringResource(R.string.delivery_expired_message)) },
)

@Preview
@Composable
private fun UpdateDialogPreview() = LaukpaukTheme { UpdateDialog({}, {}) }

@Preview
@Composable
private fun ExpiredDialogPreview() = LaukpaukTheme { ExpiredDialog {} }
