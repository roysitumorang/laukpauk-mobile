package id.laukpauk.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.RecipeRepository
import id.laukpauk.ui.common.PagedReloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** State of the Resep screen (`GET buyer/recipes`): the name searched and the list, which grows page by page. */
class RecipeViewModel(private val repository: RecipeRepository) : ViewModel() {

    val recipes = PagedReloader(viewModelScope) { next -> repository.getBuyerRecipes(query, next) }

    /** The name last searched for. */
    var query = ""
        private set

    private val _errors = Channel<String>(Channel.BUFFERED)

    /** Messages of failed loads, each told once. */
    val errors: Flow<String> = _errors.receiveAsFlow()

    init {
        recipes.start()
        viewModelScope.launch {
            recipes.results.collect { if (it.isError) _errors.trySend(it.message.orEmpty()) }
        }
    }

    /** Searches the recipe names; "" lists all. */
    fun search(text: String) {
        query = text.trim()
        recipes.load()
    }

    /** The next page, when there is one and none is loading. */
    fun loadMore() = recipes.loadMore()
}
