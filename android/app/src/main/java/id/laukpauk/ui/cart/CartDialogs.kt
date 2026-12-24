package id.laukpauk.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.ui.common.FormField
import id.laukpauk.ui.theme.LaukpaukTheme

/** [onYes] runs after the dialog closed. */
@Composable
private fun CartAlert(
    title: String,
    yes: String,
    onYes: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) = AlertDialog(
    onClose,
    {
        TextButton({
            onClose()
            onYes()
        }) { Text(yes) }
    },
    dismissButton = { TextButton(onClose) { Text(stringResource(R.string.cart_no)) } },
    title = { Text(title) },
    text = content,
)

@Composable
internal fun ClearDialog(onYes: () -> Unit, onClose: () -> Unit) =
    CartAlert(stringResource(R.string.cart_clear_title), stringResource(R.string.cart_clear_yes), onYes, onClose) {
        Text(stringResource(R.string.cart_clear_message))
    }

@Composable
internal fun DeleteDialog(item: BuyerCartItem, onYes: () -> Unit, onClose: () -> Unit) =
    CartAlert(stringResource(R.string.cart_delete_title), stringResource(R.string.cart_yes), onYes, onClose) {
        Text(stringResource(R.string.cart_delete_message, item.productName.orEmpty()))
    }

/** A whole number from 1; 0 asks to delete the line ([onDelete]). */
@Composable
internal fun QuantityDialog(item: BuyerCartItem, onSave: (Long) -> Unit, onDelete: () -> Unit, onClose: () -> Unit) {
    val current = item.quantity.toString()
    val typed = rememberTextFieldState(current, TextRange(0, current.length))
    CartAlert(
        item.productName ?: stringResource(R.string.cart_quantity),
        stringResource(R.string.cart_save),
        onYes = {
            when (val quantity = typed.text.toString().trim().toLongOrNull()) {
                null, item.quantity -> Unit
                0L -> onDelete()
                else -> onSave(quantity)
            }
        },
        onClose,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.cart_quantity_hint, item.stockUnit.orEmpty()))
            FormField(
                typed,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
                input = { if (!asCharSequence().all(Char::isDigit)) revertAllChanges() },
            )
        }
    }
}

/** "Tambah Catatan" / the note's pencil; an empty note removes it. */
@Composable
internal fun NoteDialog(item: BuyerCartItem, onSave: (String) -> Unit, onClose: () -> Unit) {
    val current = item.note.orEmpty().trim()
    val typed = rememberTextFieldState(current)
    CartAlert(
        item.productName ?: stringResource(R.string.cart_note_input),
        stringResource(R.string.cart_save),
        onYes = {
            val note = typed.text.toString().trim()
            if (note != current) {
                onSave(note)
            }
        },
        onClose,
    ) {
        FormField(
            typed,
            hint = stringResource(R.string.cart_note_input),
            keyboard = KeyboardOptions(KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(2, 6),
        )
    }
}

@Preview
@Composable
private fun QuantityDialogPreview() = LaukpaukTheme { QuantityDialog(previewCartItem(), {}, {}, {}) }

@Preview
@Composable
private fun NoteDialogPreview() = LaukpaukTheme { NoteDialog(previewCartItem(), {}, {}) }
