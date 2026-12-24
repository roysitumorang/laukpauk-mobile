package id.laukpauk.ui.search

import id.laukpauk.data.model.search.SearchSuggestion

/** What the suggestion area shows. */
sealed interface SearchState {
    /** Nothing is typed yet. */
    data object Prompt : SearchState
    data object Loading : SearchState
    data class Results(val suggestions: List<SearchSuggestion>) : SearchState
    data class Empty(val term: String) : SearchState
}
