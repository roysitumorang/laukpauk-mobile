package id.laukpauk.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.Resource
import id.laukpauk.data.model.search.SearchHistory
import id.laukpauk.data.repository.SearchRepository
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.PagedReloader
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Product search (`GET buyer/products?q=`, half a second after the last letter, page by page) and the history. */
class SearchViewModel(private val repository: SearchRepository) : ViewModel() {

    private val _state = MutableStateFlow<SearchState>(SearchState.Prompt)
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<SearchHistory>>(emptyList())
    val history: StateFlow<List<SearchHistory>> = _history.asStateFlow()

    private var term = ""

    private val pages = PagedReloader(viewModelScope) { next ->
        if (next == null) {
            delay(DEBOUNCE_MS)
            repository.search(term)
        } else {
            repository.searchPage(next)
        }
    }

    init {
        viewModelScope.launch {
            pages.results.collect { answer ->
                val suggestions = answer.data.orEmpty()
                _state.value = if (suggestions.isEmpty()) SearchState.Empty(term) else SearchState.Results(suggestions)
            }
        }
    }

    /** The field's text changed. A blank term shows the prompt; otherwise suggestions load after the pause. */
    fun setTerm(value: String) {
        if (value == term) {
            return
        }
        term = value
        if (value.isBlank()) {
            pages.clear()
            _state.value = SearchState.Prompt
        } else {
            _state.value = SearchState.Loading
            pages.load(keepsResult = false)
        }
    }

    /** The result list reached its end. */
    fun loadMore() = pages.loadMore()

    /** A search was submitted: kept in the history (the server's when signed in). */
    fun addHistory(search: String) {
        if (search.isNotBlank()) {
            showHistory { repository.addHistory(search) }
        }
    }

    fun removeHistory(item: SearchHistory) = showHistory { repository.removeHistory(item) }

    fun clearHistory() = showHistory { repository.clearHistory() }

    /** Reloads the history (the screen shows again: signed in or out meanwhile). */
    fun loadHistory() = showHistory { repository.loadHistory() }

    private fun showHistory(ask: suspend () -> Resource<List<SearchHistory>>) {
        viewModelScope.launch {
            val answer = ask()
            if (answer.isSuccess) {
                _history.value = answer.data.orEmpty()
            }
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 500L
    }
}
