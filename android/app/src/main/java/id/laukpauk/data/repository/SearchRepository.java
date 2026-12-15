package id.laukpauk.data.repository;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;


import id.laukpauk.data.model.search.SearchHistory;
import id.laukpauk.data.model.search.SearchSuggestion;
import androidx.annotation.Nullable;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.data.Paged;
import id.laukpauk.data.model.product.ProductResponses;
import id.laukpauk.data.model.search.SearchResponses;
import id.laukpauk.data.remote.ProductApi;
import id.laukpauk.data.remote.SearchApi;

/**
 * Product search ({@code GET buyer/products?q=}) and the search history: a signed-in buyer's on the server
 * ({@code buyer/search_histories}, on every device), a guest's on the phone (legacy HistoriPencarianModel). Both are
 * listed last first, at most {@link #HISTORY_LIMIT}.
 */
public class SearchRepository extends BaseRepository {

    private static final java.lang.reflect.Type HISTORY_TYPE =
            com.squareup.moshi.Types.newParameterizedType(List.class, SearchHistory.class);

    /** Renamed from the Flutter app's "historiPencarian" by SessionStore. */
    public static final String HISTORY_KEY = "searchHistory";

    /** Searches the history lists (the server keeps as many). */
    public static final int HISTORY_LIMIT = 20;

    private final ProductApi api;
    private final SearchApi searchApi;

    public SearchRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(ProductApi.class);
        this.searchApi = api(SearchApi.class);
    }

    private boolean signedIn() {
        return !authToken().isEmpty();
    }

    /** The history, last first: the server's when signed in (empty when it fails), else the phone's. */
    public void loadHistory(ResultCallback<List<SearchHistory>> callback) {
        if (signedIn()) {
            enqueue(searchApi.histories(), SearchRepository::histories, callback);
        } else {
            callback.onResult(id.laukpauk.data.Resource.success(localHistory()));
        }
    }

    /** Keeps a submitted search, then answers the history. */
    public void addHistory(String search, ResultCallback<List<SearchHistory>> callback) {
        if (signedIn()) {
            enqueue(searchApi.keep(body("keyword", search.trim())), SearchRepository::histories, callback);
            return;
        }
        addSearchHistory(search);
        callback.onResult(id.laukpauk.data.Resource.success(localHistory()));
    }

    /** Forgets one search, then answers the history. */
    public void removeHistory(SearchHistory item, ResultCallback<List<SearchHistory>> callback) {
        if (item.id != null) {
            enqueue(searchApi.remove(item.id), body -> null, r -> loadHistory(callback));
            return;
        }
        List<SearchHistory> list = getSearchHistory();
        for (int i = list.size() - 1; i >= 0; i--) {
            SearchHistory h = list.get(i);
            if (java.util.Objects.equals(h.title, item.title) && java.util.Objects.equals(h.onTime, item.onTime)) {
                list.remove(i);
                break;
            }
        }
        prefs.setString(HISTORY_KEY, deps.apiClient.toJson(list, HISTORY_TYPE));
        callback.onResult(id.laukpauk.data.Resource.success(localHistory()));
    }

    /** Forgets every search, then answers the (empty, unless it failed) history. */
    public void clearHistory(ResultCallback<List<SearchHistory>> callback) {
        if (signedIn()) {
            enqueue(searchApi.clear(), body -> null, r -> loadHistory(callback));
            return;
        }
        prefs.setString(HISTORY_KEY, deps.apiClient.toJson(new ArrayList<SearchHistory>(), HISTORY_TYPE));
        callback.onResult(id.laukpauk.data.Resource.success(localHistory()));
    }

    /** The phone's history, last first, at most {@link #HISTORY_LIMIT}. */
    private List<SearchHistory> localHistory() {
        List<SearchHistory> all = getSearchHistory();
        List<SearchHistory> list = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && list.size() < HISTORY_LIMIT; i--) {
            list.add(all.get(i));
        }
        return list;
    }

    private static List<SearchHistory> histories(@Nullable SearchResponses.Histories body) {
        List<SearchHistory> list = new ArrayList<>();
        if (body == null || body.data == null || body.data.rows == null) {
            return list;
        }
        for (SearchResponses.Row row : body.data.rows) {
            if (row != null && row.keyword != null) {
                list.add(new SearchHistory(row.id, row.keyword, row.lastSearchedAt));
            }
        }
        return list;
    }

    /** The first page of products matching {@code term} ({@code GET buyer/products?q=}). */
    public void search(String term, ResultCallback<Paged<SearchSuggestion>> callback) {
        enqueue(api.buyerProducts(ProductRepository.DEFAULT_LIMIT, term.trim()), SearchRepository::suggestions, callback);
    }

    /** The next page of a search: {@code next} is {@code data.next} of the previous page. */
    public void searchPage(String next, ResultCallback<Paged<SearchSuggestion>> callback) {
        enqueue(api.buyerProductsPage(next), SearchRepository::suggestions, callback);
    }

    private static Paged<SearchSuggestion> suggestions(@Nullable ProductResponses.BuyerProducts body) {
        Paged<BuyerProduct> page = ProductRepository.page(body);
        List<SearchSuggestion> list = new ArrayList<>();
        for (BuyerProduct p : page.items) {
            list.add(p.toSuggestion());
        }
        return new Paged<>(list, page.next);
    }

    /** The phone's saved searches, oldest first. */
    public List<SearchHistory> getSearchHistory() {
        String json = prefs.getString(HISTORY_KEY);
        if (json == null) {
            return new ArrayList<>();
        }
        List<SearchHistory> list = deps.apiClient.fromJson(json, HISTORY_TYPE);
        return list == null ? new ArrayList<SearchHistory>() : new ArrayList<>(list);
    }

    /** Appends a search with the time as "H:m:s d/M/yyyy" (legacy format). */
    public void addSearchHistory(String search) {
        Calendar now = Calendar.getInstance();
        String onTime = now.get(Calendar.HOUR_OF_DAY) + ":" + now.get(Calendar.MINUTE) + ":" + now.get(Calendar.SECOND)
                + " " + now.get(Calendar.DAY_OF_MONTH) + "/" + (now.get(Calendar.MONTH) + 1) + "/"
                + now.get(Calendar.YEAR);
        List<SearchHistory> list = getSearchHistory();
        list.add(new SearchHistory(search, onTime));
        prefs.setString(HISTORY_KEY, deps.apiClient.toJson(list, HISTORY_TYPE));
    }
}
