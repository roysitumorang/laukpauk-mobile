package id.laukpauk.data.model.search;

import androidx.annotation.Nullable;

/**
 * A search in the history: on the server for a signed-in buyer ({@code GET buyer/search_histories}: {@code id},
 * {@code keyword}, {@code last_searched_at}), else on the phone (SharedPreferences "historiPencarian", with
 * {@code title} and {@code onTime} only).
 */
public class SearchHistory {
    /** The server's id; null on the phone. */
    @Nullable public String id;
    public String title;
    public String onTime;

    public SearchHistory() {
    }

    public SearchHistory(String title, String onTime) {
        this.title = title;
        this.onTime = onTime;
    }

    public SearchHistory(@Nullable String id, String title, String onTime) {
        this.id = id;
        this.title = title;
        this.onTime = onTime;
    }
}
