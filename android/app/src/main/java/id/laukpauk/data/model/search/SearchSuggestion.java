package id.laukpauk.data.model.search;

import androidx.annotation.Nullable;

/** One search result: a product of {@code GET buyer/products?q=}. */
public class SearchSuggestion {
    public String id;
    /** A pack (several products); otherwise a single product. */
    public boolean isPackage;
    /** The product type's name ({@code product_type_name}), shown instead of "Produk"/"Paket" when set. */
    @Nullable public String typeName;
    public String productPhoto;
    public String productName;
}
