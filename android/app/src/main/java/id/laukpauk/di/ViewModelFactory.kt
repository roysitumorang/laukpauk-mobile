package id.laukpauk.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Creates a ViewModel with its dependencies passed to the constructor (manual DI).
 *
 * ```
 * val c = AppContainer.from(requireContext())
 * viewModel = ViewModelProvider(this, ViewModelFactory.of { NotificationViewModel(c.notificationRepository) })
 *     .get(NotificationViewModel::class.java)
 * ```
 * The creator only runs when no ViewModel exists yet for that owner, so state survives rotation.
 */
class ViewModelFactory private constructor(private val creator: Creator<out ViewModel>) : ViewModelProvider.Factory {

    /** Builds the ViewModel. */
    fun interface Creator<T : ViewModel> {
        fun create(): T
    }

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel = creator.create()
        require(modelClass.isInstance(viewModel)) { "Factory creates ${viewModel.javaClass}, not $modelClass" }
        return modelClass.cast(viewModel)!!
    }

    companion object {
        @JvmStatic
        fun of(creator: Creator<out ViewModel>): ViewModelFactory = ViewModelFactory(creator)
    }
}
