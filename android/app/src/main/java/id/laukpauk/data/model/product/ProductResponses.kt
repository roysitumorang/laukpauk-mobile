package id.laukpauk.data.model.product;

import androidx.annotation.Nullable;

import java.util.List;

/** Response envelopes of the product endpoints. */
public final class ProductResponses {
    private ProductResponses() {}

    /** {@code GET buyer/products}: the backend envelope; the page is in {@code data}. */
    public static class BuyerProducts {
        @Nullable public Page data;
    }

    /** {@code GET buyer/products/:id}: the backend envelope; the product (with its variants) is in {@code data}. */
    public static class BuyerProductDetail {
        @Nullable public BuyerProduct data;
    }

    /** {@code data} of {@code GET buyer/products}: {@code next} is the full URL of the next page, null on the last. */
    public static class Page {
        @Nullable public String current;
        @Nullable public String next;
        public int limit;
        @Nullable public List<BuyerProduct> rows;
    }
}
