package id.laukpauk.ui.common

import androidx.lifecycle.LiveData
import androidx.lifecycle.asFlow
import id.laukpauk.data.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Something a screen loads and reloads. [result] is the last answer (a success or an error), null until the first one
 * came; it stays while the next one loads.
 */
data class LoadState<T>(
    val result: Resource<T>? = null,
    val isLoading: Boolean = true,
    /** Loading because the user pulled the screen down, which shows its own spinner. */
    val isRefreshing: Boolean = false,
) {
    val data: T?
        get() = result?.data
}

/** Loads with [fetch] into [state], in a ViewModel's [scope]. A newer load replaces one still running. */
class Reloader<T>(private val scope: CoroutineScope, private val fetch: () -> LiveData<Resource<T>>) {

    private val _state = MutableStateFlow(LoadState<T>())
    val state: StateFlow<LoadState<T>> = _state.asStateFlow()

    /** Each new answer once (the state repeats the last one while the next loads). */
    val results: Flow<Resource<T>> = _state.map { it.result }.distinctUntilChanged().filterNotNull()

    private var job: Job? = null

    /** The first load, once. */
    fun start() {
        if (job == null) {
            load()
        }
    }

    /** Pull-to-refresh. */
    fun refresh() {
        _state.update { it.copy(isRefreshing = true) }
        load()
    }

    /** [keepsResult]: the last answer stays while this one loads; false when it is about something else. */
    fun load(keepsResult: Boolean = true) {
        job?.cancel()
        if (!keepsResult) {
            _state.value = LoadState()
        }
        val source = fetch()
        job = scope.launch {
            source.asFlow().collect { answer ->
                _state.update {
                    if (answer.isLoading) it.copy(isLoading = true) else LoadState(answer, isLoading = false)
                }
            }
        }
    }
}
