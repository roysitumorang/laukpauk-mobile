package id.laukpauk.data.remote;

import java.util.Map;

import id.laukpauk.data.model.search.SearchResponses;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** The signed-in buyer's search history on the server (JSON; ApiClient adds the auth and version headers). */
public interface SearchApi {

    /** The last 20 searches, last first ({@code data.rows}). */
    @GET("buyer/search_histories")
    Call<SearchResponses.Histories> histories();

    /** Keeps a submitted search ({@code {"keyword": ...}}) and answers the history like {@link #histories()}. */
    @POST("buyer/search_histories")
    Call<SearchResponses.Histories> keep(@Body Map<String, Object> body);

    /** Forgets every search (204). */
    @DELETE("buyer/search_histories")
    Call<Void> clear();

    /** Forgets one search (204; 404 when it isn't the buyer's). */
    @DELETE("buyer/search_histories/{id}")
    Call<Void> remove(@Path("id") String id);
}
