package id.laukpauk.data.model.home;

import com.squareup.moshi.Json;

import java.util.List;

/** Response envelopes of the home endpoints. */
public final class HomeResponses {
    private HomeResponses() {}

    public static class Banners {
        /** {@code GET buyer/banners}: the backend envelope's {@code data}. */
        public List<Banner> data;
    }


    public static class ContentList {
        @Json(name = "dataKonten")
        public List<Content> contentData;
    }

    public static class ContentItems {
        @Json(name = "kontenItem")
        public List<ContentItem> contentItem;
    }

    public static class LowestPriceResponse {
        /** false when the product has no price list. */
        public LowestPrice lowestPrice;
    }

    /** {@code GET buyer/product_categories}: the backend envelope's {@code data}, a page of categories. */
    public static class CategoryList {
        public CategoryPage data;
    }

    public static class CategoryPage {
        public CategoryLinks links;
        public List<ProductCategory> rows;
    }

    /** {@code next} is the full URL of the next page; empty on the last one. */
    public static class CategoryLinks {
        public String next;
    }
}
