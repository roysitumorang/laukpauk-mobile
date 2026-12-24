package id.laukpauk.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.data.repository.RecipeRepository
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the buyer picks from the recipe's ingredients. */
data class ShoppingState(val rows: List<IngredientRow> = emptyList(), val isSaving: Boolean = false) {
    /** What the picked ingredients cost; null when nothing is picked. */
    val total: Long?
        get() = rows.filter { it.isSelected }.takeIf { it.isNotEmpty() }?.sumOf { it.subTotal }
}

/** How "Belanja Resep" ended. */
sealed interface ShoppingResult {
    data object Saved : ShoppingResult
    data class Failed(val message: String) : ShoppingResult
}

/**
 * State of the recipe detail (`GET buyer/recipes/:id`): the recipe with its guides, its ingredient rows (variant,
 * quantity, picked) and the total of the picked ones.
 */
class RecipeDetailViewModel(private val repository: RecipeRepository, recipeId: String) : ViewModel() {

    private val recipe = Reloader(viewModelScope) { repository.getBuyerRecipe(recipeId) }
    val detail: StateFlow<LoadState<BuyerRecipe>> = recipe.state

    private val _shopping = MutableStateFlow(ShoppingState())
    val shopping: StateFlow<ShoppingState> = _shopping.asStateFlow()

    private val _results = Channel<ShoppingResult>(Channel.BUFFERED)
    val results: Flow<ShoppingResult> = _results.receiveAsFlow()

    /** The variants of the ingredients; those asked for an older load are dropped. */
    private var variants: Job? = null

    init {
        viewModelScope.launch {
            recipe.results.collect { showIngredients(it.data) }
        }
        recipe.start()
    }

    /** Pull-to-refresh; what was picked is forgotten. */
    fun refresh() {
        variants?.cancel()
        _shopping.update { it.copy(rows = emptyList()) }
        recipe.refresh()
    }

    private fun showIngredients(recipe: BuyerRecipe?) {
        variants?.cancel()
        val items = recipe?.items.orEmpty().filterNotNull()
        _shopping.update {
            it.copy(rows = items.mapIndexed { i, item -> IngredientRow(i + 1, item, variants(item)) })
        }
        variants = viewModelScope.launch {
            for (row in shopping.value.rows.filter { it.variants == null }) {
                launch {
                    val variants = repository.getProductVariants(row.item.productId).data.orEmpty()
                    change(row) {
                        it.copy(variants = variants, selectedVariant = recipeVariant(variants, row.item.productVariantId))
                    }
                }
            }
        }
    }

    /** A product that is out of stock isn't asked for its variants. */
    private fun variants(item: BuyerRecipe.Item): List<BuyerProductVariant>? =
        if (item.productReadyStock) null else emptyList()

    private fun change(row: IngredientRow, change: (IngredientRow) -> IngredientRow) {
        _shopping.update { state -> state.copy(rows = state.rows.map { if (it.index == row.index) change(it) else it }) }
    }

    /** The unit menu: picking a variant also picks the ingredient. */
    fun pickVariant(row: IngredientRow, variant: BuyerProductVariant) =
        change(row) { it.copy(selectedVariant = variant, isSelected = true) }

    /** The quantity menu. */
    fun pickQuantity(row: IngredientRow, quantity: Long) = change(row) { it.copy(quantity = quantity) }

    /** The cart / trash icon: picks the ingredient or removes it. */
    fun toggle(row: IngredientRow) =
        change(row) { it.copy(isSelected = !it.isSelected && it.selectedVariant != null) }

    /** "Belanja Resep": adds every picked ingredient to the cart (`POST buyer/cart`). */
    fun shop() {
        val picked = mutableMapOf<String, Long>()
        for (row in shopping.value.rows.filter { it.isSelected }) {
            val id = row.selectedVariant?.id ?: continue
            picked[id] = (picked[id] ?: 0) + row.quantity
        }
        if (picked.isEmpty()) {
            return
        }
        _shopping.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val answer = repository.shopRecipe(picked)
            _shopping.update { it.copy(isSaving = false) }
            _results.trySend(
                if (answer.isSuccess) ShoppingResult.Saved else ShoppingResult.Failed(answer.message.orEmpty()),
            )
        }
    }

    internal companion object {
        /** The variant the recipe names, else the product's first variant; null when there are none. */
        fun recipeVariant(variants: List<BuyerProductVariant>, variantId: String?): BuyerProductVariant? =
            variants.firstOrNull { it.id != null && it.id == variantId } ?: variants.firstOrNull()

        /** The cooking steps as numbered lines ("1. …"); blank steps are skipped, empty when there are none. */
        fun guidesText(guides: List<BuyerRecipe.Guide?>?): String =
            guides.orEmpty()
                .mapNotNull { it?.instruction?.trim()?.ifEmpty { null } }
                .mapIndexed { i, step -> "${i + 1}. $step" }
                .joinToString("\n")
    }
}
