package id.laukpauk.data.remote

import id.laukpauk.data.model.search.SearchResponses
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** The signed-in buyer's search history on the server (JSON; ApiClient adds the auth and version headers). */
interface SearchApi {

    /** The last 20 searches, last first (`data.rows`). */
    @GET("buyer/search_histories")
    fun histories(): Call<SearchResponses.Histories>

    /** Keeps a submitted search (`{"keyword": ...}`) and answers the history like [histories]. */
    @POST("buyer/search_histories")
    fun keep(@Body body: Map<String, @JvmSuppressWildcards Any?>): Call<SearchResponses.Histories>

    /** Forgets every search (204). */
    @DELETE("buyer/search_histories")
    fun clear(): Call<Void>

    /** Forgets one search (204; 404 when it isn't the buyer's). */
    @DELETE("buyer/search_histories/{id}")
    fun remove(@Path("id") id: String): Call<Void>
}
