package id.laukpauk.data.repository

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.cart.BuyerCart
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.data.model.recipe.BuyerRecipeResponses
import id.laukpauk.data.remote.ProductApi
import id.laukpauk.data.remote.RecipeApi
import kotlinx.coroutines.flow.filterNotNull

/**
 * Recipes (`GET buyer/recipes`, `GET buyer/recipes/:id` with guides and items), the variants of an ingredient's
 * product (`GET buyer/products/:id`) and "Belanja Resep" (`POST buyer/cart`).
 */
class RecipeRepository(deps: RepositoryDeps, private val cart: CartRepository) : BaseRepository(deps) {

    private val api: RecipeApi = api(RecipeApi::class.java)
    private val productApi: ProductApi = api(ProductApi::class.java)

    /**
     * `GET buyer/recipes`: the page at [next] (`data.links.next` of the previous page), null for the first; [q] (the
     * name searched) or null.
     */
    suspend fun getBuyerRecipes(q: String?, next: String? = null): Resource<Paged<BuyerRecipe>> = load({
        if (next == null) api.buyerRecipes(PAGE_LIMIT, q?.trim()?.takeIf { it.isNotEmpty() }) else api.buyerRecipesPage(next)
    }) { page(it) }

    /** `GET buyer/recipes/:id`: the recipe with its guides and items; ERROR 404 when it is not there. */
    suspend fun getBuyerRecipe(recipeId: String?): Resource<BuyerRecipe> =
        load({ api.buyerRecipe(recipeId.orEmpty()) }) { it?.data }

    /** The variants of an ingredient's product (`GET buyer/products/:id`); empty when it has none. */
    suspend fun getProductVariants(productId: String?): Resource<List<BuyerProductVariant>> =
        load({ productApi.buyerProduct(productId.orEmpty()) }) { it?.data?.variants.orEmpty().filterNotNull() }

    /**
     * "Belanja Resep": adds the picked variants and quantities to the buyer's cart in one `POST buyer/cart`,
     * and answers the saved cart.
     */
    suspend fun shopRecipe(quantities: Map<String, Long>): Resource<BuyerCart> = cart.addVariants(quantities)

    companion object {
        /** Recipes per page of `GET buyer/recipes`. */
        const val PAGE_LIMIT = 25

        /** Rows and next-page URL of a `GET buyer/recipes` page. */
        fun page(body: BuyerRecipeResponses.Page?): Paged<BuyerRecipe> =
            Paged(body?.data?.rows.orEmpty().filterNotNull(), body?.data?.links?.next)
    }
}
