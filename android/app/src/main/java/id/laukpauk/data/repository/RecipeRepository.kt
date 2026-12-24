package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.data.model.recipe.BuyerRecipeResponses
import id.laukpauk.data.remote.ProductApi
import id.laukpauk.data.remote.RecipeApi

/**
 * Recipes (`GET buyer/recipes`, `GET buyer/recipes/:id` with guides and items), the variants of an ingredient's
 * product (`GET buyer/products/:id`) and "Belanja Resep" (`POST buyer/cart`).
 */
class RecipeRepository(deps: RepositoryDeps, private val cart: CartRepository) : BaseRepository(deps) {

    private val api: RecipeApi = api(RecipeApi::class.java)
    private val productApi: ProductApi = api(ProductApi::class.java)

    /** `GET buyer/recipes`: the first page; [q] (the name searched) or null. */
    fun getBuyerRecipes(q: String?, callback: ResultCallback<Paged<BuyerRecipe>>) {
        enqueue(api.buyerRecipes(PAGE_LIMIT, q?.trim()?.takeIf { it.isNotEmpty() }), { page(it) }, callback)
    }

    /** The page at [next] (`data.links.next` of the previous page). */
    fun getBuyerRecipesPage(next: String, callback: ResultCallback<Paged<BuyerRecipe>>) {
        enqueue(api.buyerRecipesPage(next), { page(it) }, callback)
    }

    /** `GET buyer/recipes/:id`: the recipe with its guides and items; ERROR 404 when it is not there. */
    fun getBuyerRecipe(recipeId: String?): LiveData<Resource<BuyerRecipe>> =
        load(api.buyerRecipe(recipeId.orEmpty())) { it?.data }

    /** The variants of an ingredient's product (`GET buyer/products/:id`); empty when it has none. */
    fun getProductVariants(productId: String?, callback: ResultCallback<List<BuyerProductVariant>>) {
        enqueue(
            productApi.buyerProduct(productId.orEmpty()),
            { it?.data?.variants.orEmpty().filterNotNull() },
            callback,
        )
    }

    /**
     * "Belanja Resep": adds the picked variants and quantities to the buyer's cart in one `POST buyer/cart`;
     * SUCCESS(true) when it was saved.
     */
    fun shopRecipe(quantities: Map<String, Long>, callback: ResultCallback<Boolean>) {
        cart.addVariants(quantities) { r ->
            callback.onResult(if (r.isSuccess) Resource.success(true) else Resource.error(r.message, r.code))
        }
    }

    companion object {
        /** Recipes per page of `GET buyer/recipes`. */
        const val PAGE_LIMIT = 25

        /** Rows and next-page URL of a `GET buyer/recipes` page. */
        @JvmStatic
        fun page(body: BuyerRecipeResponses.Page?): Paged<BuyerRecipe> =
            Paged(body?.data?.rows.orEmpty().filterNotNull(), body?.data?.links?.next)
    }
}
