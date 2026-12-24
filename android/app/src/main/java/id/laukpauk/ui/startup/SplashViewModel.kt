package id.laukpauk.ui.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.CartRepository
import id.laukpauk.data.repository.StartupRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Decides where the splash screen continues after its delay. */
class SplashViewModel(startup: StartupRepository, cart: CartRepository, removesTransactionSession: Boolean) : ViewModel() {

    private val _destination = MutableStateFlow<Int?>(null)

    /** One of `StartupRepository.GO_*`; null until it is time to go on. */
    val destination: StateFlow<Int?> = _destination.asStateFlow()

    init {
        if (removesTransactionSession) {
            cart.clearTransactionSession {}
        }
        viewModelScope.launch {
            delay(SPLASH_MILLIS)
            _destination.value = startup.decideDestination()
        }
    }

    private companion object {
        /** How long the splash screen shows: long enough to see the logo; the destination itself is known at once. */
        const val SPLASH_MILLIS = 1000L
    }
}
