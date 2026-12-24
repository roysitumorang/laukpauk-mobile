package id.laukpauk.data.remote

import id.laukpauk.data.model.recipe.BuyerRecipeResponses
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** Recipe endpoints (JSON; ApiClient adds the auth and version headers). */
interface RecipeApi {

    /** The active recipes, newest first; `q` searches the name. Page-based (`data.links.next`). */
    @GET("buyer/recipes")
    suspend fun buyerRecipes(@Query("limit") limit: Int, @Query("q") q: String?): Response<BuyerRecipeResponses.Page>

    /** A next page: `data.links.next`, a full URL. */
    @GET
    suspend fun buyerRecipesPage(@Url next: String): Response<BuyerRecipeResponses.Page>

    /** One active recipe with its `guides` and `items`; 404 when it is not there. */
    @GET("buyer/recipes/{id}")
    suspend fun buyerRecipe(@Path("id") id: String): Response<BuyerRecipeResponses.One>
}
