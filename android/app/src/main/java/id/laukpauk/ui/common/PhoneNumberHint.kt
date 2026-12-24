package id.laukpauk.ui.common

import android.app.Activity
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity

/**
 * Offers the device's phone number for a phone [field] with Google's Phone Number Hint API: call the returned function
 * when the field gets the focus. While it is empty, a system sheet lists the SIM numbers; picking one fills the field in
 * the local format the backend expects (`+62812...` → `0812...`). Needs no permission; does nothing when Play services
 * can't offer a number (no SIM, emulator, user declined before).
 *
 * The sheet is offered at most once per screen (kept across rotation); tapping the field again doesn't re-open it, so
 * typing a different number is never interrupted.
 */
@Composable
fun rememberPhoneNumberHint(field: TextFieldState): () -> Unit {
    val context = LocalContext.current
    var isOffered by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            try {
                val local = PhoneNumberHint.toLocal(Identity.getSignInClient(context).getPhoneNumberFromIntent(data))
                if (local.isNotEmpty() && field.text.isEmpty()) {
                    field.setTextAndPlaceCursorAtEnd(local)
                }
            } catch (e: Exception) {
                Log.w(PhoneNumberHint.TAG, "phone number hint result", e)
            }
        }
    }
    return {
        if (!isOffered && field.text.isEmpty()) {
            isOffered = true
            Identity.getSignInClient(context)
                .getPhoneNumberHintIntent(GetPhoneNumberHintIntentRequest.builder().build())
                .addOnSuccessListener { launcher.launch(IntentSenderRequest.Builder(it).build()) }
                .addOnFailureListener { Log.i(PhoneNumberHint.TAG, "no phone number hint available: ${it.message}") }
        }
    }
}

internal object PhoneNumberHint {
    const val TAG = "PhoneNumberHint"
    private val NOT_DIGITS = Regex("[^0-9]")

    /**
     * The picked number (E.164, e.g. `+6281234567890`) as the app's phone fields expect it: digits only, Indonesian
     * numbers with the leading 0 (`081234567890`).
     */
    fun toLocal(number: String?): String {
        val isInternational = number.orEmpty().trim().startsWith("+")
        val digits = number.orEmpty().replace(NOT_DIGITS, "")
        return if (digits.startsWith("62") && (isInternational || digits.length >= 11)) {
            "0" + digits.substring(2)
        } else {
            digits
        }
    }
}
