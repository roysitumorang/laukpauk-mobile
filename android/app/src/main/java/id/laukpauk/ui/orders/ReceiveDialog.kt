package id.laukpauk.ui.orders

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.ui.common.FormField
import id.laukpauk.ui.theme.LaukpaukTheme

/** "Pesanan Diterima" with an optional complaint: [onOk] gets it trimmed, empty for a plain receipt. */
@Composable
internal fun ReceiveDialog(onOk: (String) -> Unit, onClose: () -> Unit) {
    val complaint = rememberTextFieldState()
    AlertDialog(
        onClose,
        {
            TextButton({
                onClose()
                onOk(complaint.text.toString().trim())
            }) { Text(stringResource(R.string.orders_ok)) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.orders_not_received)) } },
        title = { Text(stringResource(R.string.orders_received_title)) },
        text = {
            Column {
                Text(stringResource(R.string.orders_received_message), style = MaterialTheme.typography.bodyMedium)
                FormField(
                    complaint,
                    Modifier.padding(top = 12.dp),
                    label = stringResource(R.string.orders_complaint_hint),
                    helper = stringResource(R.string.orders_complaint_helper),
                    keyboard = KeyboardOptions(KeyboardCapitalization.Sentences),
                    lineLimits = TextFieldLineLimits.MultiLine(2, 4),
                )
            }
        },
    )
}

/** What the buyer is told once the receipt, with [complaint] or none, was sent. */
@StringRes
internal fun receivedMessage(result: Resource<Boolean>, complaint: String): Int = when {
    !result.isSuccess || result.data != true -> R.string.orders_received_failed
    complaint.isEmpty() -> R.string.orders_received_success
    else -> R.string.orders_complaint_sent
}

@Preview
@Composable
private fun ReceiveDialogPreview() = LaukpaukTheme { ReceiveDialog({}, {}) }
