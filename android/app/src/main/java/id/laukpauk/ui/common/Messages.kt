package id.laukpauk.ui.common

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AlertButton(val label: String, val onClick: () -> Unit = {})

private class Alert(val title: String, val message: String, val buttons: List<AlertButton>, val isCancelable: Boolean)

/** The snackbar, the simple dialogs and the bottom sheet over the screens; [Messages] below draws the last two. */
class Messages(private val scope: CoroutineScope) {

    val snackbar = SnackbarHostState()
    private var shown: Job? = null

    /** One after the other. */
    private val alerts = mutableStateListOf<Alert>()
    private var sheet by mutableStateOf<(@Composable () -> Unit)?>(null)

    /** Shows [text] in place of the one still shown. */
    fun snack(text: String, action: String? = null, onAction: () -> Unit = {}) {
        shown?.cancel()
        shown = scope.launch {
            val result = snackbar.showSnackbar(text, action, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) {
                onAction()
            }
        }
    }

    /** The last of the [buttons] is the main one. [isCancelable]: Back and tapping beside the alert close it too. */
    fun alert(title: String, message: String, buttons: List<AlertButton>, isCancelable: Boolean) {
        alerts += Alert(title, message, buttons, isCancelable)
    }

    /** [content] gets the function that closes the sheet. */
    fun sheet(content: @Composable (dismiss: () -> Unit) -> Unit) {
        sheet = { content { sheet = null } }
    }

    @Composable
    fun Dialogs() {
        sheet?.let { content -> Sheet({ sheet = null }) { content() } }
        alerts.firstOrNull()?.let { alert -> AlertDialog(alert) { alerts -= alert } }
    }
}

@Composable
private fun AlertDialog(alert: Alert, onClose: () -> Unit) {
    val button: @Composable (AlertButton) -> Unit = {
        TextButton({
            onClose()
            it.onClick()
        }) { Text(it.label) }
    }
    AlertDialog(
        { if (alert.isCancelable) onClose() },
        { button(alert.buttons.last()) },
        dismissButton = { alert.buttons.dropLast(1).forEach { button(it) } },
        title = { Text(alert.title) },
        text = { Text(alert.message, Modifier.verticalScroll(rememberScrollState())) },
    )
}

@Preview
@Composable
private fun AlertDialogPreview() = LaukpaukTheme {
    val buttons = listOf(AlertButton("Tutup"), AlertButton("Reset"), AlertButton("Ubah"))
    AlertDialog(Alert("Alamat Pengantaran", "Jl. Melati 1", buttons, isCancelable = false)) {}
}
