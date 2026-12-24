package id.laukpauk.ui.common

import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.navigation.fragment.findNavController

/**
 * Returning a result to the previous screen with Navigation.
 *
 * ```
 * // screen B, when done:
 * NavResults.setResult(this, PinGMAPSFragment.RESULT_KEY, json)   // then:
 * findNavController().popBackStack()
 *
 * // screen A, in onViewCreated:
 * NavResults.observe<String>(this, PinGMAPSFragment.RESULT_KEY) { json -> ... }
 * ```
 * Values must be Bundle-able (String, Boolean, Integer, Long, Parcelable...). Complex objects are passed as
 * JSON strings, like navigation arguments. The observer fires once per result.
 */
object NavResults {

    /** Stores [value] on the previous back-stack entry (the screen that will be shown after popping). */
    @JvmStatic
    fun setResult(from: Fragment, key: String, value: Any?) {
        from.findNavController().previousBackStackEntry?.savedStateHandle?.set(key, value)
    }

    /** Observes results sent to this screen under [key]; each result is delivered once. */
    @JvmStatic
    fun <T : Any> observe(owner: Fragment, key: String, observer: Observer<T>) {
        val handle = owner.findNavController().currentBackStackEntry?.savedStateHandle ?: return
        handle.getLiveData<T?>(key).observe(owner.viewLifecycleOwner) { value ->
            if (value != null) {
                handle[key] = null
                observer.onChanged(value)
            }
        }
    }
}
