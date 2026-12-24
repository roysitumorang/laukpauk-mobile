package id.laukpauk.ui.common

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity

/**
 * Offers the device's phone number for a phone field with Google's Phone Number Hint API: when the (empty) field gets
 * focus for the first time, a system sheet lists the SIM numbers; picking one fills the field in the local format the
 * backend expects (`+62812...` → `0812...`). Needs no permission; does nothing when Play services can't offer a number
 * (no SIM, emulator, user declined before).
 *
 * ```
 * private val phoneHint = PhoneNumberHint(this)   // property: registers the launcher
 * ...
 * phoneHint.attach(binding.phoneNumber)           // in onViewCreated
 * ```
 * The sheet is offered at most once per screen (kept across rotation); tapping the field again doesn't re-open it, so
 * typing a different number is never interrupted.
 */
class PhoneNumberHint(private val fragment: Fragment) {

    private val launcher =
        fragment.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { onPicked(it) }
    private var field: EditText? = null
    private var offered = false
    private var stateRegistered = false

    private fun onPicked(result: ActivityResult) {
        val data = result.data
        val field = field
        if (result.resultCode != Activity.RESULT_OK || data == null || field == null || !fragment.isAdded) {
            return
        }
        try {
            val number = Identity.getSignInClient(fragment.requireActivity()).getPhoneNumberFromIntent(data)
            val local = toLocal(number)
            if (local.isNotEmpty() && field.text.isNullOrEmpty()) {
                field.setText(local)
                field.setSelection(local.length)
            }
        } catch (e: Exception) {
            Log.w(TAG, "phone number hint result", e)
        }
    }

    /** Binds the hint to the phone field of the current view (call in onViewCreated). */
    fun attach(phoneField: EditText) {
        field = phoneField
        if (!stateRegistered) {
            stateRegistered = true
            val registry = fragment.savedStateRegistry
            registry.consumeRestoredStateForKey(STATE_KEY)?.let { offered = it.getBoolean("offered") }
            registry.registerSavedStateProvider(STATE_KEY) { Bundle().apply { putBoolean("offered", offered) } }
        }
        phoneField.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                offer()
            }
        }
        if (phoneField.hasFocus()) {
            offer()
        }
    }

    private fun offer() {
        val field = field
        if (offered || field == null || !field.text.isNullOrEmpty() || !fragment.isAdded) {
            return
        }
        offered = true
        Identity.getSignInClient(fragment.requireActivity())
            .getPhoneNumberHintIntent(GetPhoneNumberHintIntentRequest.builder().build())
            .addOnSuccessListener { pendingIntent ->
                if (fragment.isAdded) {
                    launcher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                }
            }
            .addOnFailureListener { Log.i(TAG, "no phone number hint available: ${it.message}") }
    }

    internal companion object {
        private const val TAG = "PhoneNumberHint"
        private const val STATE_KEY = "id.laukpauk.phoneNumberHint"
        private val NOT_DIGITS = Regex("[^0-9]")

        /**
         * The picked number (E.164, e.g. `+6281234567890`) as the app's phone fields expect it: digits only,
         * Indonesian numbers with the leading 0 (`081234567890`).
         */
        fun toLocal(number: String?): String {
            val international = number.orEmpty().trim().startsWith("+")
            val digits = number.orEmpty().replace(NOT_DIGITS, "")
            return if (digits.startsWith("62") && (international || digits.length >= 11)) {
                "0" + digits.substring(2)
            } else {
                digits
            }
        }
    }
}
