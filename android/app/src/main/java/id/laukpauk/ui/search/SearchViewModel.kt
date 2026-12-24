package id.laukpauk.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.Resource
import id.laukpauk.data.model.search.SearchHistory
import id.laukpauk.data.model.search.SearchSuggestion
import id.laukpauk.data.repository.PagedList
import id.laukpauk.data.repository.SearchRepository
import kotlinx.coroutines.Job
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
    private var search: Job? = null
    private var pages: PagedList<SearchSuggestion>? = null

    /** The field's text changed. A blank term shows the prompt; otherwise suggestions load after the pause. */
    fun setTerm(value: String) {
        if (value == term) {
            return
        }
        term = value
        search?.cancel()
        pages = null
        if (value.isBlank()) {
            _state.value = SearchState.Prompt
            return
        }
        _state.value = SearchState.Loading
        search = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            val found = PagedList { next, callback ->
                if (next == null) repository.search(value, callback) else repository.searchPage(next, callback)
            }
            pages = found
            found.rows().asFlow().collect { answer ->
                if (!answer.isLoading) {
                    val suggestions = answer.data.orEmpty()
                    _state.value =
                        if (suggestions.isEmpty()) SearchState.Empty(value) else SearchState.Results(suggestions)
                }
            }
        }
    }

    /** The result list reached its end. */
    fun loadMore() {
        pages?.loadMore()
    }

    /** A search was submitted: kept in the history (the server's when signed in). */
    fun addHistory(search: String) {
        if (search.isNotBlank()) {
            repository.addHistory(search, ::showHistory)
        }
    }

    fun removeHistory(item: SearchHistory) = repository.removeHistory(item, ::showHistory)

    fun clearHistory() = repository.clearHistory(::showHistory)

    /** Reloads the history (the screen shows again: signed in or out meanwhile). */
    fun loadHistory() = repository.loadHistory(::showHistory)

    private fun showHistory(result: Resource<List<SearchHistory>>) {
        if (result.isSuccess) {
            _history.value = result.data.orEmpty()
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 500L
    }
}
