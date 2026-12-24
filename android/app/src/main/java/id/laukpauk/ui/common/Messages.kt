package id.laukpauk.ui.common

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** The snackbar and the simple dialogs over the screens. */
class Messages(private val scope: CoroutineScope) {

    val snackbar = SnackbarHostState()
    private var shown: Job? = null

    /** Shows [text] in place of the one still shown. */
    fun snack(text: String, action: String? = null, onAction: () -> Unit = {}) {
        shown?.cancel()
        shown = scope.launch {
            if (snackbar.showSnackbar(text, action, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                onAction()
            }
        }
    }

    fun alert(
        context: Context,
        title: String,
        message: String,
        yes: String,
        onYes: () -> Unit,
        no: String?,
        onNo: () -> Unit,
        isCancelable: Boolean,
    ) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(isCancelable)
            .setPositiveButton(yes) { _, _ -> onYes() }
            .apply { if (no != null) setNegativeButton(no) { _, _ -> onNo() } }
            .show()
    }
}
