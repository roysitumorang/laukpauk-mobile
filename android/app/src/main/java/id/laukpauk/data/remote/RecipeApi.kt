package id.laukpauk.data.remote

import id.laukpauk.data.model.recipe.BuyerRecipeResponses
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** Recipe endpoints (JSON; ApiClient adds the auth and version headers). */
interface RecipeApi {

    /** The active recipes, newest first; `q` searches the name. Page-based (`data.links.next`). */
    @GET("buyer/recipes")
    fun buyerRecipes(@Query("limit") limit: Int, @Query("q") q: String?): Call<BuyerRecipeResponses.Page>

    /** A next page: `data.links.next`, a full URL. */
    @GET
    fun buyerRecipesPage(@Url next: String): Call<BuyerRecipeResponses.Page>

    /** One active recipe with its `guides` and `items`; 404 when it is not there. */
    @GET("buyer/recipes/{id}")
    fun buyerRecipe(@Path("id") id: String): Call<BuyerRecipeResponses.One>
}
