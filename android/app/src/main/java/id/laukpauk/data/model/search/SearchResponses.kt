package id.laukpauk.data.model.search;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;

/** Responses of {@code buyer/search_histories}. */
public final class SearchResponses {

    private SearchResponses() {
    }

    public static class Histories {
        @Nullable public Page data;
    }

    public static class Page {
        @Nullable public List<Row> rows;
    }

    /** A search of the history: {@code last_searched_at} is RFC 3339. */
    public static class Row {
        public String id;
        public String keyword;
        @Json(name = "last_searched_at") @Nullable public String lastSearchedAt;
    }
}
